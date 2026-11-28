package queue

import (
	"context"
	"database/sql"
	"encoding/json"
	"errors"
	"os"
	"time"

	_ "github.com/go-sql-driver/mysql"
	"oj-judge-go/internal/config"
)

type DB struct {
	sql *sql.DB
	cfg config.Config
}

func Open(cfg config.Config) (*DB, error) {
	db, err := sql.Open("mysql", cfg.DSN())
	if err != nil {
		return nil, err
	}
	db.SetMaxOpenConns(12)
	db.SetMaxIdleConns(4)
	db.SetConnMaxLifetime(30 * time.Minute)
	ctx, cancel := context.WithTimeout(context.Background(), 60*time.Second)
	defer cancel()
	for {
		if err := db.PingContext(ctx); err == nil {
			return &DB{sql: db, cfg: cfg}, nil
		}
		select {
		case <-ctx.Done():
			_ = db.Close()
			return nil, ctx.Err()
		case <-time.After(time.Second):
		}
	}
}

func (db *DB) Close() error {
	return db.sql.Close()
}

func (db *DB) ListPendingJobs(ctx context.Context) ([]ClaimedJob, error) {
	rows, err := db.sql.QueryContext(ctx, `
		SELECT id, submission_id, priority, retry_count
		FROM oj_judge_job
		WHERE status = 'PENDING'
		ORDER BY priority ASC, created_at ASC`)
	if err != nil {
		return nil, err
	}
	defer rows.Close()

	var jobs []ClaimedJob
	for rows.Next() {
		var job ClaimedJob
		if err := rows.Scan(&job.JobID, &job.SubmissionID, &job.Priority, &job.RetryCount); err != nil {
			return nil, err
		}
		jobs = append(jobs, job)
	}
	return jobs, rows.Err()
}

func (db *DB) ClaimNext(ctx context.Context, workerID string, leaseSeconds int) (*ClaimedJob, error) {
	tx, err := db.sql.BeginTx(ctx, &sql.TxOptions{})
	if err != nil {
		return nil, err
	}
	defer tx.Rollback()

	var job ClaimedJob
	err = tx.QueryRowContext(ctx, `
		SELECT id, submission_id, priority, retry_count
		FROM oj_judge_job
		WHERE status = 'PENDING'
		ORDER BY priority ASC, created_at ASC
		LIMIT 1
		FOR UPDATE SKIP LOCKED`).Scan(&job.JobID, &job.SubmissionID, &job.Priority, &job.RetryCount)
	if errors.Is(err, sql.ErrNoRows) {
		return nil, nil
	}
	if err != nil {
		return nil, err
	}

	lease := time.Now().Add(time.Duration(leaseSeconds) * time.Second)
	_, err = tx.ExecContext(ctx, `
		UPDATE oj_judge_job
		SET status = 'RUNNING',
		    worker_id = ?,
		    lease_expires_at = ?,
		    retry_count = retry_count + 1,
		    started_at = COALESCE(started_at, NOW(3)),
		    updated_at = NOW(3)
		WHERE id = ?`, workerID, lease, job.JobID)
	if err != nil {
		return nil, err
	}

	_, err = tx.ExecContext(ctx, `
		UPDATE oj_submission
		SET status = 'JUDGING',
		    started_at = COALESCE(started_at, NOW(3)),
		    worker_id = ?,
		    judge_attempts = judge_attempts + 1
		WHERE id = ?`, workerID, job.SubmissionID)
	if err != nil {
		return nil, err
	}

	job.RetryCount++
	if err := tx.Commit(); err != nil {
		return nil, err
	}
	return &job, nil
}

