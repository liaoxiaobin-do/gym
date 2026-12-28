<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { courseApi } from '@/api/gym'
import type { Course } from '@/types'

const courses = ref<Course[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)

const form = reactive({
  name: '',
  category: '',
  difficulty: '入门',
  durationMinutes: 60,
  defaultCapacity: 12,
  status: 'ACTIVE',
  description: '',
})

async function load() {
  loading.value = true
  try {
    courses.value = await courseApi.list()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载课程失败')
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, {
    name: '',
    category: '',
    difficulty: '入门',
    durationMinutes: 60,
    defaultCapacity: 12,
    status: 'ACTIVE',
    description: '',
  })
  dialogVisible.value = true
}

function openEdit(row: Course) {
  editingId.value = row.id
  Object.assign(form, {
    name: row.name,
    category: row.category || '',
    difficulty: row.difficulty || '',
    durationMinutes: row.durationMinutes,
    defaultCapacity: row.defaultCapacity,
    status: row.status,
    description: row.description || '',
  })
  dialogVisible.value = true
}

async function save() {
  if (!form.name.trim()) {
    ElMessage.warning('请输入课程名称')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await courseApi.update(editingId.value, form)
      ElMessage.success('课程已更新')
    } else {
      await courseApi.create(form)
      ElMessage.success('课程已创建')
    }
    dialogVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '保存失败')
  } finally {
    saving.value = false
  }
}

async function remove(row: Course) {
  try {
    await ElMessageBox.confirm(`确定删除课程“${row.name}”吗？已有排期的课程不能删除。`, '确认删除', {
      type: 'warning',
    })
    await courseApi.remove(row.id)
    ElMessage.success('课程已删除')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error instanceof Error ? error.message : '删除失败')
    }
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-head">
      <div>
        <h1>课程模板</h1>
        <p>课程模板描述课程内容、难度和默认容量，具体时间、教练与场地由排期管理。</p>
      </div>
      <el-button v-permission="'course:manage'" type="primary" @click="openCreate">新增课程</el-button>
    </div>

    <section class="surface surface-pad">
      <el-table v-loading="loading" :data="courses" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="课程" min-width="180">
          <template #default="{ row }">
            <strong style="color: var(--gym-ink)">{{ row.name }}</strong>
            <span style="display: block; color: var(--gym-muted); font-size: 12px">{{ row.category || '未分类' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="difficulty" label="难度" width="90" />
        <el-table-column label="时长 / 容量" width="130">
          <template #default="{ row }">{{ row.durationMinutes }} 分钟 · {{ row.defaultCapacity }} 人</template>
        </el-table-column>
        <el-table-column prop="description" label="介绍" min-width="260" show-overflow-tooltip />
        <el-table-column label="状态" width="95">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'">
              {{ row.status === 'ACTIVE' ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑课程' : '新增课程'" width="580px">
      <el-form label-position="top">
        <el-form-item label="课程名称" required>
          <el-input v-model="form.name" placeholder="例如：燃脂搏击操" />
        </el-form-item>
        <div class="detail-grid">
          <el-form-item label="课程分类">
            <el-input v-model="form.category" placeholder="有氧训练 / 力量训练 / 瑜伽" />
          </el-form-item>
          <el-form-item label="难度">
            <el-select v-model="form.difficulty" style="width: 100%">
              <el-option label="入门" value="入门" />
              <el-option label="中等" value="中等" />
              <el-option label="进阶" value="进阶" />
            </el-select>
          </el-form-item>
          <el-form-item label="课程时长（分钟）" required>
            <el-input-number v-model="form.durationMinutes" :min="10" :max="300" style="width: 100%" />
          </el-form-item>
          <el-form-item label="默认容量" required>
            <el-input-number v-model="form.defaultCapacity" :min="1" :max="200" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio value="ACTIVE">启用</el-radio>
            <el-radio value="INACTIVE">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="课程介绍">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
