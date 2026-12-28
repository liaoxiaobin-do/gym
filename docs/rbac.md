# RBAC 前后端权限闭环

## 1. 权限矩阵

| 权限码 | 说明 | ADMIN | COACH | MEMBER |
|---|---|---:|:---:|:---:|
| `dashboard:view` | 查看工作台 | ✓ | ✓ | ✓ |
| `rbac:view` | 查看用户/角色/权限 | ✓ |  |  |
| `rbac:manage` | 管理用户角色与角色权限 | ✓ |  |  |
| `course:view` | 查看课程模板 | ✓ | ✓ | ✓ |
| `course:manage` | 管理课程模板 | ✓ |  |  |
| `schedule:view` | 查看排期 | ✓ | ✓ | ✓ |
| `schedule:manage` | 管理排期与全部名单 | ✓ |  |  |
| `booking:read:self` | 查看自己的预约 | ✓ |  | ✓ |
| `booking:create:self` | 预约课程/进入候补 | ✓ |  | ✓ |
| `booking:cancel:self` | 取消自己的预约/候补 | ✓ |  | ✓ |
| `booking:manage` | 查看全局预约指标 | ✓ |  |  |
| `profile:view` | 查看个人资料 | ✓ | ✓ | ✓ |
| `profile:update` | 修改个人资料 | ✓ |  | ✓ |
| `audit:view` | 查看审计日志 | ✓ |  |  |

管理员虽拥有 `booking:create:self`，但 Service 会检查 `member_profile`，非会员账号仍不能占用课程名额。

## 2. 认证流程

### 登录

1. 用户名、密码提交到 `POST /api/auth/login`。
2. 服务端使用 BCrypt 校验密码。
3. 查询角色和权限码，签发 15 分钟 Access JWT。
4. 生成 48 字节随机 Refresh Token，只在 Redis 保存 SHA-256 摘要。
5. Refresh Token 通过 `HttpOnly + SameSite=Strict` Cookie 返回；Access Token 在 JSON 响应中返回。

### 刷新

1. 前端 Axios 收到 401 时只发起一个 `/api/auth/refresh`。
2. Redis `GETDEL` 原子消费旧 Refresh Token，写入新令牌摘要，完成一次性轮换。
3. 重放旧 Refresh Token 会失败。
4. 新 Access JWT 使用数据库中最新的角色和权限签发。

### 退出与撤销

- 退出登录删除 Redis 中对应 Refresh Token 并清除 Cookie。
- `sys_user.token_version` 写入 JWT `ver` claim；停用账号、变更角色或变更角色权限时递增版本。
- `JwtUserStateValidator` 在每次资源请求校验账号状态与版本，旧 Access Token 立即失效。

## 3. 后端授权

每个 Service 方法直接用权限码声明授权：

```java
@PreAuthorize("hasAuthority('booking:create:self')")
@Transactional(...)
public BookingResult book(Long memberId, Long scheduleId) { ... }
```

控制器从 JWT subject 获取当前用户 ID，不接收前端传入的 `memberId`：

```java
bookingService.book(SecurityUtils.currentUserId(), scheduleId);
```

因此会员无法通过修改请求参数操作他人的预约。教练查看名单时，Service 会校验排期的 `coach_id` 是否属于当前教练账号。

## 4. 前端权限闭环

- Router `meta.roles` 与 `meta.permission` 控制页面访问。
- AppLayout 根据权限和角色过滤菜单。
- `v-permission="'rbac:manage'"` 控制操作按钮。
- Pinia 只把 Access Token 放在内存，页面刷新自动刷新会话。
- Axios 请求自动携带 Bearer Token，401 自动刷新并重试一次。
- 403 页面提示无权限，不退出登录。
- 权限变化导致旧令牌失效后，下一次请求刷新会拿到新权限并更新 Pinia。

## 5. 安全测试

`RbacAndAuthTest` 验证：

- 未认证调用受保护 Service 被拒绝。
- 只有 `rbac:view` 才允许查询用户。
- 缺少对应权限时抛出 AccessDenied。
- `token_version` 改变后旧 JWT 无法通过解码校验。
- Refresh Token 可轮换、旧令牌不可复用、退出后失效。