func (db *DB) RequeueExpired(ctx context.Context) ([]ClaimedJob, error) {
	tx, err := db.sql.BeginTx(ctx, &sql.TxOptions{})
	if err != nil {
		return nil, err
	}
	defer tx.Rollback()

	rows, err := tx.QueryContext(ctx, `
		SELECT id, submission_id, priority, retry_count
		FROM oj_judge_job
		WHERE status = 'RUNNING'
		  AND lease_expires_at IS NOT NULL
		  AND lease_expires_at < NOW(3)`)
	if err != nil {
		return nil, err
	}
	defer rows.Close()

	var jobs []ClaimedJob
	for rows.Next() {
		var job ClaimedJob
		if err := rows.Scan(&job.JobID, &job.SubmissionID, &job.Priority, &job.RetryCount); err != nil {
			return nil, err
		}
		jobs = append(jobs, job)
	}
	for _, job := range jobs {
		id := job.SubmissionID
		if _, err := tx.ExecContext(ctx, `
			UPDATE oj_submission
			SET status = 'PENDING',
			    score = 0,
			    started_at = NULL,
			    finished_at = NULL,
			    worker_id = NULL,
			    execution_time = NULL,
			    memory_used = NULL,
			    runtime_error_message = NULL,
			    compile_error_message = NULL,
			    test_case_results = '[]'
			WHERE id = ?`, id); err != nil {
			return nil, err
		}
		if _, err := tx.ExecContext(ctx, `
			UPDATE oj_judge_job
			SET status = 'PENDING',
			    worker_id = NULL,
			    lease_expires_at = NULL,
			    last_error = 'lease expired',
			    updated_at = NOW(3)
			WHERE submission_id = ?`, id); err != nil {
			return nil, err
		}
	}
	if err := tx.Commit(); err != nil {
		return nil, err
	}
	return jobs, nil
}

func (db *DB) RefreshLease(ctx context.Context, submissionID int64, workerID string, leaseSeconds int) error {
	_, err := db.sql.ExecContext(ctx, `
		UPDATE oj_judge_job
		SET lease_expires_at = ?, updated_at = NOW(3)
		WHERE submission_id = ? AND worker_id = ? AND status = 'RUNNING'`,
		time.Now().Add(time.Duration(leaseSeconds)*time.Second), submissionID, workerID)
	return err
}

func (db *DB) LoadSubmission(ctx context.Context, submissionID int64) (Submission, Problem, []Testcase, error) {
	var s Submission
	var p Problem
	err := db.sql.QueryRowContext(ctx, `
		SELECT s.id, s.contest_id, s.problem_id, s.user_id,
		       s.language, s.code, s.status, j.retry_count, j.priority,
		       p.id, p.title, p.time_limit_ms, p.memory_limit_mb
		FROM oj_submission s
		JOIN oj_problem p ON p.id = s.problem_id
		LEFT JOIN oj_judge_job j ON j.submission_id = s.id
		WHERE s.id = ?`, submissionID).
		Scan(&s.ID, &s.ContestID, &s.ProblemID, &s.UserID, &s.Language, &s.Code, &s.Status, &s.RetryCount, &s.Priority, &p.ID, &p.Title, &p.TimeLimitMS, &p.MemoryLimitMB)
	if err != nil {
		return s, p, nil, err
	}

	rows, err := db.sql.QueryContext(ctx, `
		SELECT case_order, input_text, output_text, is_hidden
		FROM oj_problem_testcase
		WHERE problem_id = ?
		ORDER BY case_order ASC`, p.ID)
	if err != nil {
		return s, p, nil, err
	}
	defer rows.Close()

	var cases []Testcase
	for rows.Next() {
		var tc Testcase
		if err := rows.Scan(&tc.Order, &tc.Input, &tc.Output, &tc.Hidden); err != nil {
			return s, p, nil, err
		}
		cases = append(cases, tc)
	}
	return s, p, cases, rows.Err()
}

