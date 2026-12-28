<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const loading = ref(false)
const form = reactive({
  username: '',
  password: '',
})

async function submit() {
  if (!form.username.trim() || !form.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    await auth.login({ username: form.username.trim(), password: form.password })
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    await router.replace(redirect && redirect.startsWith('/') && !redirect.startsWith('/login') ? redirect : auth.homePath())
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '登录失败')
  } finally {
    loading.value = false
  }
}

function fillDemo(username: string) {
  form.username = username
  form.password = 'Gym@123456'
}
</script>

<template>
  <div class="login-page">
    <section class="login-visual">
      <div class="brand">
        <span class="brand-mark">动</span>
        <span>
          悦动健身排期预约平台
          <small>GYM BOOKING PLATFORM</small>
        </span>
      </div>
      <div>
        <div class="eyebrow">CONSISTENCY · SECURITY · FULL STACK</div>
        <h1>让每一个名额<br />都有确定的结果。</h1>
        <p>面向健身房真实预约场景设计：数据库事务保障名额不超卖、取消自动递补候补，并以 RBAC 权限闭环连接后端鉴权与 Vue 3 动态权限。</p>
      </div>
      <div class="login-points">
        <span class="login-point">并发预约与候补一致性</span>
        <span class="login-point">JWT + Redis 会话轮换</span>
        <span class="login-point">前后端 RBAC 权限闭环</span>
      </div>
    </section>

    <section class="login-form-wrap">
      <div class="login-card">
        <h2>欢迎回来</h2>
        <p class="sub">使用你的平台账号登录</p>
        <el-form label-position="top" @submit.prevent="submit">
          <el-form-item label="用户名">
            <el-input v-model="form.username" size="large" placeholder="请输入用户名" autocomplete="username" />
          </el-form-item>
          <el-form-item label="密码">
            <el-input
              v-model="form.password"
              size="large"
              type="password"
              show-password
              placeholder="请输入密码"
              autocomplete="current-password"
              @keyup.enter="submit"
            />
          </el-form-item>
          <el-button type="primary" size="large" style="width: 100%; margin-top: 6px" :loading="loading" @click="submit">
            登录系统
          </el-button>
        </el-form>

        <div class="demo-box">
          演示账号（默认密码 <span class="mono">Gym@123456</span>）<br />
          <el-button link type="primary" @click="fillDemo('admin')">管理员 admin</el-button>
          <el-button link type="primary" @click="fillDemo('member01')">会员 member01</el-button>
          <el-button link type="primary" @click="fillDemo('coach01')">教练 coach01</el-button>
          <div>以上账号仅在启用 demo 数据初始化时创建。</div>
        </div>
      </div>
    </section>
  </div>
</template>
