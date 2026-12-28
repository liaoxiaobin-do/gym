<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const sidebarOpen = ref(false)

const allNav = [
  { to: '/admin/dashboard', label: '运营工作台', icon: '⌂', permission: 'booking:manage', roles: ['ADMIN'] },
  { to: '/admin/schedules', label: '排期与名单', icon: '◷', permission: 'schedule:manage', roles: ['ADMIN'] },
  { to: '/admin/courses', label: '课程模板', icon: '◈', permission: 'course:view', roles: ['ADMIN'] },
  { to: '/admin/users', label: '用户管理', icon: '♙', permission: 'rbac:view', roles: ['ADMIN'] },
  { to: '/admin/roles', label: '角色权限', icon: '◆', permission: 'rbac:view', roles: ['ADMIN'] },
  { to: '/admin/audit', label: '审计日志', icon: '≡', permission: 'audit:view', roles: ['ADMIN'] },
  { to: '/coach/schedules', label: '我的授课', icon: '◷', permission: 'schedule:view', roles: ['COACH'] },
  { to: '/member/home', label: '会员首页', icon: '⌂', permission: 'booking:read:self', roles: ['MEMBER'] },
  { to: '/member/schedules', label: '课程排期', icon: '◈', permission: 'schedule:view', roles: ['MEMBER'] },
  { to: '/member/bookings', label: '我的预约', icon: '✓', permission: 'booking:read:self', roles: ['MEMBER'] },
  { to: '/member/profile', label: '个人资料', icon: '♙', permission: 'profile:view', roles: ['MEMBER'] },
]

const navItems = computed(() =>
  allNav.filter(
    (item) =>
      auth.hasPermission(item.permission) &&
      (!item.roles || item.roles.some((role) => auth.hasRole(role))),
  ),
)

const roleLabel = computed(() => {
  if (auth.hasRole('ADMIN')) return '系统管理员'
  if (auth.hasRole('COACH')) return '健身教练'
  if (auth.hasRole('MEMBER')) return '健身会员'
  return '用户'
})

const initial = computed(() => auth.user?.displayName?.charAt(0) || '用')

async function logout() {
  try {
    await auth.logout()
  } catch {
    auth.reset()
  }
  ElMessage.success('已退出登录')
  router.replace('/login')
}
</script>

<template>
  <div class="app-shell">
    <aside class="sidebar" :class="{ open: sidebarOpen }">
      <div class="brand">
        <span class="brand-mark">动</span>
        <span>
          悦动健身
          <small>BOOKING & RBAC</small>
        </span>
      </div>
      <div class="nav-caption">功能导航</div>
      <nav class="nav-menu">
        <router-link
          v-for="item in navItems"
          :key="item.to"
          :to="item.to"
          class="nav-item"
          @click="sidebarOpen = false"
        >
          <span class="nav-dot">{{ item.icon }}</span>
          {{ item.label }}
        </router-link>
      </nav>
      <div class="sidebar-footer">
        <button class="logout-btn" type="button" @click="logout">
          <span class="nav-dot">⇥</span>
          退出登录
        </button>
      </div>
    </aside>

    <div class="main-area">
      <header class="topbar">
        <div>
          <span class="topbar-title">{{ route.meta.title || '悦动健身' }}</span>
        </div>
        <div class="topbar-right">
          <el-tag effect="plain" round>{{ roleLabel }}</el-tag>
          <div class="user-chip">
            <span class="user-avatar">{{ initial }}</span>
            <span>
              <strong>{{ auth.user?.displayName }}</strong>
              <small>@{{ auth.user?.username }}</small>
            </span>
          </div>
        </div>
      </header>
      <main class="content">
        <router-view />
      </main>
    </div>
  </div>
</template>
