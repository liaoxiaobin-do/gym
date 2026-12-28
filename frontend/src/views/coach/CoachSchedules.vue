<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { scheduleApi } from '@/api/gym'
import type { BookingView, ScheduleView } from '@/types'
import { bookingStatusMap, formatDateTime, scheduleStatusMap } from '@/utils/format'

const schedules = ref<ScheduleView[]>([])
const loading = ref(false)
const rosterVisible = ref(false)
const rosterLoading = ref(false)
const roster = ref<BookingView[]>([])
const rosterTitle = ref('')

async function load() {
  loading.value = true
  try {
    schedules.value = await scheduleApi.coachSchedules()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function openRoster(row: ScheduleView) {
  rosterTitle.value = `${row.courseName} · ${formatDateTime(row.startsAt)}`
  rosterVisible.value = true
  rosterLoading.value = true
  try {
    roster.value = await scheduleApi.coachRoster(row.id)
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载名单失败')
  } finally {
    rosterLoading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-head">
      <div>
        <h1>我的授课</h1>
        <p>教练只能查看自己的排期和名单；越权访问其他教练的名单会被后端数据权限拒绝。</p>
      </div>
    </div>
    <section class="surface surface-pad">
      <el-table v-loading="loading" :data="schedules" stripe>
        <el-table-column label="课程" min-width="170">
          <template #default="{ row }">
            <strong style="color: var(--gym-ink)">{{ row.courseName }}</strong>
            <span style="display: block; color: var(--gym-muted); font-size: 12px">{{ row.category }}</span>
          </template>
        </el-table-column>
        <el-table-column label="时间" width="175">
          <template #default="{ row }">{{ formatDateTime(row.startsAt) }}</template>
        </el-table-column>
        <el-table-column prop="room" label="场地" width="140" />
        <el-table-column label="报名 / 候补" width="130">
          <template #default="{ row }">{{ row.bookedCount }} / {{ row.capacity }} · 候补 {{ row.waitlistCount }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="scheduleStatusMap[row.status]?.type || 'info'">
              {{ scheduleStatusMap[row.status]?.label || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button link type="primary" @click="openRoster(row)">查看名单</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-drawer v-model="rosterVisible" :title="rosterTitle" size="620px">
      <el-table v-loading="rosterLoading" :data="roster" stripe>
        <el-table-column label="会员" min-width="160">
          <template #default="{ row }">
            <strong style="color: var(--gym-ink)">{{ row.memberName }}</strong>
            <span style="display: block; color: var(--gym-muted); font-size: 12px">@{{ row.memberUsername }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="bookingStatusMap[row.status]?.type || 'info'">
              {{ bookingStatusMap[row.status]?.label || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="候补号" width="90">
          <template #default="{ row }">{{ row.queueNo ? `#${row.queueNo}` : '—' }}</template>
        </el-table-column>
        <el-table-column label="创建时间" width="165">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
      </el-table>
    </el-drawer>
  </div>
</template>
