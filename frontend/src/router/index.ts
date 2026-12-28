import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

declare module 'vue-router' {
  interface RouteMeta {
    public?: boolean
    permission?: string | string[]
    roles?: string[]
    title?: string
  }
}

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
      meta: { public: true, title: '登录' },
    },
    {
      path: '/',
      component: () => import('@/layouts/AppLayout.vue'),
      children: [
        {
          path: '',
          redirect: '/login',
        },
        {
          path: 'forbidden',
          component: () => import('@/views/ForbiddenView.vue'),
          meta: { title: '无权限' },
        },
        {
          path: 'admin/dashboard',
          component: () => import('@/views/admin/AdminDashboard.vue'),
          meta: { permission: 'booking:manage', roles: ['ADMIN'], title: '运营工作台' },
        },
        {
          path: 'admin/users',
          component: () => import('@/views/admin/UserManage.vue'),
          meta: { permission: 'rbac:view', roles: ['ADMIN'], title: '用户管理' },
        },
        {
          path: 'admin/roles',
          component: () => import('@/views/admin/RoleManage.vue'),
          meta: { permission: 'rbac:view', roles: ['ADMIN'], title: '角色权限' },
        },
        {
          path: 'admin/courses',
          component: () => import('@/views/admin/CourseManage.vue'),
          meta: { permission: 'course:view', roles: ['ADMIN'], title: '课程模板' },
        },
        {
          path: 'admin/schedules',
          component: () => import('@/views/admin/ScheduleManage.vue'),
          meta: { permission: 'schedule:manage', roles: ['ADMIN'], title: '排期与名单' },
        },
        {
          path: 'admin/audit',
          component: () => import('@/views/admin/AuditLog.vue'),
          meta: { permission: 'audit:view', roles: ['ADMIN'], title: '审计日志' },
        },
        {
          path: 'coach/schedules',
          component: () => import('@/views/coach/CoachSchedules.vue'),
          meta: { permission: 'schedule:view', roles: ['COACH'], title: '我的授课' },
        },
        {
          path: 'member/home',
          component: () => import('@/views/member/MemberHome.vue'),
          meta: { permission: 'booking:read:self', roles: ['MEMBER'], title: '会员首页' },
        },
        {
          path: 'member/schedules',
          component: () => import('@/views/member/ScheduleList.vue'),
          meta: { permission: 'schedule:view', roles: ['MEMBER'], title: '课程排期' },
        },
        {
          path: 'member/bookings',
          component: () => import('@/views/member/MyBookings.vue'),
          meta: { permission: 'booking:read:self', roles: ['MEMBER'], title: '我的预约' },
        },
        {
          path: 'member/profile',
          component: () => import('@/views/member/ProfileView.vue'),
          meta: { permission: 'profile:view', roles: ['MEMBER'], title: '个人资料' },
        },
      ],
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/login',
    },
  ],
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (!auth.initialized) {
    await auth.bootstrap()
  }
  if (to.meta.public) {
    if (to.path === '/login' && auth.isAuthenticated) {
      return auth.homePath()
    }
    return true
  }
  if (!auth.isAuthenticated) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.roles && !to.meta.roles.some((role) => auth.hasRole(role))) {
    return '/forbidden'
  }
  if (to.meta.permission && !auth.hasPermission(to.meta.permission)) {
    return '/forbidden'
  }
  return true
})

router.afterEach((to) => {
  document.title = `${to.meta.title || '悦动健身'} · 排期预约平台`
})

export default router
