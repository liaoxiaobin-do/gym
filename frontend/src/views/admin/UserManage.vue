<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { rbacApi } from '@/api/gym'
import type { RoleView, UserView } from '@/types'
import { formatDateTime, roleLabelMap } from '@/utils/format'

const users = ref<UserView[]>([])
const roles = ref<RoleView[]>([])
const loading = ref(false)
const createVisible = ref(false)
const roleVisible = ref(false)
const submitting = ref(false)
const editingUser = ref<UserView | null>(null)

const createForm = reactive({
  username: '',
  password: '',
  displayName: '',
  phone: '',
  roleCodes: ['MEMBER'] as string[],
})
const roleForm = reactive({ roleCodes: [] as string[] })

async function load() {
  loading.value = true
  try {
    ;[users.value, roles.value] = await Promise.all([rbacApi.users(), rbacApi.roles()])
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载失败')
  } finally {
    loading.value = false
  }
}

function openCreate() {
  Object.assign(createForm, {
    username: '',
    password: '',
    displayName: '',
    phone: '',
    roleCodes: ['MEMBER'],
  })
  createVisible.value = true
}

async function createUser() {
  if (!createForm.username || !createForm.password || !createForm.displayName || createForm.roleCodes.length === 0) {
    ElMessage.warning('请完整填写账号信息并选择角色')
    return
  }
  submitting.value = true
  try {
    await rbacApi.createUser(createForm)
    ElMessage.success('用户创建成功')
    createVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '创建失败')
  } finally {
    submitting.value = false
  }
}

function openRoles(user: UserView) {
  editingUser.value = user
  roleForm.roleCodes = [...user.roles]
  roleVisible.value = true
}

async function saveRoles() {
  if (!editingUser.value) return
  if (roleForm.roleCodes.length === 0) {
    ElMessage.warning('至少选择一个角色')
    return
  }
  submitting.value = true
  try {
    await rbacApi.updateUserRoles(editingUser.value.id, roleForm.roleCodes)
    ElMessage.success('角色已更新，该用户旧令牌已立即失效')
    roleVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '更新失败')
  } finally {
    submitting.value = false
  }
}

async function changeStatus(user: UserView, enabled: boolean) {
  try {
    await rbacApi.updateUserStatus(user.id, enabled ? 1 : 0)
    ElMessage.success(enabled ? '账号已启用' : '账号已停用，旧令牌已失效')
    await load()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '操作失败')
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-head">
      <div>
        <h1>用户管理</h1>
        <p>统一维护管理员、教练、会员账号。角色或状态变化后，旧 Access Token 会因权限版本变化立即失效。</p>
      </div>
      <el-button v-permission="'rbac:manage'" type="primary" @click="openCreate">新增用户</el-button>
    </div>

    <section class="surface surface-pad">
      <el-table v-loading="loading" :data="users" stripe>
        <el-table-column prop="id" label="ID" width="75" />
        <el-table-column label="用户" min-width="170">
          <template #default="{ row }">
            <strong style="color: var(--gym-ink)">{{ row.displayName }}</strong>
            <span style="display: block; color: var(--gym-muted); font-size: 12px">@{{ row.username }}</span>
          </template>
        </el-table-column>
        <el-table-column label="角色" min-width="190">
          <template #default="{ row }">
            <el-tag v-for="role in row.roles" :key="role" size="small" effect="plain" style="margin-right: 6px">
              {{ roleLabelMap[role] || role }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" min-width="130">
          <template #default="{ row }">{{ row.phone || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status === 1"
              :disabled="row.id === 1"
              @change="(value: string | number | boolean) => changeStatus(row, Boolean(value))"
            />
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="165">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-permission="'rbac:manage'" link type="primary" @click="openRoles(row)">调整角色</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-dialog v-model="createVisible" title="新增用户" width="520px">
      <el-form label-position="top">
        <el-form-item label="用户名" required>
          <el-input v-model="createForm.username" placeholder="3-50 位，不可重复" />
        </el-form-item>
        <el-form-item label="初始密码" required>
          <el-input v-model="createForm.password" type="password" show-password placeholder="至少 8 位" />
        </el-form-item>
        <el-form-item label="显示名称" required>
          <el-input v-model="createForm.displayName" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="createForm.phone" />
        </el-form-item>
        <el-form-item label="角色" required>
          <el-select v-model="createForm.roleCodes" multiple style="width: 100%">
            <el-option v-for="role in roles" :key="role.code" :label="`${role.name}（${role.code}）`" :value="role.code" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="createUser">创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="roleVisible" :title="`调整角色 · ${editingUser?.displayName || ''}`" width="460px">
      <el-alert type="info" :closable="false" show-icon style="margin-bottom: 16px" title="角色调整会立即递增该用户的 token_version，强制前端刷新令牌。" />
      <el-select v-model="roleForm.roleCodes" multiple style="width: 100%">
        <el-option v-for="role in roles" :key="role.code" :label="`${role.name}（${role.code}）`" :value="role.code" />
      </el-select>
      <template #footer>
        <el-button @click="roleVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="saveRoles">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
