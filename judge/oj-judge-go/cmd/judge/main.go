package main

import (
	"context"
	"log"
	"os"
	"os/signal"
	"syscall"

	"oj-judge-go/internal/config"
	"oj-judge-go/internal/queue"
	"oj-judge-go/internal/sandbox"
	"oj-judge-go/internal/worker"
)

func main() {
	cfg := config.Load()

	if err := sandbox.EnsureImages(context.Background(), cfg); err != nil {
		log.Fatalf("prepare sandbox images: %v", err)
	}

	db, err := queue.Open(cfg)
	if err != nil {
		log.Fatalf("open database: %v", err)
	}
	defer db.Close()

	redisQueue := queue.NewRedisQueue(cfg)
	defer redisQueue.Close()

	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()

	w := worker.New(cfg, db, redisQueue)
	if err := w.Run(ctx); err != nil {
		log.Fatalf("judge stopped: %v", err)
	}
}
