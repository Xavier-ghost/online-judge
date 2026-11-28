package queue

import "time"

type Problem struct {
	ID            int64
	Title         string
	TimeLimitMS   int
	MemoryLimitMB int
}

type Submission struct {
	ID          int64
	AssignmentID *int64
	ContestID    *int64
	ProblemID    int64
	UserID       int64
	Language     string
	Code         string
	Status       string
	RetryCount   int
	Priority     int
}

type Testcase struct {
	Order  int
	Input  string
	Output string
	Hidden bool
}

type ClaimedJob struct {
	JobID        int64
	SubmissionID int64
	Priority     int
	RetryCount   int
}

type JudgeResult struct {
	Status               string `json:"status"`
	Score                int    `json:"score"`
	ExecutionTime        int    `json:"executionTime"`
	MemoryUsed           int    `json:"memoryUsed"`
	CompileErrorMessage  string `json:"compileErrorMessage"`
	RuntimeErrorMessage  string `json:"runtimeErrorMessage"`
	TestCaseResults      []TestCaseResult `json:"testCaseResults"`
}

type TestCaseResult struct {
	CaseOrder      int     `json:"caseOrder"`
	Status         string  `json:"status"`
	ExecutionTime   int     `json:"executionTime"`
	MemoryUsed      int     `json:"memoryUsed"`
	Input           *string `json:"input,omitempty"`
	ExpectedOutput  *string `json:"expectedOutput,omitempty"`
	ActualOutput    *string `json:"actualOutput,omitempty"`
	Hidden          bool    `json:"hidden"`
	Message         string  `json:"message"`
}

type WorkerHeartbeat struct {
	WorkerID           string
	WorkerType         string
	Hostname           string
	PID                int
	Status             string
	CurrentJobID       *int64
	CurrentJobStartedAt *time.Time
	Note               string
	LastSeenAt         time.Time
}
