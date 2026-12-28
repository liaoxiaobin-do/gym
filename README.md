# 悦动健身 · 排期预约与 RBAC 权限平台

面向 Java 全栈求职的深度项目。项目不追求堆功能，而是围绕两个核心问题展开：

1. **高并发预约与候补一致性**：名额不超卖、不重复预约、取消后按候补号自动递补。
2. **RBAC 前后端权限闭环**：Spring Security 方法级授权 + JWT + Redis 会话轮换 + Vue 3 动态路由/按钮权限 + 数据归属校验。

项目采用模块化单体架构，支持 Docker Compose 一键部署。当前仓库已经包含完整源码、Flyway 数据库迁移、并发/权限自动化测试、Nginx 反向代理和 GitHub Actions CI。

## 核心亮点

### 预约与候补一致性

- 同一排期的报名、取消、候补递补全部先锁 `course_schedule` 行，所有实例共享同一把数据库行锁，不依赖 JVM 锁或 Redis 锁。
- 报名在 `READ_COMMITTED` 事务中执行：检查重复预约 → 条件占用名额 → 写预约记录；满员时在同一行锁内分配递增候补号。
- 取消已确认预约时，在同一事务内完成取消、查找队首候补、递补确认；无人候补时才释放名额。
- 数据库层还有 `(schedule_id, member_id)` 唯一索引、`booked_count <= capacity` 约束和状态约束作为最后防线。
- 管理员可调用一致性检查接口，核对 `booked_count` 与有效 `CONFIRMED` 记录数。

### RBAC 权限闭环

- 标准 RBAC 五表：`sys_user`、`sys_role`、`sys_permission`、`sys_user_role`、`sys_role_permission`。
- 三种角色：`ADMIN`、`COACH`、`MEMBER`，共 14 个权限码。
- Access Token 为短效 JWT，仅保存在前端 Pinia 内存；Refresh Token 为不透明随机串，放在 `HttpOnly` Cookie 中，Redis 只保存 SHA-256 摘要并支持一次性轮换。
- 角色、权限或账号状态变化时递增 `token_version`，旧 Access Token 在 JWT 校验阶段立即失效。
- 后端通过 `@PreAuthorize` 和 Service 层数据归属检查阻止越权；前端通过动态菜单、路由守卫和 `v-permission` 指令实现体验闭环。
- 登录、预约、候补递补、RBAC 变更等关键操作写入 `audit_log`，响应头携带 `X-Trace-Id`。

## 技术栈

| 层次 | 技术 |
|---|---|
| 后端 | Java 17、Spring Boot 4.0.0 GA、Spring Security 7、OAuth2 Resource Server、MyBatis 4、Flyway、MySQL 8.4、Redis 7 |
| 前端 | Vue 3、TypeScript、Vite、Pinia、Vue Router、Axios、Element Plus |
| 测试 | JUnit 5、Spring Boot Test、H2 MySQL 模式、120 并发线程测试 |
| 部署 | Docker、Docker Compose、Nginx、GitHub Actions |

## 目录结构

```text
.
├── backend/                     Spring Boot 后端
│   ├── src/main/java/com/gym
│   │   ├── common/             统一响应、异常、TraceId
│   │   ├── config/             Security、配置属性、demo 初始化
│   │   ├── controller/         REST API
│   │   ├── domain/             领域实体
│   │   ├── dto/                请求/响应模型
│   │   ├── mapper/             MyBatis Mapper
│   │   ├── security/           JWT、Refresh Token Store、鉴权
│   │   └── service/            业务与事务边界
│   ├── src/main/resources
│   │   ├── db/migration/       Flyway 建表与 RBAC 字典
│   │   └── mapper/             MyBatis XML
│   └── src/test/               并发测试与 RBAC/认证测试
├── frontend/                    Vue 3 + TypeScript 前端
├── docs/                        架构、并发、RBAC、部署说明
├── .github/workflows/ci.yml    CI
├── docker-compose.yml          一键部署
└── .env.example                环境变量模板
```

> 如果本机仍保留旧的 `gym_management_system/` 目录，它只是此前会话锁目录产生的历史备份，已在 `.gitignore` 中忽略；当前唯一构建入口是 `backend/`。

## Docker 一键启动

要求：Docker Engine / Docker Desktop，支持 `docker compose`。

```bash
cp .env.example .env
# 修改 .env 中的密码和 JWT_SECRET
docker compose up -d --build
```

访问：`http://localhost`。前端 Nginx 将 `/api` 反向代理到后端容器，MySQL、Redis、后端均不直接暴露到公网。

