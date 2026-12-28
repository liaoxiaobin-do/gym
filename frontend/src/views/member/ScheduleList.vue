<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { bookingApi } from '@/api/gym'
import type { ScheduleView } from '@/types'
import { bookingStatusMap, formatDateTime, scheduleStatusMap } from '@/utils/format'

const schedules = ref<ScheduleView[]>([])
const loading = ref(false)
const actingId = ref<number | null>(null)
const keyword = ref('')

async function load() {
  loading.value = true
  try {
    schedules.value = await bookingApi.memberSchedules({ keyword: keyword.value || undefined })
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载排期失败')
  } finally {
    loading.value = false
  }
}

function percent(row: ScheduleView) {
  return row.capacity ? Math.min(100, Math.round((row.bookedCount / row.capacity) * 100)) : 0
}

async function book(row: ScheduleView) {
  const waitlist = row.remainingSeats <= 0
  try {
    await ElMessageBox.confirm(
      waitlist
        ? `“${row.courseName}”名额已满，是否加入候补队列？`
        : `确认预约“${row.courseName}”吗？`,
      waitlist ? '加入候补' : '确认预约',
      { type: 'info', confirmButtonText: waitlist ? '加入候补' : '确认预约' },
    )
    actingId.value = row.id
    const result = await bookingApi.book(row.id)
    ElMessage.success(result.message)
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error instanceof Error ? error.message : '预约失败')
    }
  } finally {
    actingId.value = null
  }
}

async function cancel(row: ScheduleView) {
  try {
    await ElMessageBox.confirm(`确认取消“${row.courseName}”的${row.myBookingStatus === 'WAITLISTED' ? '候补' : '预约'}吗？`, '取消确认', {
      type: 'warning',
    })
    actingId.value = row.id
    const result = await bookingApi.cancel(row.id)
    ElMessage.success(result.message)
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error instanceof Error ? error.message : '取消失败')
    }
  } finally {
    actingId.value = null
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-head">
      <div>
        <h1>课程排期</h1>
        <p>浏览可报名的课程场次。名额充足时直接预约，满员时进入候补；取消后系统按候补号自动递补。</p>
      </div>
    </div>

    <section class="surface surface-pad" style="margin-bottom: 18px">
      <div class="toolbar" style="margin-bottom: 0">
        <el-input v-model="keyword" clearable placeholder="搜索课程、教练或场地" style="width: 310px" @keyup.enter="load" />
        <el-button type="primary" @click="load">搜索</el-button>
        <span style="color: var(--gym-muted); font-size: 13px">共 {{ schedules.length }} 个开放排期</span>
      </div>
    </section>

    <div v-loading="loading">
      <div v-if="!loading && schedules.length === 0" class="surface empty-box">暂时没有可报名的课程排期</div>
      <div v-else class="schedule-grid">
        <article v-for="row in schedules" :key="row.id" class="schedule-card">
          <div class="schedule-cover">
            <div>
              <span class="category-pill">{{ row.category || '健身课程' }}</span>
              <h3 style="margin-top: 10px">{{ row.courseName }}</h3>
            </div>
            <el-tag :type="scheduleStatusMap[row.status]?.type || 'info'" effect="dark" round>
              {{ scheduleStatusMap[row.status]?.label || row.status }}
            </el-tag>
          </div>
          <div class="schedule-body">
            <p class="schedule-desc">{{ row.coachName }} 教练 · {{ row.durationMinutes }} 分钟 · {{ row.difficulty || '通用难度' }}</p>
            <div class="meta-list">
              <span>时间：{{ formatDateTime(row.startsAt) }} - {{ formatDateTime(row.endsAt).slice(11) }}</span>
              <span>场地：{{ row.room }}</span>
              <span>报名截止：{{ formatDateTime(row.bookingDeadline) }}</span>
              <span>取消截止：{{ formatDateTime(row.cancelDeadline) }}</span>
            </div>
            <div class="capacity-row">
              <span>已报名 {{ row.bookedCount }} / {{ row.capacity }} 人</span>
              <span>{{ row.remainingSeats > 0 ? `剩余 ${row.remainingSeats} 个名额` : `候补 ${row.waitlistCount} 人` }}</span>
            </div>
            <div class="capacity-bar">
              <span :style="{ width: percent(row) + '%' }"></span>
            </div>
          </div>
          <div class="schedule-footer">
            <div>
              <template v-if="row.myBookingStatus">
                <el-tag :type="bookingStatusMap[row.myBookingStatus]?.type || 'info'">
                  {{ bookingStatusMap[row.myBookingStatus]?.label || row.myBookingStatus }}
                </el-tag>
                <span v-if="row.myQueueNo" style="margin-left: 7px; color: var(--gym-muted); font-size: 12px">
                  候补号 #{{ row.myQueueNo }}
                </span>
              </template>
              <span v-else style="color: var(--gym-muted); font-size: 12px">尚未报名</span>
            </div>
            <div style="display: flex; gap: 7px">
              <el-button
                v-if="row.myBookingStatus && row.cancellable"
                size="small"
                type="danger"
                plain
                :loading="actingId === row.id"
                @click="cancel(row)"
              >
                取消{{ row.myBookingStatus === 'WAITLISTED' ? '候补' : '预约' }}
              </el-button>
              <el-button
                v-if="!row.myBookingStatus"
                size="small"
                :type="row.remainingSeats > 0 ? 'primary' : 'warning'"
                :loading="actingId === row.id"
                @click="book(row)"
              >
                {{ row.remainingSeats > 0 ? '立即预约' : '加入候补' }}
              </el-button>
            </div>
          </div>
        </article>
      </div>
    </div>
  </div>
</template>
