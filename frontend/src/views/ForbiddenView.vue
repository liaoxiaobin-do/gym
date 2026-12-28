<script setup lang="ts">
import { useAuthStore } from '@/stores/auth'
import { useRouter } from 'vue-router'

const auth = useAuthStore()
const router = useRouter()
</script>

<template>
  <div class="forbidden-page">
    <div>
      <div style="font-size: 72px; font-weight: 900; color: #16a34a">403</div>
      <h2 style="color: var(--gym-ink); margin-bottom: 8px">没有访问该页面的权限</h2>
      <p style="color: var(--gym-muted); margin-bottom: 22px">前端路由已拦截越权访问，后端接口也会独立校验权限。</p>
      <el-button type="primary" @click="router.replace(auth.homePath())">返回工作台</el-button>
    </div>
  </div>
</template>
