<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { courseApi, rbacApi, scheduleApi } from '@/api/gym'
import type { BookingView, CoachOption, Course, ScheduleView } from '@/types'
import { bookingStatusMap, formatDateTime, scheduleStatusMap, toInputDateTime } from '@/utils/format'

const schedules = ref<ScheduleView[]>([])
const courses = ref<Course[]>([])
const coaches = ref<CoachOption[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)
const keyword = ref('')
const statusFilter = ref('')

const rosterVisible = ref(false)
const rosterLoading = ref(false)
const roster = ref<BookingView[]>([])
const rosterTitle = ref('')
const rosterScheduleId = ref<number | null>(null)
const rosterStatus = ref('')

const form = reactive({
  courseId: null as number | null,
  coachId: null as number | null,
  room: '',
  startsAt: '',
  endsAt: '',
  bookingDeadline: '',
  cancelDeadline: '',
  capacity: 12,
  status: 'OPEN',
})

async function load() {
  loading.value = true
  try {
    schedules.value = await scheduleApi.adminList({
      keyword: keyword.value || undefined,
      status: statusFilter.value || undefined,
    })
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载排期失败')
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  const starts = new Date()
  starts.setDate(starts.getDate() + 2)
  starts.setHours(19, 0, 0, 0)
  const ends = new Date(starts.getTime() + 60 * 60 * 1000)
  Object.assign(form, {
    courseId: courses.value[0]?.id ?? null,
    coachId: coaches.value[0]?.id ?? null,
    room: '',
    startsAt: toInputDateTime(starts),
    endsAt: toInputDateTime(ends),
    bookingDeadline: toInputDateTime(new Date(starts.getTime() - 60 * 60 * 1000)),
    cancelDeadline: toInputDateTime(new Date(starts.getTime() - 2 * 60 * 60 * 1000)),
    capacity: courses.value[0]?.defaultCapacity ?? 12,
    status: 'OPEN',
  })
  dialogVisible.value = true
}

function openEdit(row: ScheduleView) {
  editingId.value = row.id
  Object.assign(form, {
    courseId: row.courseId,
    coachId: row.coachId,
    room: row.room,
    startsAt: row.startsAt,
    endsAt: row.endsAt,
    bookingDeadline: row.bookingDeadline,
    cancelDeadline: row.cancelDeadline,
    capacity: row.capacity,
    status: row.status,
  })
  dialogVisible.value = true
}

function onCourseChange(courseId: number) {
  const course = courses.value.find((item) => item.id === courseId)
  if (course && !editingId.value) {
    form.capacity = course.defaultCapacity
    if (form.startsAt) onStartChange(form.startsAt)
  }
}

function onStartChange(value: string) {
  if (!value) return
  const course = courses.value.find((item) => item.id === form.courseId)
  const duration = course?.durationMinutes ?? 60
  const starts = new Date(value)
  form.endsAt = toInputDateTime(new Date(starts.getTime() + duration * 60 * 1000))
  form.bookingDeadline = toInputDateTime(new Date(starts.getTime() - 60 * 60 * 1000))
  form.cancelDeadline = toInputDateTime(new Date(starts.getTime() - 2 * 60 * 60 * 1000))
}

async function save() {
  if (!form.courseId || !form.coachId || !form.room.trim() || !form.startsAt || !form.endsAt) {
    ElMessage.warning('请完整填写课程、教练、场地和时间')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await scheduleApi.update(editingId.value, form)
      ElMessage.success('排期已更新')
    } else {
      await scheduleApi.create(form)
      ElMessage.success('排期已创建')
    }
    dialogVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '保存失败')
  } finally {
    saving.value = false
  }
}

async function openRoster(row: ScheduleView) {
  rosterTitle.value = `${row.courseName} · ${formatDateTime(row.startsAt)}`
  rosterScheduleId.value = row.id
  rosterStatus.value = ''
  rosterVisible.value = true
  await loadRoster()
}

async function loadRoster() {
  if (!rosterScheduleId.value) return
  rosterLoading.value = true
  try {
    roster.value = await scheduleApi.adminRoster(rosterScheduleId.value, rosterStatus.value || undefined)
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载名单失败')
  } finally {
    rosterLoading.value = false
  }
}

onMounted(async () => {
  try {
    ;[courses.value, coaches.value] = await Promise.all([courseApi.list(), rbacApi.coaches()])
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载课程/教练失败')
  }
  await load()
})
</script>

