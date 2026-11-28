package config

import (
	"fmt"
	"os"
	"strconv"
	"time"
)

type Config struct {
	DBHost         string
	DBPort         int
	DBUser         string
	DBPassword     string
	DBName         string
	RedisHost      string
	RedisPort      int
	RedisPassword  string
	PollInterval   time.Duration
	LeaseSeconds   int
	CppImage       string
	JavaImage      string
	PythonImage    string
	MaxOutputBytes int
	TmpDir         string
	SandboxRoot    string
	VolumeFrom     string
	WorkerID       string
	// SandboxUser is the uid:gid the sandboxed program runs as. Empty means
	// "let docker pick" (root), which is only useful for debugging.
	SandboxUser string
}

func Load() Config {
	hostname, _ := os.Hostname()
	return Config{
		DBHost:         getenv("DB_HOST", "127.0.0.1"),
		DBPort:         getint("DB_PORT", 3306),
		DBUser:         getenv("DB_USER", "oj_platform"),
		DBPassword:     getenv("DB_PASSWORD", "oj_platform_password"),
		DBName:         getenv("DB_NAME", "oj_platform"),
		RedisHost:      getenv("REDIS_HOST", "127.0.0.1"),
		RedisPort:      getint("REDIS_PORT", 6379),
		RedisPassword:  getenv("REDIS_PASSWORD", ""),
		PollInterval:   time.Duration(getint("JUDGE_POLL_INTERVAL_MS", 800)) * time.Millisecond,
		LeaseSeconds:   getint("JUDGE_LEASE_SECONDS", 120),
		CppImage:       getenv("JUDGE_CPP_IMAGE", "oj-sandbox-cpp:latest"),
		JavaImage:      getenv("JUDGE_JAVA_IMAGE", "oj-sandbox-java:latest"),
		PythonImage:    getenv("JUDGE_PYTHON_IMAGE", "oj-sandbox-python:latest"),
		MaxOutputBytes: getint("JUDGE_MAX_OUTPUT_BYTES", 262144),
		TmpDir:         getenv("JUDGE_TMP_DIR", "/tmp/oj"),
		SandboxRoot:    getenv("JUDGE_SANDBOX_ROOT", "/app/sandboxes"),
		VolumeFrom:     getenv("JUDGE_VOLUME_FROM", ""),
		SandboxUser:    getenv("JUDGE_SANDBOX_USER", "65534:65534"),
		WorkerID:       fmt.Sprintf("judge-%s-%d", hostname, os.Getpid()),
	}
}

func (c Config) DSN() string {
	return fmt.Sprintf("%s:%s@tcp(%s:%d)/%s?parseTime=true&loc=Local&charset=utf8mb4",
		c.DBUser, c.DBPassword, c.DBHost, c.DBPort, c.DBName)
}

func getenv(key, fallback string) string {
	value := os.Getenv(key)
	if value == "" {
		return fallback
	}
	return value
}

func getint(key string, fallback int) int {
	value, err := strconv.Atoi(os.Getenv(key))
	if err != nil {
		return fallback
	}
	return value
}

