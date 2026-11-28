# 高校教学 OJ 平台总体设计

> **现状说明（2026-11）**：本文是最初的总体设计稿，比当前代码"想要的更多"。
> 实际落地的部分：前后端分离、六容器部署、Redis 三级优先队列、Go 判题 worker、Docker 隔离沙箱。
> **已删掉的部分**：教学班级 / 作业 / 成绩导出 / HUSTOJ 历史数据迁移四个模块（见 `sql/003_remove_teaching_modules.sql`）；
> 本文中标为"迁移与导入模块""成绩导出模块"的方框不再存在。
> 判题测量链路已在 2026-11 重构，详见根目录 README 与 [`security-probe.md`](security-probe.md)。

## 1. 目标

本方案面向高校教学、作业、考试与竞赛场景，采用前后端分离、多服务、全 Docker 化部署，核心目标是替换老式 HUSTOJ 架构，形成可扩展、可迁移、可审计的现代化在线评测平台。

## 2. 六层架构

```mermaid
flowchart LR
  U[师生与管理员] --> G[Nginx 接入层]
  G --> F[前端应用层<br/>Vue3 + TypeScript + Element Plus]
  G --> B[后端业务服务层<br/>Spring Boot 3 + MyBatis-Plus + Spring Security]
  F -->|REST/JSON| B
  B --> D[(MySQL 8<br/>业务数据持久化)]
  B --> R[(Redis<br/>缓存/会话/限流)]
  B --> Q[判题任务表/任务分发]
  Q --> J[核心评测层<br/>Go 判题服务]
  J --> S[Docker 隔离沙箱<br/>CPU/内存/时间/网络限制]
  J --> D
  B --> M[迁移与导入模块<br/>HUSTOJ 历史数据映射]
  B --> E[成绩导出模块<br/>CSV/Excel/批量下载]
```

## 3. 关键流程

### 提交判题

```mermaid
sequenceDiagram
  participant FE as 前端
  participant BE as Spring Boot API
  participant DB as MySQL
  participant J as Go 判题服务
  participant D as Docker 沙箱

  FE->>BE: POST /api/submissions
  BE->>DB: 写入 submission + judge_job
  J->>DB: 抢占 pending 任务
  J->>D: docker run --network none --cpus ... 执行编译/运行
  D-->>J: 编译/运行结果
  J->>DB: 回写 verdict / case results
  FE->>BE: 查询提交详情
```

### 教学管理

1. 教师创建班级并导入学生名单。
2. 教师创建作业/考试，绑定题目与分值。
3. 学生提交代码，系统自动判题并累计成绩。
4. 支持按班级或作业导出成绩。
5. 支持 HUSTOJ 历史题库、提交记录、班级数据迁移。

## 4. 模块划分

### 后端业务服务

- `auth`：登录、注册、JWT、权限控制
- `user`：用户、角色、学生档案
- `classroom`：班级、成员、导入导出
- `problem`：题库、样例、测试点、可见性
- `assignment`：作业/考试发布、题目绑定、截止时间
- `contest`：竞赛场景扩展
- `submission`：提交、状态查询、成绩统计
- `export`：成绩导出、报表下载
- `migration`：HUSTOJ 历史数据导入与映射
- `system`：审计、配置、健康检查

### 核心评测层

- 任务轮询：MySQL `oj_judge_job`
- 任务租约：lease 过期自动重排
- 隔离执行：Docker 容器沙箱
- 资源限制：CPU / 内存 / 网络 / PIDs / 文件写入
- 语言支持：C++17、Java 17 起步
- 结果回写：提交状态、单测结果、编译日志、运行日志

## 5. 数据库设计总览

### 核心表

| 表名 | 作用 |
| --- | --- |
| `sys_user` | 用户与角色 |
| `sys_class` | 班级主数据 |
| `sys_class_member` | 班级成员关系 |
| `oj_problem` | 题目主表 |
| `oj_problem_sample` | 样例数据 |
| `oj_problem_testcase` | 隐藏测试点 |
| `oj_assignment` | 作业/考试 |
| `oj_assignment_problem` | 作业题目绑定 |
| `oj_contest` | 竞赛扩展 |
| `oj_contest_problem` | 竞赛题目绑定 |
| `oj_submission` | 提交记录 |
| `oj_submission_case` | 单测试点判题结果 |
| `oj_judge_job` | 判题队列 |
| `oj_code_plagiarism` | 查重结果 |
| `oj_score_export_job` | 成绩导出任务 |
| `oj_legacy_mapping` | HUSTOJ 映射与迁移追踪 |
| `oj_worker_heartbeat` | 判题 worker 心跳 |
| `sys_audit_log` | 审计日志 |
| `sys_config` | 系统配置 |

### 设计原则

- 主键统一使用自增 `BIGINT`
- 业务编号独立保留，如 `submission_no`、`problem_code`
- 提交与判题解耦，使用任务表异步处理
- 课表/作业/竞赛结构分层，便于后续扩展
- 迁移表保留旧系统映射，方便分批导入与回溯

## 6. 代码结构

```text
backend/oj-backend/
  src/main/java/com/hustoj/oj/
    OjApplication.java
    common/
      api/
      config/
      exception/
      security/
    auth/
    user/
    classroom/
    problem/
    assignment/
    contest/
    submission/
    export/
    migration/
    system/
  src/main/resources/

frontend/oj-web/
  src/
    api/
    components/
    layouts/
    router/
    stores/
    views/

judge/oj-judge-go/
  cmd/judge/
  internal/config/
  internal/queue/
  internal/sandbox/
  internal/worker/

sql/
  001_schema.sql

deploy/
  nginx/
```

## 7. 部署方式

```bash
docker compose up -d --build
```

访问入口：

- `http://localhost/`：前端
- `http://localhost/api/...`：后端接口
- `MySQL` 与 `Redis` 仅在 compose 网络内通信

