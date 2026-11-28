package queue

import (
	"context"
	"fmt"
	"strconv"
	"time"

	"github.com/redis/go-redis/v9"
	"oj-judge-go/internal/config"
)

const (
	RedisQueueExam      = "oj:judge:queue:exam"
	RedisQueueAssignment = "oj:judge:queue:assignment"
	RedisQueuePractice  = "oj:judge:queue:practice"
)

type RedisQueue struct {
	client *redis.Client
}

func NewRedisQueue(cfg config.Config) *RedisQueue {
	client := redis.NewClient(&redis.Options{
		Addr:     fmt.Sprintf("%s:%d", cfg.RedisHost, cfg.RedisPort),
		Password: cfg.RedisPassword,
		DB:       0,
	})
	return &RedisQueue{client: client}
}

func (q *RedisQueue) Close() error {
	return q.client.Close()
}

func (q *RedisQueue) Enqueue(ctx context.Context, priority int, submissionID int64) error {
	queueKey := queueKeyByPriority(priority)
	pipe := q.client.TxPipeline()
	pipe.RPush(ctx, queueKey, submissionID)
	pipe.Expire(ctx, queueKey, 24*time.Hour)
	_, err := pipe.Exec(ctx)
	return err
}

func (q *RedisQueue) SyncPending(ctx context.Context, pending []ClaimedJob) error {
	for _, job := range pending {
		if err := q.Enqueue(ctx, job.Priority, job.SubmissionID); err != nil {
			return err
		}
	}
	return nil
}

func (q *RedisQueue) Pop(ctx context.Context, timeout time.Duration) (int64, string, error) {
	if timeout < time.Second {
		timeout = time.Second
	}
	keys := []string{RedisQueueExam, RedisQueueAssignment, RedisQueuePractice}
	result, err := q.client.BLPop(ctx, timeout, keys...).Result()
	if err != nil {
		return 0, "", err
	}
	if len(result) != 2 {
		return 0, "", redis.Nil
	}
	submissionID, parseErr := strconv.ParseInt(result[1], 10, 64)
	if parseErr != nil {
		return 0, "", parseErr
	}
	return submissionID, result[0], nil
}

func queueKeyByPriority(priority int) string {
	switch priority {
	case 1:
		return RedisQueueExam
	case 2:
		return RedisQueueAssignment
	default:
		return RedisQueuePractice
	}
}
