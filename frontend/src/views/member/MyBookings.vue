<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { bookingApi } from '@/api/gym'
import type { BookingView } from '@/types'
import { bookingStatusMap, formatDateTime } from '@/utils/format'

const bookings = ref<BookingView[]>([])
const loading = ref(false)
const actingId = ref<number | null>(null)
const filter = ref('ACTIVE')

const filtered = computed(() => {
  if (filter.value === 'ACTIVE') return bookings.value.filter((item) => ['CONFIRMED', 'WAITLISTED'].includes(item.status))
  if (filter.value === 'HISTORY') return bookings.value.filter((item) => ['CANCELLED', 'ATTENDED'].includes(item.status))
  return bookings.value
})

async function load() {
  loading.value = true
  try {
    bookings.value = await bookingApi.myBookings()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载预约失败')
  } finally {
    loading.value = false
  }
}

async function cancel(row: BookingView) {
  try {
    await ElMessageBox.confirm(`确认取消“${row.courseName}”的${row.status === 'WAITLISTED' ? '候补' : '预约'}吗？`, '取消确认', {
      type: 'warning',
    })
    actingId.value = row.id
    const result = await bookingApi.cancel(row.scheduleId)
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
        <h1>我的预约</h1>
        <p>查看预约、候补和取消记录。取消已确认预约后，最早进入候补队列的会员会在同一事务中自动递补。</p>
      </div>
      <el-button type="primary" @click="$router.push('/member/schedules')">继续选课</el-button>
    </div>

    <section class="surface surface-pad">
      <div class="toolbar">
        <el-radio-group v-model="filter">
          <el-radio-button value="ACTIVE">当前有效</el-radio-button>
          <el-radio-button value="HISTORY">历史记录</el-radio-button>
          <el-radio-button value="ALL">全部</el-radio-button>
        </el-radio-group>
        <span style="color: var(--gym-muted); font-size: 13px">共 {{ filtered.length }} 条</span>
      </div>

      <el-table v-loading="loading" :data="filtered" stripe>
        <el-table-column label="课程" min-width="180">
          <template #default="{ row }">
            <strong style="color: var(--gym-ink)">{{ row.courseName }}</strong>
            <span style="display: block; color: var(--gym-muted); font-size: 12px">{{ row.coachName }} · {{ row.room }}</span>
          </template>
        </el-table-column>
        <el-table-column label="上课时间" width="175">
          <template #default="{ row }">{{ formatDateTime(row.startsAt) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="bookingStatusMap[row.status]?.type || 'info'">
              {{ bookingStatusMap[row.status]?.label || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="候补号" width="90">
          <template #default="{ row }">{{ row.queueNo ? `#${row.queueNo}` : '—' }}</template>
        </el-table-column>
        <el-table-column label="操作时间" width="175">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.cancellable"
              link
              type="danger"
              :loading="actingId === row.id"
              @click="cancel(row)"
            >
              取消{{ row.status === 'WAITLISTED' ? '候补' : '预约' }}
            </el-button>
            <span v-else style="color: var(--gym-muted); font-size: 12px">—</span>
          </template>
        </el-table-column>
      </el-table>
    </section>
  </div>
</template>