func (db *DB) Complete(ctx context.Context, submissionID int64, workerID string, result JudgeResult) error {
	tx, err := db.sql.BeginTx(ctx, &sql.TxOptions{})
	if err != nil {
		return err
	}
	defer tx.Rollback()

	if _, err := tx.ExecContext(ctx, `DELETE FROM oj_submission_case WHERE submission_id = ?`, submissionID); err != nil {
		return err
	}
	for _, item := range result.TestCaseResults {
		payloadExpected := nullableString(item.ExpectedOutput)
		payloadActual := nullableString(item.ActualOutput)
		if _, err := tx.ExecContext(ctx, `
			INSERT INTO oj_submission_case (
			  submission_id, case_order, verdict, expected_output, actual_output,
			  time_cost_ms, memory_cost_kb, message
			) VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
			submissionID, item.CaseOrder, item.Status, payloadExpected, payloadActual,
			item.ExecutionTime, item.MemoryUsed, trim(item.Message, 512)); err != nil {
			return err
		}
	}

	testCasePayload := result.TestCaseResults
	if testCasePayload == nil {
		testCasePayload = []TestCaseResult{}
	}
	testCaseJSON, _ := json.Marshal(testCasePayload)
	if _, err := tx.ExecContext(ctx, `
		UPDATE oj_submission
		SET status = ?,
		    score = ?,
		    execution_time = ?,
		    memory_used = ?,
		    compile_error_message = ?,
		    runtime_error_message = ?,
		    test_case_results = ?,
		    finished_at = NOW(3),
		    worker_id = ?
		WHERE id = ?`,
		result.Status, result.Score, nullableInt(result.ExecutionTime), nullableInt(result.MemoryUsed),
		trim(result.CompileErrorMessage, 12000), trim(result.RuntimeErrorMessage, 12000), string(testCaseJSON), workerID, submissionID); err != nil {
		return err
	}

	if _, err := tx.ExecContext(ctx, `
		UPDATE oj_judge_job
		SET status = 'DONE',
		    worker_id = ?,
		    lease_expires_at = NULL,
		    finished_at = NOW(3),
		    updated_at = NOW(3),
		    last_error = ''
		WHERE submission_id = ?`, workerID, submissionID); err != nil {
		return err
	}
	return tx.Commit()
}

func (db *DB) Retry(ctx context.Context, submissionID int64, workerID string, message string) error {
	tx, err := db.sql.BeginTx(ctx, &sql.TxOptions{})
	if err != nil {
		return err
	}
	defer tx.Rollback()

	if _, err := tx.ExecContext(ctx, `
		UPDATE oj_submission
		SET status = 'PENDING',
		    score = 0,
		    started_at = NULL,
		    finished_at = NULL,
		    worker_id = NULL,
		    execution_time = NULL,
		    memory_used = NULL,
		    runtime_error_message = ?,
		    compile_error_message = NULL,
		    test_case_results = '[]'
		WHERE id = ?`, trim(message, 12000), submissionID); err != nil {
		return err
	}
	if _, err := tx.ExecContext(ctx, `
		UPDATE oj_judge_job
		SET status = 'PENDING',
		    worker_id = NULL,
		    lease_expires_at = NULL,
		    updated_at = NOW(3),
		    last_error = ?
		WHERE submission_id = ?`, trim(message, 12000), submissionID); err != nil {
		return err
	}
	return tx.Commit()
}

func (db *DB) MarkSystemError(ctx context.Context, submissionID int64, workerID string, message string) error {
	return db.Complete(ctx, submissionID, workerID, JudgeResult{
		Status:              "SYSTEM_ERROR",
		Score:               0,
		CompileErrorMessage: "",
		RuntimeErrorMessage: message,
		TestCaseResults:     nil,
	})
}

func (db *DB) Heartbeat(ctx context.Context, status string, currentJobID *int64, note string) error {
	hostname, _ := os.Hostname()
	_, err := db.sql.ExecContext(ctx, `
		INSERT INTO oj_worker_heartbeat (
		  worker_id, worker_type, hostname, pid, status, current_job_id, current_job_started_at, note, last_seen_at, created_at, updated_at
		) VALUES (?, 'judge', ?, ?, ?, ?, NULL, ?, NOW(3), NOW(3), NOW(3))
		ON DUPLICATE KEY UPDATE
		  hostname = VALUES(hostname),
		  pid = VALUES(pid),
		  status = VALUES(status),
		  current_job_id = VALUES(current_job_id),
		  note = VALUES(note),
		  last_seen_at = VALUES(last_seen_at),
		  updated_at = VALUES(updated_at)`,
		db.cfg.WorkerID, hostname, os.Getpid(), status, currentJobID, note)
	return err
}

func nullableInt(value int) any {
	if value <= 0 {
		return nil
	}
	return value
}

func nullableString(value *string) any {
	if value == nil || *value == "" {
		return ""
	}
	return *value
}

func trim(text string, max int) string {
	if len(text) <= max {
		return text
	}
	return text[:max]
}
