package sandbox

import (
	"context"
	"fmt"
	"os"
	"os/exec"
	"path/filepath"
	"strconv"
	"strings"
	"time"

	"oj-judge-go/internal/config"
	"oj-judge-go/internal/queue"
)

type Runner struct {
	cfg config.Config
}

type processResult struct {
	ExitCode       int
	TimedOut       bool
	MemoryExceeded bool
	PeakMemoryKB   int
	// CPUTimeMS is the user+sys CPU time reported by the kernel (wait4 rusage),
	// i.e. the time actually spent by the submitted program. Container start-up
	// and image layers are deliberately excluded from it.
	CPUTimeMS  int
	WallTimeMS int
	// Duration measures the whole docker round trip (create/start/wait/rm) and is
	// only used for logging/diagnostics, never reported to users.
	Duration time.Duration
}

type languageSpec struct {
	image      string
	compileCmd string
	runCmd     string
}

func New(cfg config.Config) Runner {
	return Runner{cfg: cfg}
}

func EnsureImages(ctx context.Context, cfg config.Config) error {
	specs := []struct {
		image string
		dir   string
	}{
		{image: cfg.CppImage, dir: filepath.Join(cfg.SandboxRoot, "cpp")},
		{image: cfg.JavaImage, dir: filepath.Join(cfg.SandboxRoot, "java")},
		{image: cfg.PythonImage, dir: filepath.Join(cfg.SandboxRoot, "python")},
	}
	for _, spec := range specs {
		if err := ensureImage(ctx, spec.image, spec.dir); err != nil {
			return err
		}
	}
	return nil
}

func (r Runner) Judge(ctx context.Context, submission queue.Submission, problem queue.Problem, cases []queue.Testcase) queue.JudgeResult {
	workdir, err := os.MkdirTemp(r.cfg.TmpDir, fmt.Sprintf("sub-%d-*", submission.ID))
	if err != nil {
		return queue.JudgeResult{Status: "SYSTEM_ERROR", RuntimeErrorMessage: err.Error()}
	}
	defer os.RemoveAll(workdir)

	// The sandbox runs as an unprivileged user, so the working directory must be
	// writable by it: shell redirection (stdout-N.txt, stderr-N.txt), the compiled
	// binary and /usr/bin/time's report all land here.
	if err := os.Chmod(workdir, 0o777); err != nil {
		return queue.JudgeResult{Status: "SYSTEM_ERROR", RuntimeErrorMessage: err.Error()}
	}

	lang, err := r.prepare(workdir, submission.Language, submission.Code)
	if err != nil {
		return queue.JudgeResult{Status: "SYSTEM_ERROR", RuntimeErrorMessage: err.Error()}
	}

	if lang.compileCmd != "" {
		compileResult, err := r.execute(ctx, lang.image, workdir, lang.compileCmd, maxInt(problem.MemoryLimitMB, 512), 10*time.Second)
		compileLog := readFileLimited(filepath.Join(workdir, "compile.log"), 65536)
		if err != nil {
			return queue.JudgeResult{Status: "SYSTEM_ERROR", RuntimeErrorMessage: err.Error()}
		}
		if compileResult.TimedOut {
			return queue.JudgeResult{Status: "COMPILATION_ERROR", CompileErrorMessage: joinMessage("Compilation timeout", compileLog)}
		}
		if compileResult.MemoryExceeded {
			return queue.JudgeResult{Status: "COMPILATION_ERROR", CompileErrorMessage: joinMessage("Compilation memory limit exceeded", compileLog)}
		}
		if compileResult.ExitCode != 0 {
			return queue.JudgeResult{Status: "COMPILATION_ERROR", CompileErrorMessage: parseCompileError(compileLog)}
		}
	}

	if len(cases) == 0 {
		return queue.JudgeResult{Status: "SYSTEM_ERROR", RuntimeErrorMessage: "no test cases"}
	}

	caseResults := make([]queue.TestCaseResult, 0, len(cases))
	accepted := 0
	maxExecution := 0
	maxMemory := 0

	for _, tc := range cases {
		inputPath := filepath.Join(workdir, fmt.Sprintf("input-%d.txt", tc.Order))
		stdoutPath := filepath.Join(workdir, fmt.Sprintf("stdout-%d.txt", tc.Order))
		stderrPath := filepath.Join(workdir, fmt.Sprintf("stderr-%d.txt", tc.Order))
		if err := os.WriteFile(inputPath, []byte(tc.Input), 0o644); err != nil {
			return queue.JudgeResult{Status: "SYSTEM_ERROR", RuntimeErrorMessage: err.Error()}
		}

		timePath := filepath.Join(workdir, "time.txt")
		// ulimit -f caps the size of any file the program creates (unit: 512-byte
		// blocks). Without it a submission can fill the host disk: --read-only
		// protects the image, not the mounted working directory.
		fileSizeBlocks := maxInt(r.cfg.MaxOutputBytes/512*2, 1024)
		runCmd := fmt.Sprintf("ulimit -f %d 2>/dev/null; /usr/bin/time -f '%%U %%S %%e %%M' -o %s %s < %s > %s 2> %s",
			fileSizeBlocks,
			shellQuote(timePath),
			lang.runCmd,
			shellQuote(inputPath),
			shellQuote(stdoutPath),
			shellQuote(stderrPath))
		runResult, err := r.execute(ctx, lang.image, workdir, runCmd, problem.MemoryLimitMB, time.Duration(problem.TimeLimitMS+1000)*time.Millisecond)
		if err != nil {
			return queue.JudgeResult{Status: "SYSTEM_ERROR", RuntimeErrorMessage: err.Error()}
		}

		// A program that prints 16 MB must not be able to store 16 MB. Read at
		// most the configured cap and judge/store exactly what was read.
		stdout := readFileLimited(stdoutPath, r.cfg.MaxOutputBytes)
		stderr := readFileLimited(stderrPath, 8192)
		caseResult := buildCaseResult(tc, stdout, stderr, runResult)
		// Judge on CPU time, not on the docker round trip: a program that finishes
		// in 20ms must never be reported as TLE just because container start-up is
		// slow, and a program that burns 3s of CPU must take the TLE even if its
		// wall time looks short.
		if problem.TimeLimitMS > 0 && runResult.CPUTimeMS > problem.TimeLimitMS &&
			(caseResult.Status == "AC" || caseResult.Status == "WA") {
			caseResult.Status = "TLE"
			caseResult.Message = "cpu time limit exceeded"
		}
		// A killed run never gets to flush its /usr/bin/time line, so report the
		// limit instead of a misleading 0 ms.
		if caseResult.ExecutionTime == 0 && runResult.TimedOut {
			caseResult.ExecutionTime = problem.TimeLimitMS
		}
		caseResults = append(caseResults, caseResult)
		maxExecution = maxInt(maxExecution, caseResult.ExecutionTime)
		maxMemory = maxInt(maxMemory, caseResult.MemoryUsed)

		if caseResult.Status != "AC" {
			return queue.JudgeResult{
				Status:              caseStatusToSubmissionStatus(caseResult.Status),
				Score:               scoreFromAccepted(accepted, len(cases)),
				ExecutionTime:       maxExecution,
				MemoryUsed:          maxMemory,
				RuntimeErrorMessage: runtimeMessageFromCase(caseResult, stderr),
				TestCaseResults:     caseResults,
			}
		}
		accepted++
	}

	return queue.JudgeResult{
		Status:          "ACCEPTED",
		Score:           100,
		ExecutionTime:   maxExecution,
		MemoryUsed:      maxMemory,
		TestCaseResults: caseResults,
	}
}

