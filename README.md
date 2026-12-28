<div align="center">

# 实验室设备管理系统

**基于 Spring Boot + Vue 3 的高校实验室设备全生命周期管理平台**

设备建档 · 借用审批 · 领用归还 · 维修报废 · 耗材库存 · 统计导出

[![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![MyBatis-Plus](https://img.shields.io/badge/MyBatis--Plus-3.5.7-2E7D32)](https://baomidou.com/)
[![Vue](https://img.shields.io/badge/Vue-3.5-4FC08D?logo=vuedotjs&logoColor=white)](https://vuejs.org/)
[![Element Plus](https://img.shields.io/badge/Element%20Plus-2.9-409EFF?logo=element&logoColor=white)](https://element-plus.org/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?logo=mysql&logoColor=white)](https://www.mysql.com/)

云南工商学院毕业设计《基于 SpringBoot+Vue 的实验室设备管理系统设计与实现》

</div>

---

## 项目定位

面向高校实验室的 **B/S 架构、前后端分离** 设备管理系统，解决实验室设备「台账不清、借还靠纸、维修无跟踪、耗材无预警」的问题。系统以借用状态机为核心，覆盖设备从建档、借用、领用、续借、归还验收到维修、报废的完整生命周期，并提供耗材出入库、公告、统计报表与操作审计。

| 指标 | 规模 |
| --- | --- |
| 后端 | 13 个 Controller、60 个 REST 接口、约 110 个 Java 源文件 |
| 前端 | 14 个页面（含登录、仪表盘、404）、角色动态菜单、ECharts 可视化 |
| 数据库 | 10 张表、建表 + 演示数据脚本均可重复执行 |
| 文档 | 需求与业务规则、数据库设计、接口清单、部署说明、测试记录、架构图 |
| 验证 | 后端编译打包成功、17 个单元测试全过、前端构建成功 |

## 核心亮点

- **借还状态机严谨**：待审批不占用设备，审批通过才锁定为待领用；领用、续借、归还验收、损坏转维修、逾期提醒全流程留痕，关键记录不物理删除。
- **并发一致性**：审批通过、设备状态更新、占用记录写入同一事务；状态条件更新 + 乐观锁防并发重复审批、重复归还，冲突统一返回 `409`。
- **后端强制权限**：BCrypt 密码散列、Token 鉴权拦截器、RBAC 三角色；逐请求校验角色、实验室归属与记录所有权，跨实验室越权与操作他人记录返回 `403`，不依赖前端隐藏菜单。
- **耗材防超卖**：入库 / 领用出库 / 流水对账，库存不足拒绝出库，低库存自动预警。
- **开箱可演示**：前端内置与真实接口同契约的演示数据层，后端未启动也能完整走通三角色流程（界面明确标注演示模式）；连上 MySQL 后切换真实后端。
- **工程规范**：统一响应 `{code, message, data}`、分页契约、全局异常处理、VO 隔离密码散列、操作日志审计、环境变量注入密钥、Docker Compose 一键起 MySQL。

## 功能模块

| 模块 | 功能 |
| --- | --- |
| 仪表盘 | 设备/借用/逾期/预警统计卡片，状态分布、借用趋势、分类占比图表，待办提醒 |
| 设备台账 | 设备建档、检索筛选、状态管理（可借/待领用/借出/维修/停用/报废）、详情 |
| 实验室管理 | 实验室维护、负责人指定、启停 |
| 借用管理 | 申请、审批/驳回、领用确认、续借申请与审批、归还登记与验收、取消、逾期标记 |
| 维修报废 | 故障报修、派单、维修完成、报废申请与两段审批 |
| 耗材管理 | 耗材建档、入库/出库、库存流水、低库存预警 |
| 公告通知 | 公告发布/编辑/置顶、通知中心 |
| 用户与角色 | 账号开通、禁用、角色分配、重置密码 |
| 统计报表 | 利用率、借用排行、设备与借用数据导出 |
| 系统管理 | 操作日志查询、借用期限/续借次数等参数设置、个人中心 |

## 角色与权限

| 能力 | 学生借用者 `BORROWER` | 实验室管理员 `LAB_ADMIN` | 系统管理员 `SYSTEM_ADMIN` |
| --- | :---: | :---: | :---: |
| 浏览可借设备、查看公告 | ✅ | ✅ | ✅ |
| 提交/取消借用、续借、归还登记、报修 | ✅（本人记录） | — | — |
| 借用审批、领用确认、归还验收 | — | ✅（所辖实验室） | ✅（全部） |
| 设备台账、耗材出入库、维修派单 | — | ✅（所辖实验室） | ✅（全部） |
| 报废申请 / 报废审批 | — | 申请 | 审批 |
| 实验室维护、用户与角色、系统设置、操作日志 | — | — | ✅ |

> 教师与学生同属借用者角色。实验室管理员仅能管理本人负责的实验室，后端逐请求校验。

## 系统架构

```mermaid
flowchart LR
    subgraph FE["前端 Vue 3 + Element Plus"]
        V["14 个页面 / 角色动态菜单"]
        S["Pinia 状态 + Axios"]
        D["演示数据层（同契约，离线可演）"]
    end
    subgraph BE["后端 Spring Boot 3.3.5"]
        C["13 个 Controller / 60 个 REST 接口"]
        SV["Service 业务层（状态机 / 事务 / 并发控制）"]
        SEC["Token 鉴权拦截器 + RBAC + 归属校验"]
        MP["MyBatis-Plus Mapper"]
    end
    DB[("MySQL 8.0<br/>10 张表 · utf8mb4")]
    V --> S -->|"RESTful JSON<br/>Authorization: Bearer"| SEC --> C --> SV --> MP --> DB
    S -.->|"后端未启动时"| D
```

## 借还状态机

```mermaid
stateDiagram-v2
    [*] --> 待审批: 借用者提交申请（不占用设备）
    待审批 --> 已驳回: 管理员驳回
    待审批 --> 已取消: 借用者取消
    待审批 --> 待领用: 审批通过（事务内锁定设备）
    待领用 --> 已取消: 取消（释放设备）
    待领用 --> 借出中: 领用确认
    借出中 --> 续借待审批: 申请续借
    续借待审批 --> 借出中: 续借通过/驳回
    借出中 --> 归还待验收: 归还登记
    归还待验收 --> 已归还: 验收完好（设备恢复可借）
    归还待验收 --> 已归还_损坏: 验收损坏（设备转维修中）
    已归还 --> [*]
    已驳回 --> [*]
    已取消 --> [*]
```

设备状态同步流转：`可借 → 待领用 → 借出 →（归还验收）→ 可借`，异常分支为 `维修中 / 停用 / 报废`，维修、停用、报废设备不可借。

## 技术选型

| 层 | 技术 | 说明 |
| --- | --- | --- |
| 后端框架 | Spring Boot 3.3.5 + Java 17 | RESTful 接口、参数校验、全局异常 |
| 持久层 | MyBatis-Plus 3.5.7 | CRUD、分页、乐观锁、逻辑删除 |
| 数据库 | MySQL 8.0（utf8mb4 / InnoDB） | 10 表、中文注释、索引约束 |
| 前端框架 | Vue 3.5 + Vite 6 | 组合式 API、快速构建 |
| UI / 状态 | Element Plus 2.9 + Pinia + Vue Router 4 | 角色动态菜单、路由守卫 |
| 可视化 / 请求 | ECharts 6 + Axios | 仪表盘图表、统一请求拦截 |
| 安全 | BCrypt + UUID Token + 拦截器 RBAC | 密码不明文、禁用账号拒绝登录 |
| 部署 | Docker Compose + 环境变量 | MySQL 一键启动并自动导入脚本 |

## 快速开始

### 环境要求

JDK 17、Maven 3.8+、Node.js 20+、MySQL 8.0（或 Docker）。

### 方式一：前端演示模式（零后端，1 分钟看全流程）

```bash
cd frontend
npm install
npm run dev        # http://localhost:5173
```

后端未启动时自动进入演示模式，内置演示数据模拟完整接口契约，适合快速预演。

### 方式二：真实后端 + MySQL

```bash
# 1. 配置环境变量（切勿提交 .env）
cp .env.example .env        # 填写数据库密码等

# 2. 启动 MySQL（首次自动执行 database/schema.sql + seed.sql）
docker compose up -d
# 无 Docker 时手动依次执行 database/schema.sql、database/seed.sql

# 3. 启动后端（8080）
cd backend && mvn spring-boot:run

# 4. 启动前端（5173，/api 代理到 8080）
cd frontend && npm install && npm run dev
```

完整步骤、环境变量表与常见问题见 [docs/部署说明.md](docs/部署说明.md)。

### 演示账号（仅演示，正式部署必须修改）

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| `admin` | `123456` | 系统管理员 |
| `labadmin` | `123456` | 实验室管理员 |
| `student` | `123456` | 学生借用者 |

演示数据含 4 个实验室、18 台设备（覆盖全部状态）、15 条借用记录（含逾期与续借）、6 条维修记录、10 种耗材、5 条公告。

## 项目结构

```text
.
├── backend/                 # Spring Boot 后端
│   └── src/main/java/com/yngs/lab/
│       ├── controller/      # 13 个 REST Controller
│       ├── service/         # 业务层（状态机、事务、权限校验）
│       ├── entity/ mapper/  # 实体与 MyBatis-Plus Mapper
│       ├── dto/ vo/         # 请求/响应对象（VO 不泄露密码散列）
│       ├── security/        # Token 鉴权拦截器
│       └── task/            # 逾期定时扫描
├── frontend/                # Vue 3 前端
│   └── src/
│       ├── views/           # 14 个页面
│       ├── api/ stores/ router/
│       └── demo/            # 演示数据层（与真实接口同契约）
├── database/
│   ├── schema.sql           # 建表脚本（10 表，可重复执行）
│   └── seed.sql             # 演示数据（可重复执行重置）
├── docs/                    # 需求、数据库、接口、部署、测试、架构文档
├── docker-compose.yml       # MySQL 8 一键启动
└── .env.example             # 环境变量模板
```

## 接口概览

统一契约：响应 `{code, message, data}`，分页 `{records, total, current, size}`，登录后请求头携带 `Authorization: Bearer <token>`；未登录 `401`、无权限 `403`、状态冲突 `409`。

| 资源 | 代表接口 |
| --- | --- |
| 认证 | `POST /api/auth/login`、`GET /api/auth/me`、`PUT /api/auth/password` |
| 设备 / 实验室 | `GET /api/equipment/page`、`POST /api/equipment`、`GET /api/laboratories` |
| 借用 | `POST /api/borrow/apply`、`PUT /api/borrow/{id}/approve`、`.../pickup`、`.../renew`、`.../return-accept` |
| 维修 / 耗材 | `POST /api/repair`、`POST /api/consumables/{id}/in`、`.../out` |
| 统计 / 系统 | `GET /api/dashboard/stats`、`GET /api/stats/export/equipment`、`GET /api/logs/page` |

全部 60 个接口的方法、路径、权限与请求/响应见 [docs/接口清单.md](docs/接口清单.md)。

## 测试与验证

| 项 | 结果 |
| --- | --- |
| 后端编译打包 | `mvn clean package` 成功，107 个主源码文件编译通过，生成可执行 jar |
| 单元测试 | 17 / 17 通过（借用规则、CSV 工具、统一响应、Token、系统设置） |
| 前端构建 | `npm run build` 成功 |
| 数据库脚本 | schema + seed 各重复执行两次无报错，计数不变 |
| 后端启动 | Spring Boot 正常启动，`GET /api/health` 返回 200，未登录访问返回 401 |
| 边界用例 | 18 条用例覆盖并发审批、重复点击、越权、逾期、损坏转维修、库存不足等 |

实跑中发现并修复一处登录缺陷：JDBC URL 的 `characterEncoding=utf8mb4` 不被 MySQL 驱动识别，已改为 `characterEncoding=UTF-8&connectionCollation=utf8mb4_unicode_ci`。登录后查库接口的端到端复测在部署环境（JDK 17 + MySQL 8）完成，详见 [docs/测试记录.md](docs/测试记录.md)。

## 文档索引

| 文档 | 内容 |
| --- | --- |
| [docs/需求与业务规则.md](docs/需求与业务规则.md) | 功能结构、权限矩阵、状态转换、并发一致性设计 |
| [docs/数据库设计.md](docs/数据库设计.md) | ER 图、表字段、状态枚举、索引与约束 |
| [docs/接口清单.md](docs/接口清单.md) | 全部接口契约 |
| [docs/架构与数据模型.md](docs/架构与数据模型.md) | 系统架构图、借还状态机、ER 图（Mermaid） |
| [docs/部署说明.md](docs/部署说明.md) | 环境、建库、两种部署方式、常见问题 |
| [docs/测试记录.md](docs/测试记录.md) | 18 条边界用例与实跑验证记录 |

## 同仓库 Python 项目

| 项目 | 说明 |
| --- | --- |
| [NetOps Insight — 智能运维日志分析与巡检平台](python-ops-platform/README.md) | 零依赖 Python：双格式日志流式解析、滑动窗口/Z-score 异常检测、asyncio 并发巡检（HTTP/TCP/DNS）、Markdown/HTML 报告，22 个单元测试全过，`python -m netops demo` 一键演示 |

## 作者

**农林** · 2027 届应届本科 · 云南工商学院 计算机科学与技术

技能方向：Java / Spring Boot / Vue、Python、Linux 运维与部署、路由交换与计算机网络、数据库。
求职方向：软件实施 / 运维 / 网络工程师 / Java 开发（实习）。

GitHub：[@Linic1](https://github.com/Linic1)

---

<div align="center">
<sub>毕业设计项目 · 演示账号与数据仅供演示，正式部署请修改密码并删除演示数据</sub>
</div>
