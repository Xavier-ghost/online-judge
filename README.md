# 在线判题系统（OJ）

一套可本地一键启动的在线判题系统：题库、编辑器、提交、判题、结果回显、提交记录。
判题器用容器隔离运行用户代码，并在每次运行后从内核取回**真实的 CPU 时间与峰值内存**。

## 技术栈

| 层 | 技术 |
|---|---|
| 前端 | Vue 3 + TypeScript + Element Plus + Vite |
| 后端 | Spring Boot 3 + MyBatis-Plus + Spring Security(JWT) + MySQL 8.4 + Redis |
| 判题 | Go 1.23 + Docker（`fork/exec` 容器 + `wait4` 取 `rusage`） |
| 部署 | Docker Compose（mysql / redis / backend / judge / frontend / nginx） |

## 判题链路

1. 前端 `POST /api/submissions` 提交代码 → 落库为 `PENDING`
2. 后端按优先级写入 Redis 列表 `oj:judge:queue:{exam|assignment|practice}`
3. judge worker `BLPop` 取任务 → MySQL `ClaimNext` 抢占（lease 120s，10s 心跳续租）
4. 建临时工作目录，把代码和测试点写入，**编译一次**（`/usr/bin/time` 包裹，记录编译耗时）
5. 逐个测试点起容器运行：`--network none --cpus 1.0 --memory <X>m --pids-limit 64 --read-only --cap-drop ALL`
6. 退出后用 `wait4` 的 `rusage` 取 `ru_utime/ru_stime/ru_maxrss` → 判定 AC / WA / TLE / MLE / RE / PE

## 一个真实的改造：页面上的"300 ms"是假的

初版把"程序耗时"算成了 `time.Since(容器 start 之前)`，于是**容器的创建、启动、等待、销毁全被算进了用户程序的执行时间**。
一个 A+B 程序在页面上显示 291–322 ms，而它的真实 CPU 时间约 0.00 s。
同时"内存监控"是一个每 120 ms 调一次 `docker stats --no-stream` 的 goroutine —— 单次调用实测就要 2 022 ms，负收益，且与 `/usr/bin/time` 的测量重复。

改造后的做法：

- 编译与运行统一用 `/usr/bin/time -f '%U %S %e %M' -o time.txt` 包裹，直接拿内核给的用户态/内核态 CPU 时间与峰值 RSS
- 删掉 `docker stats` 轮询那一路，`processResult` 增加 `CPUTimeMS` / `WallTimeMS` 两个字段，`ExecutionTime` 只取 CPU 时间
- TLE 改为按 **CPU 时间** 判定（而不是墙钟），避免机器负载抖动导致冤判；被 kill 的运行没有 `time.txt`，回填时限值而不是 0

改造前后实测（同机、同镜像、数据库直读）：

| 提交 | 程序 | 页面报的执行耗时 | 判题全程 |
|---|---|---|---|
| #34（改造前） | A+B | 316 ms（假） | 4 375 ms |
| #35（改造后） | A+B | **0 ms**（真） | 3 814 ms |
| #36（改造后） | 3×10⁹ 次累加 | **860 ms** | — |
| #37（改造后） | 死循环 | **1 000 ms（TLE 时限）** | 4 147 ms |

剩下的瓶颈很清楚：判题全程 ≈ 4 段容器生命周期（1 次编译 + 3 个测试点）× 约 715 ms。
要再快一档，得把容器换成 `fork + execve + setrlimit + wait4` 的原生沙箱，这也是 Roadmap 里的下一步。

## 本地运行

```bash
docker compose up -d --build
```

- 界面：<http://localhost/>
- 健康检查：<http://localhost/api/health>
- 默认管理员：`admin` / `Admin123456`

## 目录

```
backend/oj-backend    Spring Boot 后端（认证、题目、提交、竞赛、审计）
judge/oj-judge-go     判题器（队列、worker、沙箱）
frontend/oj-web       Vue 3 前端
deploy/seed           题库播种脚本（Python 生成 SQL，期望输出由参考实现现算）
sql/                  建表与增量脚本
docs/                 设计文档与改造日志
```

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

1. **容器内以 root 运行** —— `docker create` 没传 `--user`。复测已确认降权生效：程序内读到 `uid=65534 gid=65534`
2. **16 MB 输出原样入库** —— `MaxOutputBytes` 只用在判定阶段读文件，落库那步没截断。现已在写库前截断
3. **工作目录无写入上限** —— `--read-only` 只保护根文件系统，`-v workdir:/workspace:rw` 仍是无限可写。现加 `ulimit -f`，单文件上限 512 KB

复现整套测试：

```bash
python deploy/seed/fault_inject.py
```

## 已知限制

**仍存在的：**

- 沙箱仍依赖 Docker：每个测试点一段容器生命周期，约 700 ms 固定开销
- 未做 seccomp 白名单，理论上仍有内核攻击面
- `/etc/passwd` 在沙箱内可读 —— 降权后读到的是镜像自身的文件，不含宿主机信息；遮蔽它会把 `g++`/JVM 的运行时库一起挡掉，权衡后保留
- 只在本机部署，未做过公网多租户压测
- 后端对连续提交有限流（实测触发过 HTTP 429），阈值未文档化

**已在本轮修复（原先列在这里的）：**

- ~~容器内以 root 运行~~ → 已降权到 `uid 65534`
- ~~工作目录没有磁盘配额~~ → 已加 `ulimit -f`
- ~~超大输出原样入库~~ → 已在入库前截断

## Roadmap

1. 原生沙箱：`fork/execve/setrlimit/wait4/rusage`，去掉容器开销，目标单测试点 < 30 ms
2. 降权到 `nobody` + seccomp 白名单 + 工作目录只读/配额
3. 压测表：并发 1/4/8/16/32 下的 P50/P99 与吞吐
4. 故障注入回归：fork 炸弹、内存炸弹、写满磁盘、读 `/etc/passwd`、输出炸弹

## 说明

项目初版由 AI 辅助搭建；2026 年 11 月起由我重构判题测量链路（上述改造）、补齐题库与文档。