func (r Runner) prepare(workdir, language, code string) (languageSpec, error) {
	switch strings.ToLower(language) {
	case "cpp":
		if err := os.WriteFile(filepath.Join(workdir, "main.cpp"), []byte(code), 0o644); err != nil {
			return languageSpec{}, err
		}
		return languageSpec{
			image:      r.cfg.CppImage,
			compileCmd: "/usr/bin/time -f '%U %S %e %M' -o time.txt g++ main.cpp -std=c++17 -O2 -pipe -s -o main > compile.log 2>&1",
			runCmd:     "./main",
		}, nil
	case "java":
		if err := os.WriteFile(filepath.Join(workdir, "Main.java"), []byte(code), 0o644); err != nil {
			return languageSpec{}, err
		}
		return languageSpec{
			image:      r.cfg.JavaImage,
			compileCmd: "/usr/bin/time -f '%U %S %e %M' -o time.txt javac Main.java > compile.log 2>&1",
			runCmd:     "java -Xmx256m -cp . Main",
		}, nil
	case "python":
		if err := os.WriteFile(filepath.Join(workdir, "main.py"), []byte(code), 0o644); err != nil {
			return languageSpec{}, err
		}
		return languageSpec{
			image:      r.cfg.PythonImage,
			compileCmd: "/usr/bin/time -f '%U %S %e %M' -o time.txt python -m py_compile main.py > compile.log 2>&1",
			runCmd:     "python -I -B main.py",
		}, nil
	default:
		return languageSpec{}, fmt.Errorf("unsupported language: %s", language)
	}
}