启用 `DEMO_DATA_ENABLED=true` 时，首次启动会创建演示课程、排期和三个账号：

| 账号 | 密码 | 角色 |
|---|---|---|
| `admin` | `Gym@123456` | 管理员 |
| `coach01` | `Gym@123456` | 教练 |
| `member01` | `Gym@123456` | 会员 |

生产环境请设置 `DEMO_DATA_ENABLED=false`，并替换所有默认密码和 `JWT_SECRET`。

## 本地开发

### 后端

需要本机 MySQL 8 和 Redis 7。先创建数据库 `gym_management_system`，然后：

```bash
cd backend
mvn spring-boot:run
```

常用环境变量：

```text
DB_URL / DB_USERNAME / DB_PASSWORD
REDIS_HOST / REDIS_PORT / REDIS_PASSWORD
JWT_SECRET / ACCESS_TOKEN_TTL / REFRESH_TOKEN_TTL
DEMO_DATA_ENABLED / DEMO_PASSWORD
```

Flyway 会在启动时自动创建全部表、索引、约束和角色权限字典。

### 前端

```bash
cd frontend
npm install
npm run dev
```

开发服务器运行在 `http://localhost:5173`，并将 `/api` 代理到 `http://localhost:8081`。

## 验证命令

```bash
cd backend
mvn test

cd ../frontend
npm run build
```

后端测试覆盖：

- 120 个不同会员并发抢 5 个名额：仅 5 个 `CONFIRMED`，其余 115 个进入候补，候补号唯一且连续。
- 取消已确认预约后最早候补自动递补，`booked_count` 不变。
- 同一会员 20 次并发重复请求只产生一条预约记录。
- 缺少权限时方法级鉴权拒绝访问；拥有权限时允许访问。
- 权限版本变化后旧 JWT 立即失效。
- Refresh Token 轮换、旧令牌不可重放、退出登录后失效。
- 随机端口启动完整 HTTP 链路：Cookie 登录、管理员/会员鉴权、越权 403、预约幂等、刷新轮换和退出后 401。

共 7 个自动化测试。真实 MySQL 环境还可以安装 [k6](https://k6.io/) 后运行外部压测脚本：

```bash
k6 run -e BASE_URL=http://localhost:8081 -e MEMBERS=100 -e CAPACITY=5 scripts/booking-load-test.js
```

脚本会通过管理员 API 创建压测会员、课程和排期，并发预约后在 teardown 中核对确认数与候补数。

## API 概览

| 模块 | 主要接口 |
|---|---|
| 认证 | `POST /api/auth/login`、`POST /api/auth/refresh`、`POST /api/auth/logout`、`GET /api/auth/me` |
| RBAC | `GET/POST /api/admin/users`、`PUT /api/admin/users/{id}/roles`、`PUT /api/admin/users/{id}/status`、`GET /api/admin/roles`、`PUT /api/admin/roles/{id}/permissions` |
| 课程 | `GET /api/courses`、`POST/PUT/DELETE /api/admin/courses` |
| 排期 | `GET /api/schedules`、`GET /api/admin/schedules`、`POST/PUT /api/admin/schedules`、`GET /api/admin/schedules/{id}/bookings` |
| 预约 | `POST /api/schedules/{id}/book`、`POST /api/schedules/{id}/cancel`、`GET /api/my/bookings` |
| 教练 | `GET /api/coach/schedules`、`GET /api/coach/schedules/{id}/bookings` |
| 运维 | `GET /actuator/health`、`GET /api/admin/booking-consistency`、`GET /api/admin/audit-logs` |

统一响应格式：

```json
{
  "code": 0,
  "message": "success",
  "data": {},
  "traceId": "..."
}
```

## 设计文档

- [架构设计](docs/architecture.md)
- [预约与候补一致性](docs/booking-consistency.md)
- [RBAC 权限闭环](docs/rbac.md)
- [部署说明](docs/deployment.md)
- [操作手册](docs/操作手册.md)

## 已知边界与后续演进

- 当前递补策略是“取消后立即自动递补”；下一阶段可扩展为“递补资格保留 15 分钟，超时释放”。
- 席位正确性由 MySQL 保证。若真实业务出现单场次极高热点，可在压测数据证明数据库成为瓶颈后，再引入 Redis Lua 预扣减 + 幂等落库 + 对账补偿。
- 在线演示部署前，应准备一个真实可访问的 HTTPS 域名并替换 `.env` 中全部默认密钥。
