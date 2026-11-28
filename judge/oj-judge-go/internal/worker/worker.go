package worker

import (
	"context"
	"log"
	"time"

	"github.com/redis/go-redis/v9"
	"oj-judge-go/internal/config"
	"oj-judge-go/internal/queue"
	"oj-judge-go/internal/sandbox"
)

type Worker struct {
	cfg       config.Config
	db        *queue.DB
	queue     *queue.RedisQueue
	runner    sandbox.Runner
}

func New(cfg config.Config, db *queue.DB, q *queue.RedisQueue) Worker {
	return Worker{cfg: cfg, db: db, queue: q, runner: sandbox.New(cfg)}
}

func (w Worker) Run(ctx context.Context) error {
	log.Printf("judge worker %s started", w.cfg.WorkerID)

	if pending, err := w.db.ListPendingJobs(ctx); err == nil {
		_ = w.queue.SyncPending(ctx, pending)
	}
	_ = w.db.Heartbeat(ctx, "IDLE", nil, "idle")

	for {
		select {
		case <-ctx.Done():
			_ = w.db.Heartbeat(context.Background(), "STOPPED", nil, "stopped")
			return nil
		default:
		}

		if reopened, err := w.db.RequeueExpired(ctx); err == nil && len(reopened) > 0 {
			_ = w.queue.SyncPending(ctx, reopened)
			log.Printf("requeued %d expired job(s)", len(reopened))
		}

		_, _, err := w.queue.Pop(ctx, w.cfg.PollInterval)
		if err == redis.Nil {
			_ = w.db.Heartbeat(ctx, "IDLE", nil, "idle")
			continue
		}
		if err != nil {
			log.Printf("queue pop failed: %v", err)
			_ = w.db.Heartbeat(ctx, "IDLE", nil, "idle")
			continue
		}

		job, err := w.db.ClaimNext(ctx, w.cfg.WorkerID, w.cfg.LeaseSeconds)
		if err != nil {
			log.Printf("claim failed: %v", err)
			continue
		}
		if job == nil {
			continue
		}
		w.handle(ctx, *job)
	}
}

func (w Worker) handle(ctx context.Context, job queue.ClaimedJob) {
	log.Printf("judging submission %d", job.SubmissionID)
	currentJob := job.JobID
	_ = w.db.Heartbeat(ctx, "BUSY", &currentJob, "judging")

	leaseCtx, stopLease := context.WithCancel(ctx)
	defer stopLease()
	go func() {
		ticker := time.NewTicker(10 * time.Second)
		defer ticker.Stop()
		for {
			select {
			case <-leaseCtx.Done():
				return
			case <-ticker.C:
				if err := w.db.RefreshLease(leaseCtx, job.SubmissionID, w.cfg.WorkerID, w.cfg.LeaseSeconds); err != nil {
					log.Printf("lease refresh failed: %v", err)
				}
			}
		}
	}()

	submission, problem, cases, err := w.db.LoadSubmission(ctx, job.SubmissionID)
	if err != nil {
		log.Printf("load submission failed: %v", err)
		_ = w.db.MarkSystemError(ctx, job.SubmissionID, w.cfg.WorkerID, err.Error())
		return
	}

	result := w.runner.Judge(ctx, submission, problem, cases)
	switch result.Status {
	case "SYSTEM_ERROR":
		if job.RetryCount < 3 {
			if err := w.db.Retry(ctx, job.SubmissionID, w.cfg.WorkerID, result.RuntimeErrorMessage); err != nil {
				log.Printf("retry failed: %v", err)
				return
			}
			if err := w.queue.Enqueue(ctx, job.Priority, job.SubmissionID); err != nil {
				log.Printf("requeue failed: %v", err)
			}
			_ = w.db.Heartbeat(ctx, "IDLE", nil, "retry")
			return
		}
	}

	if err := w.db.Complete(ctx, job.SubmissionID, w.cfg.WorkerID, result); err != nil {
		log.Printf("complete submission failed: %v", err)
	}
}
