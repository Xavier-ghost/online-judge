# 沙箱安全实测报告

日期：2026-11-27
被测对象：`judge/oj-judge-go/internal/sandbox/sandbox.go`（Docker 沙箱）
测试方式：通过 `/api/submissions` 真实提交 6 个攻击程序，读取判定结果与**实际输出**（`oj_submission_case.actual_output`）
题目：`reverse-string`（3 个测试点，时限 1000ms / 内存 256MB）

## 结果总览

| # | 攻击 | 观测结果 | 判定 |
|---|---|---|---|
| 1 | 读 `/etc/passwd` | `READ: root:x:0:0:root:/root:/bin/bash` | **漏** |
| 2 | fork 炸弹（500 次 fork） | `FORKED 61`（第 62 个失败） | 拦住 |
| 3 | 申请 400MB 并逐页触碰 | `MEMORY_LIMIT_EXCEEDED` | 拦住 |
| 4 | 往工作目录写 512MB | `TIME_LIMIT_EXCEEDED`（1000ms 被杀） | 部分（无配额） |
| 5 | 向 stdout 输出 16MB | 落库 `actual_output` = **16,200,000 字节** | **漏** |
| 6 | 连接 1.1.1.1:80 | `CONNECT=-1 ERRNO=101`（ENETUNREACH） | 拦住 |

结论：**4 项拦住、2 项真漏、1 项部分有效**。

## 漏在哪、为什么、怎么修

### 漏洞 1：容器内以 root 运行，可读镜像内文件

- 现象：程序能打开 `/etc/passwd` 并读出 root 那一行
- 根因：`docker create` 没有 `--user`，容器内 UID 0；`--read-only` 只保证**不可写**，不保证**不可读**
- 影响：能读镜像里的一切文件（`/etc/hosts`、`/etc/resolv.conf`、语言运行时配置、可能的密钥文件）；配合 `--cap-drop ALL` 之后提权面已大幅收窄，但信息泄露是实的
- 修法：
  1. `--user 65534:65534`（nobody）运行；工作目录 `chown` 给 nobody
  2. `--tmpfs /etc:ro,size=1m` 或用 `--mount type=bind,src=/dev/null,dst=/etc/passwd` 遮蔽
  3. 最终形态：seccomp 白名单 `openat/read/write/exit_group` 等必要调用

### 漏洞 2：输出未截断就落库

- 现象：一个 16MB 输出的提交，把 16,200,000 字节写进了 `oj_submission_case.actual_output` 和 `oj_submission.test_case_results`
- 根因：配置里虽然有 `MaxOutputBytes: 262144`，但只在读输出文件时用于**判定**，没有作用于**落库**这一步
- 影响：一次提交即可让 MySQL 表膨胀十几 MB；连续提交 100 次就是 GB 级写入，能直接拖垮磁盘和备份
- 修法：
  1. 入库前统一 `trim(actualOutput, maxOutputBytes)`，与判定用同一常量
  2. `test_case_results` 的 JSON 里也截断（当前整段 JSON 直接 `json.Marshal` 后落库）
  3. 给 `actual_output` 列加长度约束或改用 `TEXT`/`MEDIUMTEXT` + 应用层限额

### 部分有效 3：磁盘没有配额

- 现象：写 512MB 的程序没被配额拦住，是被 CPU 时限（1000ms）杀掉的
- 根因：`-v workdir:/workspace:rw` 是宿主机目录直挂，`--read-only` 只保护根文件系统；`/tmp` 虽是 64MB tmpfs，但工作目录不受限
- 风险：写得更"省 CPU"的程序（`fallocate`、稀疏文件、缓慢追加）可以在时限内写出远超预期的数据，把宿主盘写满
- 修法：
  1. 工作目录改为 tmpfs 并给 `size=` 上限（如 `--tmpfs /workspace:rw,size=64m,exec`），代价是容器内看不到宿主文件、需在容器启动前把代码写进去
  2. 或保留 bind mount，但配合 `--storage-opt size=` （仅部分存储驱动支持）或用 quota 挂载点
  3. 判题结束后无论成败都清理目录（当前已清理，`/tmp/oj` 实测回到 4KB）

## 已验证有效的防护

