# 基于 SpringBoot+Vue 的实验室设备管理系统

云南工商学院毕业设计项目：面向高校实验室的设备全生命周期管理系统，覆盖设备建档、借用申请与审批、领用、续借、归还验收、维修报废、耗材出入库与库存预警、公告通知、统计导出与操作日志。

## 技术栈

| 层 | 技术 |
| --- | --- |
| 后端 | Spring Boot 3.3.5、Java 17、MyBatis-Plus 3.5.7 |
| 前端 | Vue 3.5、Vite 6、Element Plus 2.9、Vue Router 4、Axios |
| 数据库 | MySQL 8.0 |

## 角色

- **学生借用者**：浏览可借设备、提交/撤销借用申请、续借、归还登记、接收通知。
- **实验室管理员**：仅管理授权实验室的设备，负责审批、验收、盘点、维修派单、耗材出入库。
- **系统管理员**：账号与角色权限、分类字典、公告、统计看板、操作/登录日志、数据备份。

## 设备状态

`可借 → 待领用 → 借出 →（归还验收）→ 可借`；异常分支：`维修中`、`停用`、`报废`。申请状态与设备状态分开维护，通过事务与状态条件更新保证并发一致性。

## 目录结构

```text
.
├── backend/          # Spring Boot 后端
├── frontend/         # Vue3 前端
├── database/         # schema.sql 建表脚本、seed.sql 示例数据
├── docs/             # 需求、数据库设计、接口清单、部署说明
└── docker-compose.yml
```

## 快速开始

详见 [docs/部署说明.md](docs/部署说明.md)。简要步骤：

1. 复制 `.env.example` 为 `.env` 并填写数据库密码等环境变量。
2. `docker compose up -d` 启动 MySQL，执行 `database/schema.sql` 与 `database/seed.sql`。
3. 后端：`cd backend && mvn spring-boot:run`（默认端口 8080，健康检查 `GET /api/health`）。
4. 前端：`cd frontend && npm install && npm run dev`（默认端口 5173，`/api` 代理到后端 8080）。

## 当前进度

项目骨架阶段：工程结构、核心实体/枚举、统一响应、健康检查接口、前端登录与仪表盘占位页、数据库表结构与示例数据已就绪；借还审批等业务逻辑按任务书逐步实现，接口草案见 [docs/接口清单.md](docs/接口清单.md)。
