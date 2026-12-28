# 架构设计

## 1. 总体架构

项目采用模块化单体，不拆微服务。认证、RBAC、课程排期、预约候补、审计在同一个 Spring Boot 应用中保持清晰包边界，减少分布式事务与运维成本。

```text
Browser
  │  HTTPS / same-origin
  ▼
Nginx
  ├── /assets, /  ──► Vue 3 静态资源
  └── /api         ──► Spring Boot :8081
                           │
                ┌──────────┴──────────┐
                ▼                     ▼
              MySQL 8.4             Redis 7
         业务数据与最终事实       Refresh Token / 缓存
```

## 2. 后端分层

- `controller`：只做 HTTP 参数接收与统一响应包装。
- `service`：事务边界、业务状态机、权限与数据归属校验。
- `mapper` + XML：显式 SQL、行锁、唯一约束与条件更新。
- `security`：JWT 签发、用户状态校验、Refresh Token 轮换、统一 401/403。
- `common`：统一响应、业务异常、全局异常处理、TraceId。

## 3. 数据模型

### RBAC

- `sys_user`：统一管理员、教练、会员身份，保存 BCrypt 密码哈希、状态与 `token_version`。
- `sys_role`：`ADMIN`、`COACH`、`MEMBER`。
- `sys_permission`：14 个权限码。
- `sys_user_role` / `sys_role_permission`：多对多映射。

### 业务

- `member_profile`：与 `sys_user` 一对一。
- `coach_profile`：与 `sys_user` 一对一。
- `course`：课程模板。
- `course_schedule`：一次具体上课排期，保存容量、`booked_count`、`waitlist_seq`、截止时间和状态。
- `course_booking`：会员对一个排期的唯一预约记录，状态为 `CONFIRMED / WAITLISTED / CANCELLED / ATTENDED`。
- `audit_log`：关键操作审计。

## 4. 数据库约束

- `course_schedule.capacity > 0`。
- `0 <= booked_count <= capacity`。
- `course_booking(schedule_id, member_id)` 唯一。
- 外键阻止删除仍有排期的课程、仍在上课名单中的排期或用户。
- 预约状态限定为四种合法状态。

## 5. 请求链路

一次受保护请求：

1. `TraceIdFilter` 生成或透传 `X-Trace-Id`。
2. Spring Security 校验 Bearer JWT 签名、issuer、过期时间。
3. `JwtUserStateValidator` 查询用户状态与 `token_version`，账号停用或权限变化时拒绝旧令牌。
4. JWT `authorities` 转换为 Spring Security 权限。
5. `@PreAuthorize` 在 Service 方法执行前校验权限码。
6. Service 在需要时再次校验数据归属，例如教练只能查看自己的上课名单。
7. 返回统一 `ApiResponse`，异常由 `GlobalExceptionHandler` 转换。

## 6. 前端路由与权限

- Access Token 仅保存在 Pinia 内存，不写入 localStorage。
- 页面刷新调用 `/api/auth/refresh`，通过 HttpOnly Cookie 轮换 Refresh Token 并恢复登录态。
- 路由 `meta.permission` / `meta.roles` 决定页面访问，Axios 401 采用单飞刷新并重试原请求一次。
- 自定义 `v-permission` 指令控制按钮显示。
- 前端隐藏不是安全边界，后端始终独立鉴权。