| 防护 | 参数 | 实测证据 |
|---|---|---|
| 断网 | `--network none` | 连接外网 `errno 101 ENETUNREACH` |
| 进程数上限 | `--pids-limit 64` | fork 到第 62 个失败，输出 `FORKED 61` |
| 内存上限 | `--memory` / `--memory-swap` | 400MB 申请被判 MLE |
| 只读根 | `--read-only` | 未尝试写入验证（应补一条：写 `/etc/test` 应失败） |
| 能力剥夺 | `--cap-drop ALL` | 未单独验证（应补：`mount` / `ptrace` 应失败） |

## 建议的下一步（按性价比）

1. `--user 65534:65534` + 工作目录改权限（半小时，堵住漏洞 1 的主路径）
2. 入库前截断输出（半小时，堵住漏洞 2）
3. 工作目录换 tmpfs 限容（半天，缓解漏洞 3）
4. 把本文件里的 6 个用例做成脚本回归，每次改沙箱都跑（已在 `deploy/seed/fault_inject.py`）

## 复现方式

```bash
# 前提：docker compose up -d 已就绪，admin/Admin123456 可登录
py deploy/seed/fault_inject.py
```

脚本会逐个提交攻击程序，等判题结束后打印每个用例的判定、耗时、内存与实际输出。

---

# 第二轮：修复后复测（2026-11-27 下午）

## 改了什么

| 改动 | 位置 | 说明 |
|---|---|---|
| 沙箱降权 | `sandbox.go` `execute()` | `--user 65534:65534`，可用 `JUDGE_SANDBOX_USER` 覆盖 |
| 工作目录可写 | `sandbox.go` `Judge()` | `os.Chmod(workdir, 0o777)`；源码与输入文件 0644（0600 时编译器读不到） |
| 输出限长读取 | `sandbox.go` 新增 `readFileLimited()` | stdout 限 `MaxOutputBytes`，stderr 8KB，编译日志 64KB |
| 单文件写入上限 | `sandbox.go` 运行命令 | 前置 `ulimit -f 1024`（512 KB/文件），超限进程被 SIGXFSZ 杀掉 |
| 退出码映射 | `runtimeMessageFromExit()` | 153 → `file size limit exceeded`，137 → `killed (out of memory or signal 9)` |

## 复测结果

| # | 攻击 | 修复前 | 修复后 |
|---|---|---|---|
| 1 | 读 `/etc/passwd` | `READ: root:x:0:0:...` | 仍可读，但进程已降权：`uid=65534 gid=65534 euid=65534`（见下方"残余风险"） |
| 2 | fork 炸弹 | 拦住（`FORKED 61`） | 拦住（`FORKED 61`） |
| 3 | 内存炸弹 400MB | MLE | MLE |
| 4 | 写 512MB 磁盘 | `WROTE 512 MB`（260 ms） | **RE**：`file size limit exceeded` |
| 5 | 输出 16MB | 落库 **16,200,000** 字节 | **RE**：单文件上限先于入库截断触发；`char_length(actual_output)` 上限 262144 |
| 6 | 连 1.1.1.1:80 | `errno 101` | `errno 101` |

功能回归：正确的字符串反转解 → 3 个测试点全 AC，CPU 0 ms，内存 3072–3200 KB；死循环 → TLE 1000 ms。

## 残余风险（明确记录，不掩盖）

1. **`/etc/passwd` 仍可读**。降权之后读到的是容器镜像自己的文件（只有 `root:x:0:0`），不含宿主信息；要彻底堵需要 seccomp 拦 `openat` 或遮蔽挂载，优先级低于 seccomp 白名单。
2. **目录总量仍无配额**。`ulimit -f` 只限制单个文件，程序可以创建多个 512 KB 文件；1 秒时限与 `--pids-limit 64` 让上限大致落在几百 MB，仍建议改 tmpfs 挂载（见 `docs` 之外的优化建议）。
3. **无 seccomp**。危险系统调用（如 `socket`、部分 `io_uring` 操作）未被显式拒绝，目前依赖 capability 剥离与只读根文件系统兜底。
4. **judge 挂载 `docker.sock`**。等价于宿主机 root 权限，仅适用于本地/内网演示；公网部署前必须换 rootless Docker 或独立判题机。

## 复现

```bash
py deploy/seed/fault_inject.py
```

判题器镜像改动后需重建：

```bash
docker compose build judge && docker compose up -d judge
```