<template>
  <div>
    <div class="page-head">
      <div>
        <h1>排期与名单</h1>
        <p>管理具体场次的教练、场地、容量与截止时间；点击“名单”查看已确认和候补队列顺序。</p>
      </div>
      <el-button type="primary" @click="openCreate">新增排期</el-button>
    </div>

    <section class="surface surface-pad">
      <div class="toolbar">
        <el-input v-model="keyword" clearable placeholder="搜索课程、教练或场地" style="width: 270px" @keyup.enter="load" />
        <el-select v-model="statusFilter" clearable placeholder="全部状态" style="width: 140px" @change="load">
          <el-option label="报名中" value="OPEN" />
          <el-option label="已停报" value="CLOSED" />
          <el-option label="已取消" value="CANCELLED" />
        </el-select>
        <el-button @click="load">查询</el-button>
      </div>

      <el-table v-loading="loading" :data="schedules" stripe>
        <el-table-column label="课程 / 教练" min-width="180">
          <template #default="{ row }">
            <strong style="color: var(--gym-ink)">{{ row.courseName }}</strong>
            <span style="display: block; color: var(--gym-muted); font-size: 12px">
              {{ row.coachName }} · {{ row.category || '未分类' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="时间 / 场地" min-width="205">
          <template #default="{ row }">
            {{ formatDateTime(row.startsAt) }}
            <span style="display: block; color: var(--gym-muted); font-size: 12px">{{ row.room }}</span>
          </template>
        </el-table-column>
        <el-table-column label="名额" width="120">
          <template #default="{ row }">
            <strong>{{ row.bookedCount }} / {{ row.capacity }}</strong>
            <span style="display: block; color: var(--gym-muted); font-size: 12px">剩余 {{ row.remainingSeats }}</span>
          </template>
        </el-table-column>
        <el-table-column label="候补" width="90">
          <template #default="{ row }">
            <el-tag :type="row.waitlistCount ? 'warning' : 'info'" effect="plain">{{ row.waitlistCount }} 人</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="截止时间" width="170">
          <template #default="{ row }">
            报名 {{ formatDateTime(row.bookingDeadline) }}
            <span style="display: block; color: var(--gym-muted); font-size: 12px">取消 {{ formatDateTime(row.cancelDeadline) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="95">
          <template #default="{ row }">
            <el-tag :type="scheduleStatusMap[row.status]?.type || 'info'">
              {{ scheduleStatusMap[row.status]?.label || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="145" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openRoster(row)">名单</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑排期' : '新增排期'" width="640px">
      <el-form label-position="top">
        <div class="detail-grid">
          <el-form-item label="课程" required>
            <el-select v-model="form.courseId" style="width: 100%" @change="onCourseChange">
              <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="教练" required>
            <el-select v-model="form.coachId" style="width: 100%">
              <el-option v-for="coach in coaches" :key="coach.id" :label="coach.name" :value="coach.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="上课场地" required>
            <el-input v-model="form.room" placeholder="例如：团课教室 A" />
          </el-form-item>
          <el-form-item label="课程容量" required>
            <el-input-number v-model="form.capacity" :min="1" :max="200" style="width: 100%" />
          </el-form-item>
          <el-form-item label="开始时间" required>
            <el-date-picker
              v-model="form.startsAt"
              type="datetime"
              value-format="YYYY-MM-DDTHH:mm:ss"
              style="width: 100%"
              @change="onStartChange"
            />
          </el-form-item>
          <el-form-item label="结束时间" required>
            <el-date-picker v-model="form.endsAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width: 100%" />
          </el-form-item>
          <el-form-item label="报名截止时间" required>
            <el-date-picker v-model="form.bookingDeadline" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width: 100%" />
          </el-form-item>
          <el-form-item label="取消截止时间" required>
            <el-date-picker v-model="form.cancelDeadline" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="排期状态">
          <el-radio-group v-model="form.status">
            <el-radio value="OPEN">报名中</el-radio>
            <el-radio value="CLOSED">停止报名</el-radio>
            <el-radio value="CANCELLED">取消排期</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存排期</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="rosterVisible" :title="rosterTitle" size="660px">
      <div class="toolbar">
        <el-select v-model="rosterStatus" clearable placeholder="全部预约状态" style="width: 180px" @change="loadRoster">
          <el-option label="已报名" value="CONFIRMED" />
          <el-option label="候补中" value="WAITLISTED" />
          <el-option label="已取消" value="CANCELLED" />
        </el-select>
        <span style="color: var(--gym-muted); font-size: 13px">共 {{ roster.length }} 条记录</span>
      </div>
      <el-table v-loading="rosterLoading" :data="roster" stripe>
        <el-table-column label="会员" min-width="150">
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
        <el-table-column label="操作时间" width="165">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
      </el-table>
    </el-drawer>
  </div>
</template>
