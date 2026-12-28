<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { dashboardApi, scheduleApi } from '@/api/gym'
import type { AdminDashboard, ConsistencyReport } from '@/types'

const loading = ref(true)
const stats = ref<AdminDashboard>({
  memberCount: 0,
  courseCount: 0,
  scheduleCount: 0,
  confirmedBookingCount: 0,
  waitlistCount: 0,
})
const inconsistencies = ref<ConsistencyReport[]>([])

async function load() {
  loading.value = true
  try {
    const [dashboard, reports] = await Promise.all([
      dashboardApi.admin(),
      scheduleApi.consistency(),
    ])
    stats.value = dashboard
    inconsistencies.value = reports
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载工作台失败')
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
        <h1>运营工作台</h1>
        <p>实时查看会员、课程排期、有效预约和候补队列。名额占用与候补递补由数据库事务统一维护。</p>
      </div>
      <div class="hero-chip" :style="{ color: inconsistencies.length === 0 ? '#bbf7d0' : '#fecaca' }">
        {{ inconsistencies.length === 0 ? '名额账实一致' : `发现 ${inconsistencies.length} 条不一致` }}
      </div>
    </section>

    <div class="stat-grid five">
      <article class="stat-card">
        <div class="stat-label">会员总数</div>
        <div class="stat-value">{{ stats.memberCount }}</div>
        <div class="stat-foot">已绑定会员角色的账号</div>
      </article>
      <article class="stat-card">
        <div class="stat-label">课程模板</div>
        <div class="stat-value">{{ stats.courseCount }}</div>
        <div class="stat-foot">可复用的课程内容</div>
      </article>
      <article class="stat-card">
        <div class="stat-label">课程排期</div>
        <div class="stat-value">{{ stats.scheduleCount }}</div>
        <div class="stat-foot">所有具体上课场次</div>
      </article>
      <article class="stat-card">
        <div class="stat-label">有效预约</div>
        <div class="stat-value">{{ stats.confirmedBookingCount }}</div>
        <div class="stat-foot">状态为 CONFIRMED 的记录</div>
      </article>
      <article class="stat-card">
        <div class="stat-label">候补队列</div>
        <div class="stat-value">{{ stats.waitlistCount }}</div>
        <div class="stat-foot">等待自动递补的会员</div>
      </article>
    </div>

    <div class="stat-grid" style="grid-template-columns: repeat(3, minmax(0, 1fr))">
      <article class="stat-card">
        <div class="stat-label">预约一致性策略</div>
        <h3 style="margin: 12px 0 8px; color: var(--gym-ink)">排期行锁 + 严格事务</h3>
        <p style="margin: 0; color: var(--gym-muted); line-height: 1.75; font-size: 13px">
          同一场次的报名、取消、候补递补先争抢排期行锁，再在 READ_COMMITTED 事务内完成状态与人数更新。
        </p>
      </article>
      <article class="stat-card">
        <div class="stat-label">数据完整性兜底</div>
        <h3 style="margin: 12px 0 8px; color: var(--gym-ink)">唯一约束 + 条件更新</h3>
        <p style="margin: 0; color: var(--gym-muted); line-height: 1.75; font-size: 13px">
          同一会员同一排期唯一；名额条件更新要求仍有余量；候补号递增，不会出现重复或回退。
        </p>
      </article>
      <article class="stat-card">
        <div class="stat-label">RBAC 权限闭环</div>
        <h3 style="margin: 12px 0 8px; color: var(--gym-ink)">权限版本即时失效</h3>
        <p style="margin: 0; color: var(--gym-muted); line-height: 1.75; font-size: 13px">
          用户角色、权限或状态变化会递增 token_version，旧 Access Token 立即失效，前端刷新后拿到新权限。
        </p>
      </article>
    </div>

    <section v-if="inconsistencies.length" class="surface surface-pad">
      <h3 style="margin-bottom: 12px; color: #b91c1c">一致性异常</h3>
      <el-table :data="inconsistencies" stripe>
        <el-table-column prop="scheduleId" label="排期 ID" />
        <el-table-column prop="bookedCount" label="booked_count" />
        <el-table-column prop="confirmedRecords" label="有效预约记录数" />
      </el-table>
    </section>
  </div>
</template>
