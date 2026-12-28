# 部署说明

## 1. 本地 Docker Compose

1. 复制环境变量模板：

```bash
cp .env.example .env
```

2. 至少修改：

```text
MYSQL_PASSWORD
MYSQL_ROOT_PASSWORD
REDIS_PASSWORD
JWT_SECRET
```

3. 启动：

```bash
docker compose up -d --build
```

4. 查看状态：

```bash
docker compose ps
docker compose logs -f backend
curl http://localhost/actuator/health
```

默认 `WEB_PORT=80`。Compose 启动顺序由健康检查保证：MySQL/Redis 健康后启动后端，后端端口监听后再启动 Web。

## 2. 容器职责

### backend

- 多阶段构建：Maven 编译，JRE 17 运行。
- 非 root 用户运行。
- Flyway 启动时执行 `db/migration`。
- 只通过内部 Docker 网络暴露 8081。

### web

- Node 22 构建 Vue 3 静态资源。
- Nginx 提供静态文件、SPA history fallback 和 `/api` 反向代理。
- 安全响应头；静态 assets 长期缓存，`index.html` 不缓存。

### mysql

- MySQL 8.4，持久化 volume，字符集 utf8mb4。
- 健康检查使用 `mysqladmin ping`。

### redis

- Redis 7.4，AOF 持久化，需要密码。
- 保存 Refresh Token 摘要，不保存明文令牌。

## 3. 生产环境必改项

- `DEMO_DATA_ENABLED=false`。
- 所有默认密码和 `JWT_SECRET` 全部替换，`JWT_SECRET` 至少 32 字节且随机。
- HTTPS 域名下设置 `COOKIE_SECURE=true`、`PUBLIC_ORIGIN=https://your-domain`。
- 不要对公网暴露 MySQL、Redis、后端 8081 端口。
- 在云服务器前增加 TLS 终止或证书，Nginx/Caddy 负责 HTTPS。
- 定期备份 `mysql_data`，确认 Redis volume 持久化。
- 将 `docker-compose.yml` 与环境变量放在服务器，CI 构建镜像后部署。

## 4. 云服务器部署参考步骤

1. 准备一台 Linux 云服务器，安装 Docker Engine 和 Compose 插件。
2. 放行 80/443，限制 SSH 来源。
3. 将仓库或镜像部署到服务器，准备 `.env`。
4. 执行 `docker compose up -d --build`。
5. 配置域名 A 记录与 HTTPS 证书。
6. 访问 `/actuator/health` 检查后端状态。
7. 用管理员登录后台，修改演示密码，关闭 demo 初始化。

## 5. 健康检查与日志

- Actuator：`GET /actuator/health`。
- 后端容器健康检查：TCP 8081 监听。
- 每个响应带 `X-Trace-Id`；业务响应 JSON 也带 `traceId`。
- 审计日志可在管理员后台 `/admin/audit` 查看。

## 6. 回滚

- 应用回滚：切回上一版本镜像重新 `docker compose up -d`。
- 数据库迁移默认只前向执行，生产变更前先备份 MySQL 并检查 Flyway SQL。
