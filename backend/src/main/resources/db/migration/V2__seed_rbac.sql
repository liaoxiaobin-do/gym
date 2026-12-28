INSERT INTO sys_role (id, code, name, description)
VALUES (1, 'ADMIN', '管理员', '拥有系统管理、RBAC、课程排期和预约管理权限'),
       (2, 'COACH', '教练', '查看自己的授课排期与学员名单'),
       (3, 'MEMBER', '会员', '浏览排期、预约课程、候补与取消自己的预约');

INSERT INTO sys_permission (id, code, name, type, description)
VALUES (1, 'dashboard:view', '查看工作台', 'MENU', '查看角色对应的工作台数据'),
       (2, 'rbac:view', '查看用户与角色', 'MENU', '查看用户、角色、权限列表'),
       (3, 'rbac:manage', '管理用户与角色', 'BUTTON', '创建用户、分配角色、调整角色权限'),
       (4, 'course:view', '查看课程', 'MENU', '查看课程模板'),
       (5, 'course:manage', '管理课程', 'BUTTON', '创建、修改、停用课程模板'),
       (6, 'schedule:view', '查看排期', 'MENU', '查看课程排期'),
       (7, 'schedule:manage', '管理排期', 'BUTTON', '创建、修改排期并查看所有学员名单'),
       (8, 'booking:read:self', '查看自己的预约', 'API', '查看当前会员自己的预约与候补'),
       (9, 'booking:create:self', '预约课程', 'BUTTON', '预约课程或在满员时进入候补'),
       (10, 'booking:cancel:self', '取消自己的预约', 'BUTTON', '取消当前会员自己的预约或候补'),
       (11, 'booking:manage', '管理全部预约', 'MENU', '查看全部预约、名单和一致性检查'),
       (12, 'profile:view', '查看个人资料', 'MENU', '查看当前用户的会员资料'),
       (13, 'profile:update', '编辑个人资料', 'BUTTON', '修改当前会员的个人资料'),
       (14, 'audit:view', '查看审计日志', 'MENU', '查看关键操作审计日志');

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT 1, id FROM sys_permission;

INSERT INTO sys_role_permission (role_id, permission_id)
VALUES (2, 1), (2, 4), (2, 6), (2, 12),
       (3, 1), (3, 4), (3, 6), (3, 8), (3, 9), (3, 10), (3, 12), (3, 13);
