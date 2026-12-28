<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { bookingApi, dashboardApi } from '@/api/gym'
import { useAuthStore } from '@/stores/auth'
import type { BookingView, MemberDashboard } from '@/types'
import { bookingStatusMap, formatDateTime } from '@/utils/format'

const auth = useAuthStore()
const loading = ref(true)
const dashboard = ref<MemberDashboard>({
  confirmedCount: 0,
  waitlistCount: 0,
  availableScheduleCount: 0,
  totalScheduleCount: 0,
})
const bookings = ref<BookingView[]>([])

async function load() {
  loading.value = true
  try {
    ;[dashboard.value, bookings.value] = await Promise.all([dashboardApi.member(), bookingApi.myBookings()])
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div v-loading="loading">
    <section class="hero-banner">
      <div>
        <h1>你好，{{ auth.user?.displayName }}</h1>
        <p>选择适合你的课程场次，名额已满时可以进入候补队列。有人取消时，系统会按候补号自动递补。</p>
      </div>
      <div class="hero-chip">会员账号 @{{ auth.user?.username }}</div>
    </section>

    <div class="stat-grid">
      <article class="stat-card">
        <div class="stat-label">已确认课程</div>
        <div class="stat-value">{{ dashboard.confirmedCount }}</div>
        <div class="stat-foot">已成功占用名额</div>
      </article>
      <article class="stat-card">
        <div class="stat-label">候补中</div>
        <div class="stat-value">{{ dashboard.waitlistCount }}</div>
        <div class="stat-foot">等待自动递补</div>
      </article>
      <article class="stat-card">
        <div class="stat-label">当前可报名排期</div>
        <div class="stat-value">{{ dashboard.availableScheduleCount }}</div>
        <div class="stat-foot">开放报名且未开始</div>
      </article>
      <article class="stat-card">
        <div class="stat-label">全部排期</div>
        <div class="stat-value">{{ dashboard.totalScheduleCount }}</div>
        <div class="stat-foot">场馆累计排期数量</div>
      </article>
    </div>

    <section class="surface surface-pad">
      <div class="page-head" style="margin-bottom: 14px">
        <div>
          <h3 style="margin: 0 0 4px; color: var(--gym-ink)">我的近期课程</h3>
          <p style="margin: 0; color: var(--gym-muted); font-size: 13px">只展示已确认和候补中的有效记录</p>
        </div>
        <el-button type="primary" @click="$router.push('/member/schedules')">浏览排期</el-button>
      </div>

      <div v-if="bookings.filter((item) => item.status === 'CONFIRMED' || item.status === 'WAITLISTED').length === 0" class="empty-box">
        还没有预约记录，去课程排期页选择一门课程吧。
      </div>
      <el-table v-else :data="bookings.filter((item) => item.status === 'CONFIRMED' || item.status === 'WAITLISTED')" stripe>
        <el-table-column label="课程" min-width="180">
          <template #default="{ row }">
            <strong style="color: var(--gym-ink)">{{ row.courseName }}</strong>
            <span style="display: block; color: var(--gym-muted); font-size: 12px">{{ row.coachName }} · {{ row.room }}</span>
          </template>
        </el-table-column>
        <el-table-column label="上课时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.startsAt) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="bookingStatusMap[row.status]?.type || 'info'">
              {{ bookingStatusMap[row.status]?.label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="候补号" width="90">
          <template #default="{ row }">{{ row.queueNo ? `#${row.queueNo}` : '—' }}</template>
        </el-table-column>
      </el-table>
    </section>
  </div>
</template>