func (r Runner) execute(ctx context.Context, image, workdir, shellCmd string, memoryLimitMB int, timeout time.Duration) (processResult, error) {
	containerName := fmt.Sprintf("oj-run-%d-%d", time.Now().UnixNano(), os.Getpid())
	result := processResult{}
	args := []string{
		"create", "--name", containerName,
		"--network", "none",
		"--cpus", "1.0",
		"--memory", fmt.Sprintf("%dm", memoryLimitMB),
		"--memory-swap", fmt.Sprintf("%dm", memoryLimitMB),
		"--pids-limit", "64",
		"--read-only",
		"--security-opt", "no-new-privileges",
		"--cap-drop", "ALL",
		"--tmpfs", "/tmp:rw,noexec,nosuid,size=64m",
	}
	// Run as nobody: --read-only only makes the image unwritable, it does not
	// stop the program from running as uid 0 and reading whatever it can reach.
	if r.cfg.SandboxUser != "" {
		args = append(args, "--user", r.cfg.SandboxUser)
	}
	if r.cfg.VolumeFrom != "" {
		args = append(args, "--volumes-from", r.cfg.VolumeFrom, "-w", filepath.Clean(workdir))
	} else {
		args = append(args, "-v", filepath.Clean(workdir)+":/workspace:rw", "-w", "/workspace")
	}
	args = append(args, image, "sh", "-lc", shellCmd)

	if output, err := exec.CommandContext(ctx, "docker", args...).CombinedOutput(); err != nil {
		return result, fmt.Errorf("docker create: %w: %s", err, string(output))
	}
	defer func() {
		_, _ = exec.Command("docker", "rm", "-f", containerName).CombinedOutput()
	}()

	start := time.Now()
	if output, err := exec.CommandContext(ctx, "docker", "start", containerName).CombinedOutput(); err != nil {
		return result, fmt.Errorf("docker start: %w: %s", err, string(output))
	}

	waitCh := make(chan waitOutcome, 1)
	go func() {
		out, err := exec.CommandContext(context.Background(), "docker", "wait", containerName).CombinedOutput()
		waitCh <- waitOutcome{output: strings.TrimSpace(string(out)), err: err}
	}()

	timer := time.NewTimer(timeout)
	defer timer.Stop()

	var waitRes waitOutcome
	select {
	case waitRes = <-waitCh:
	case <-timer.C:
		result.TimedOut = true
		_, _ = exec.Command("docker", "kill", containerName).CombinedOutput()
		waitRes = <-waitCh
	case <-ctx.Done():
		result.TimedOut = true
		_, _ = exec.Command("docker", "kill", containerName).CombinedOutput()
		waitRes = <-waitCh
	}

	result.Duration = time.Since(start)
	// The kernel hands the child's resource usage back on exit; /usr/bin/time
	// prints user+sys CPU seconds, wall seconds and peak RSS (KB) from that rusage.
	// That is the only number we report - never the docker round trip above.
	if cpuMS, wallMS, peakKB := readTimeFile(filepath.Join(workdir, "time.txt")); peakKB > 0 {
		result.CPUTimeMS = cpuMS
		result.WallTimeMS = wallMS
		result.PeakMemoryKB = peakKB
	}
	if result.TimedOut || result.MemoryExceeded {
		return result, nil
	}

	exitCode, err := strconv.Atoi(waitRes.output)
	if err != nil {
		return result, fmt.Errorf("parse exit code: %w (%s)", err, waitRes.output)
	}
	result.ExitCode = exitCode
	oomKilled, _ := r.inspectOOM(containerName)
	if oomKilled || exitCode == 137 {
		result.MemoryExceeded = true
	}
	return result, nil
}

func (r Runner) inspectOOM(containerName string) (bool, error) {
	out, err := exec.Command("docker", "inspect", "-f", "{{.State.OOMKilled}}", containerName).CombinedOutput()
	if err != nil {
		return false, err
	}
	return strings.TrimSpace(string(out)) == "true", nil
}

func buildCaseResult(tc queue.Testcase, stdout, stderr string, result processResult) queue.TestCaseResult {
	caseResult := queue.TestCaseResult{
		CaseOrder:     tc.Order,
		ExecutionTime: result.CPUTimeMS,
		MemoryUsed:    result.PeakMemoryKB,
		Hidden:        tc.Hidden,
	}
	if !tc.Hidden {
		input := tc.Input
		expected := tc.Output
		actual := stdout
		caseResult.Input = &input
		caseResult.ExpectedOutput = &expected
		caseResult.ActualOutput = &actual
	}

	switch {
	case result.TimedOut:
		caseResult.Status = "TLE"
		caseResult.Message = "runtime timeout"
	case result.MemoryExceeded:
		caseResult.Status = "MLE"
		caseResult.Message = "memory limit exceeded"
	case result.ExitCode != 0:
		caseResult.Status = "RE"
		caseResult.Message = runtimeMessageFromExit(result.ExitCode, stderr)
	case normalizeOutput(stdout) == normalizeOutput(tc.Output):
		caseResult.Status = "AC"
		caseResult.Message = "OK"
	case normalizeWhitespace(stdout) == normalizeWhitespace(tc.Output):
		caseResult.Status = "PE"
		caseResult.Message = "presentation error"
	default:
		caseResult.Status = "WA"
		caseResult.Message = "wrong answer"
	}
	return caseResult
}

