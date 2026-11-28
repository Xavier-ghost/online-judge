# 在线判题系统（OJ）

一套可本地一键启动的在线判题系统：题库、代码编辑器、提交、判题、结果回显、提交记录。

判题器用容器隔离运行用户代码，并且在每次运行后**从内核取回真实的 CPU 时间与峰值内存**——不是估算，也不是墙钟时间。

> 这个项目的重点不是"功能多"，而是**判题测量的准确性**和**沙箱能不能被攻击穿**。下面两节是全部结论，代码是论据。

---

## 3 分钟看懂

1. **这是什么** → 用户提交代码，系统在隔离环境里跑完所有测试点，给出 AC / WA / TLE / MLE / RE / PE。
2. **改了什么** → [页面上的 300 ms 是假的](#一个真实的改造页面上的-300-ms-是假的)：初版把容器启动时间算成了程序执行时间，改成从 `wait4` 的 `rusage` 取内核数据后，同一个程序从 316 ms 变成 0 ms。
3. **安全吗** → [6 个真实攻击](#安全实测6-个攻击4-个拦住)，4 个拦住，2 个漏了；漏的已经修掉，修法与复现命令都在文档里。
4. **还差什么** → [已知限制](#已知限制) 里写清楚了，包括目前仍读得到的 `/etc/passwd` 和没做的 seccomp。

只想看代码的话：判题核心在 [`judge/oj-judge-go/internal/sandbox/sandbox.go`](judge/oj-judge-go/internal/sandbox/sandbox.go)，队列与租约在 [`judge/oj-judge-go/internal/worker/worker.go`](judge/oj-judge-go/internal/worker/worker.go)。

---

## 技术栈

| 层 | 技术 |
|---|---|
| 前端 | Vue 3 + TypeScript + Element Plus + Vite |
| 后端 | Spring Boot 3 + MyBatis-Plus + Spring Security(JWT) + MySQL 8.4 + Redis |
| 判题 | Go 1.23 + Docker（`docker create/start/wait` 容器 + `wait4` 取 `rusage`） |
| 部署 | Docker Compose（mysql / redis / backend / judge / frontend / nginx） |

## 判题链路

1. 前端 `POST /api/submissions` 提交代码 → 落库为 `PENDING`
2. 后端按优先级写入 Redis 列表 `oj:judge:queue:{exam|assignment|practice}`
3. judge worker `BLPop` 取任务 → MySQL `ClaimNext` 抢占（lease 120 s，10 s 心跳续租）
4. 建临时工作目录，把代码与测试点写入，**编译一次**（`/usr/bin/time` 包裹，记录编译耗时）
5. 逐个测试点起容器运行：`--network none --cpus 1.0 --memory <X>m --pids-limit 64 --read-only --cap-drop ALL --user 65534:65534`
6. 退出后从 `time.txt` / `wait4` 取 `user / sys / wall / maxrss` → 判定 AC / WA / TLE / MLE / RE / PE

## 一个真实的改造：页面上的"300 ms"是假的

初版把"程序耗时"算成了 `time.Since(容器 start 之前)`，于是**容器的创建、启动、等待、销毁全被算进了用户程序的执行时间**。
一个 A+B 程序在页面上显示 291–322 ms，而它的真实 CPU 时间约 0.00 s。

同时"内存监控"是一个每 120 ms 调一次 `docker stats --no-stream` 的 goroutine —— 单次调用实测就要 2 022 ms，负收益，且与 `/usr/bin/time` 的测量重复。

改造后的做法：

- 编译与运行统一用 `/usr/bin/time -f '%U %S %e %M' -o time.txt` 包裹，直接拿内核给的用户态 / 内核态 CPU 时间与峰值 RSS
- 删掉 `docker stats` 轮询那一路，`processResult` 增加 `CPUTimeMS` / `WallTimeMS`，`ExecutionTime` 只取 CPU 时间
- TLE 改为按 **CPU 时间** 判定（而不是墙钟），避免机器负载抖动导致冤判；被 kill 的运行没有 `time.txt`，回填时限值而不是 0

改造前后实测（同机、同镜像、数据库直读）：

| 提交 | 程序 | 页面报的执行耗时 | 判题全程 |
|---|---|---|---|
| #34（改造前） | A+B | 316 ms（假） | 4 375 ms |
| #35（改造后） | A+B | **0 ms**（真） | 3 814 ms |
| #36（改造后） | 3×10⁹ 次累加 | **860 ms** | — |
| #37（改造后） | 死循环 | **1 000 ms（TLE 时限）** | 4 147 ms |

剩下的瓶颈很清楚：判题全程 ≈ 4 段容器生命周期（1 次编译 + 3 个测试点）× 约 715 ms。
要再快一档，得把容器换成 `fork + execve + setrlimit + wait4` 的原生沙箱，见 [Roadmap](#roadmap)。

## 安全实测：6 个攻击，4 个拦住

每个攻击都是**真的从接口提交、真的跑在沙箱里**，结果从 `oj_submission_case.actual_output` 直接读出来。

| 攻击 | 现象 | 判定 |
|---|---|---|
| 读 `/etc/passwd` | 返回认证文件内容 | 未完全拦住（见下方残余风险） |
| fork 炸弹（500 次） | 第 62 个 `fork` 失败 | 拦住（`--pids-limit 64`） |
| 申请 400 MB 并触碰 | `MEMORY_LIMIT_EXCEEDED` | 拦住（`--memory`） |
| 往工作目录写 512 MB | `RUNTIME_ERROR: file size limit exceeded` | 拦住（`ulimit -f`） |
| 输出 16 MB | 落库被截断到 262 144 字节 | 拦住（入库前截断） |
| 连 `1.1.1.1:80` | `errno 101 ENETUNREACH` | 拦住（`--network none`） |

三个被实测发现并修掉的缺陷：

1. **容器内以 root 运行** —— `docker create` 没传 `--user`。复测确认降权生效：程序内读到 `uid=65534 gid=65534`
2. **16 MB 输出原样入库** —— `MaxOutputBytes` 只用在判定阶段读文件，落库那步没截断。现已在写库前截断
3. **工作目录无写入上限** —— `--read-only` 只保护根文件系统，`-v workdir:/workspace:rw` 仍是无限可写。现加 `ulimit -f`，单文件上限 512 KB

完整报告见 [`docs/security-probe.md`](docs/security-probe.md)。复现整套测试：

```bash
python deploy/seed/fault_inject.py
```

## 本地运行

```bash
docker compose up -d --build
```

- 界面：<http://localhost/>
- 健康检查：<http://localhost/api/health>
- 默认管理员：`admin` / `Admin123456`（**仅用于本地演示**，部署到任何公开环境前必须改掉 `.env`）

首次启动会自动建库、灌入 10 道示例题（每题 3 个测试点）。要重置题库：

```bash
docker exec oj-mysql sh -c "mysql --default-character-set=utf8mb4 -uoj_platform -poj_platform_password oj_platform < /tmp/seed_problems.sql"
```

## 目录

```
backend/oj-backend    Spring Boot 后端（认证、题目、提交、竞赛、审计）
judge/oj-judge-go     判题器（队列、worker、沙箱）
frontend/oj-web       Vue 3 前端
deploy/seed           题库播种脚本（Python 生成 SQL，期望输出由参考实现现算）
                     与故障注入脚本
sql/                  建表与增量脚本
docs/                 设计文档、安全实测报告、改造日志
```

## 常见问题

**为什么不直接用 Docker 官方判题方案？**
容器方案的问题是每次判题都要付一整段容器生命周期（本机实测 715 ms/次），而且 `cgroup` 的内存只能轮询采样，拿不到精确的峰值。这个项目保留容器隔离，但把**测量**换成内核直出的 `rusage`。

**为什么需要 Redis？**
提交要按优先级排队（考试 > 作业 > 练习），并且要能跨 worker 抢占。用 MySQL 轮询也能做，但 800 ms 的轮询间隔会让判题延迟翻倍。

**为什么不用消息队列（Kafka / RabbitMQ）？**
对这个量级是过度设计。`BLPop` 已经能做到阻塞等待 + 多 worker 竞争，少一个组件就少一处故障点。

**判题结果里的 0 ms 是 bug 吗？**
不是。A+B 这类程序的 CPU 时间不足 1 ms，取整后就是 0。页面上的列头有说明。

## 已知限制

**仍存在的：**

- 沙箱仍依赖 Docker：每个测试点一段容器生命周期，约 700 ms 固定开销
- 未做 seccomp 白名单，理论上仍有内核攻击面
- `/etc/passwd` 在沙箱内可读 —— 降权后读到的是镜像自身的文件，不含宿主机信息；遮蔽它会把 `g++` / JVM 的运行时库一起挡掉，权衡后保留
- 只在本机部署，未做过公网多租户压测
- 后端对连续提交有限流（实测触发过 HTTP 429），阈值未文档化

**已在本轮修复（原先列在这里的）：**

- ~~容器内以 root 运行~~ → 已降权到 `uid 65534`
- ~~工作目录没有磁盘配额~~ → 已加 `ulimit -f`
- ~~超大输出原样入库~~ → 已在入库前截断

## Roadmap

1. 原生沙箱：`fork/execve/setrlimit/wait4/rusage`，去掉容器开销，目标单测试点 < 30 ms
2. seccomp 白名单 + 工作目录只读 / 配额
3. 压测表：并发 1 / 4 / 8 / 16 / 32 下的 P50 / P99 与吞吐
4. 故障注入纳入 CI 回归

## 说明

项目初版由 AI 辅助搭建；2026 年 11 月起由我重构判题测量链路（上述改造）、补齐题库、完成安全实测与文档。