func caseStatusToSubmissionStatus(caseStatus string) string {
	switch caseStatus {
	case "WA":
		return "WRONG_ANSWER"
	case "TLE":
		return "TIME_LIMIT_EXCEEDED"
	case "MLE":
		return "MEMORY_LIMIT_EXCEEDED"
	case "RE":
		return "RUNTIME_ERROR"
	case "PE":
		return "PRESENTATION_ERROR"
	default:
		return "SYSTEM_ERROR"
	}
}

func scoreFromAccepted(accepted, total int) int {
	if total <= 0 {
		return 0
	}
	return int(float64(accepted) * 100 / float64(total))
}

func maxInt(a, b int) int {
	if a > b {
		return a
	}
	return b
}

func runtimeMessageFromCase(result queue.TestCaseResult, stderr string) string {
	if result.Message != "" {
		return result.Message
	}
	return runtimeMessageFromExit(1, stderr)
}

func runtimeMessageFromExit(exitCode int, stderr string) string {
	suffix := strings.TrimSpace(stderr)
	var head string
	switch exitCode {
	case 139:
		head = "Segmentation Fault"
	case 136:
		head = "Floating Point Exception"
	case 1:
		head = "runtime error"
	case 153:
		// 128 + SIGXFSZ: the program tried to write a file bigger than the
		// per-file cap set with `ulimit -f`.
		head = "file size limit exceeded"
	case 137:
		head = "killed (out of memory or signal 9)"
	default:
		head = fmt.Sprintf("runtime error (exit code %d)", exitCode)
	}
	if suffix == "" {
		return head
	}
	return head + "\n" + suffix
}

func parseCompileError(raw string) string {
	raw = strings.TrimSpace(raw)
	if raw == "" {
		return "compilation failed"
	}
	return raw
}

func normalizeOutput(text string) string {
	text = strings.ReplaceAll(text, "\r\n", "\n")
	text = strings.ReplaceAll(text, "\r", "\n")
	lines := strings.Split(text, "\n")
	for i := range lines {
		lines[i] = strings.TrimRight(lines[i], " \t")
	}
	return strings.TrimRight(strings.Join(lines, "\n"), "\n")
}

func normalizeWhitespace(text string) string {
	return strings.Join(strings.Fields(text), " ")
}

func readFile(path string) string {
	data, err := os.ReadFile(path)
	if err != nil {
		return ""
	}
	return string(data)
}

// readFileLimited reads at most maxBytes from path. It is used for anything
// that comes back from the sandbox (stdout, stderr, compile log) so a
// submission cannot inflate memory usage or the database.
func readFileLimited(path string, maxBytes int) string {
	f, err := os.Open(path)
	if err != nil {
		return ""
	}
	defer f.Close()
	if maxBytes <= 0 {
		return ""
	}
	buf := make([]byte, maxBytes)
	total := 0
	for total < maxBytes {
		n, err := f.Read(buf[total:])
		total += n
		if err != nil {
			break
		}
	}
	return string(buf[:total])
}

// readTimeFile parses the single line written by
// `/usr/bin/time -f '%U %S %e %M' -o time.txt`, i.e. "user sys wall peakKB".
// CPU time is user+sys: it is what the judge compares against the time limit.
func readTimeFile(path string) (cpuMS, wallMS, peakKB int) {
	fields := strings.Fields(strings.TrimSpace(readFile(path)))
	if len(fields) < 4 {
		return 0, 0, 0
	}
	user, errU := strconv.ParseFloat(fields[0], 64)
	sys, errS := strconv.ParseFloat(fields[1], 64)
	wall, errW := strconv.ParseFloat(fields[2], 64)
	peak, errP := strconv.Atoi(fields[3])
	if errU != nil || errS != nil || errW != nil || errP != nil {
		return 0, 0, 0
	}
	return int((user + sys) * 1000), int(wall * 1000), peak
}

func shellQuote(value string) string {
	return "'" + strings.ReplaceAll(value, "'", `'\''`) + "'"
}

func joinMessage(head, tail string) string {
	if tail == "" {
		return head
	}
	return head + "\n" + tail
}

func ensureImage(ctx context.Context, image, dir string) error {
	check := exec.CommandContext(ctx, "docker", "image", "inspect", image)
	if err := check.Run(); err == nil {
		return nil
	}
	build := exec.CommandContext(ctx, "docker", "build", "-t", image, "-f", filepath.Join(dir, "Dockerfile"), dir)
	output, err := build.CombinedOutput()
	if err != nil {
		return fmt.Errorf("build sandbox image %s: %w: %s", image, err, string(output))
	}
	return nil
}

type waitOutcome struct {
	output string
	err    error
}
