<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { rbacApi } from '@/api/gym'
import type { PermissionItem, RoleView } from '@/types'
import { roleLabelMap } from '@/utils/format'

const roles = ref<RoleView[]>([])
const permissions = ref<PermissionItem[]>([])
const selectedRoleId = ref<number | null>(null)
const selectedIds = ref<number[]>([])
const loading = ref(false)
const saving = ref(false)

const selectedRole = computed(() => roles.value.find((role) => role.id === selectedRoleId.value) || null)

watch(selectedRole, (role) => {
  selectedIds.value = role ? [...role.permissionIds] : []
})

async function load() {
  loading.value = true
  try {
    ;[roles.value, permissions.value] = await Promise.all([rbacApi.roles(), rbacApi.permissions()])
    if (!selectedRoleId.value && roles.value.length) {
      selectedRoleId.value = roles.value[0].id
      selectedIds.value = [...roles.value[0].permissionIds]
    }
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function save() {
  if (!selectedRoleId.value) return
  saving.value = true
  try {
    await rbacApi.updateRolePermissions(selectedRoleId.value, selectedIds.value)
    ElMessage.success('权限已保存，拥有该角色的用户旧令牌已立即失效')
    await load()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-head">
      <div>
        <h1>角色权限</h1>
        <p>RBAC 角色与权限码映射。权限码进入 JWT authorities，并通过 Spring Security 方法级注解在后端强制校验。</p>
      </div>
    </div>

    <div v-loading="loading" class="stat-grid" style="grid-template-columns: 280px minmax(0, 1fr); align-items: start">
      <section class="surface surface-pad">
        <h3 style="margin-bottom: 14px; color: var(--gym-ink)">系统角色</h3>
        <div class="nav-menu">
          <button
            v-for="role in roles"
            :key="role.id"
            type="button"
            class="role-card"
            :class="{ active: role.id === selectedRoleId }"
            @click="selectedRoleId = role.id"
          >
            <strong>{{ role.name }} <small>{{ role.code }}</small></strong>
            <span>{{ role.description }}</span>
            <em>{{ role.permissionIds.length }} 项权限</em>
          </button>
        </div>
      </section>

      <section class="surface surface-pad">
        <div class="page-head" style="margin-bottom: 16px">
          <div>
            <h3 style="margin: 0 0 5px; color: var(--gym-ink)">
              {{ selectedRole ? `${selectedRole.name}（${selectedRole.code}）` : '选择角色' }}
            </h3>
            <p style="margin: 0; color: var(--gym-muted); font-size: 13px">
              共 {{ permissions.length }} 项权限，已选择 {{ selectedIds.length }} 项
            </p>
          </div>
          <el-button v-permission="'rbac:manage'" type="primary" :loading="saving" @click="save">保存权限</el-button>
        </div>

        <el-checkbox-group v-model="selectedIds" class="permission-grid">
          <label v-for="permission in permissions" :key="permission.id" class="permission-item">
            <el-checkbox :value="permission.id" />
            <span>
              <strong>{{ permission.name }}</strong>
              <code>{{ permission.code }}</code>
              <small>{{ permission.description }}</small>
            </span>
          </label>
        </el-checkbox-group>
      </section>
    </div>
  </div>
</template>

<style scoped>
.role-card {
  width: 100%;
  display: grid;
  gap: 7px;
  padding: 14px;
  border: 1px solid var(--gym-line);
  border-radius: 12px;
  background: #fbfdfc;
  color: var(--gym-text);
  text-align: left;
  cursor: pointer;
}
.role-card:hover,
.role-card.active {
  border-color: #7bc799;
  background: #f0faf3;
}
.role-card strong {
  color: var(--gym-ink);
}
.role-card small {
  margin-left: 4px;
  color: var(--gym-muted);
  font-weight: 500;
}
.role-card span,
.role-card em {
  color: var(--gym-muted);
  font-size: 12px;
  font-style: normal;
  line-height: 1.5;
}
.permission-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 11px;
}
.permission-item {
  display: flex;
  align-items: flex-start;
  gap: 9px;
  padding: 12px;
  border: 1px solid #e7eee9;
  border-radius: 11px;
  background: #fbfdfc;
}
.permission-item span {
  display: grid;
  gap: 4px;
}
.permission-item strong {
  color: var(--gym-ink);
  font-size: 13px;
}
.permission-item code {
  width: fit-content;
  padding: 2px 6px;
  border-radius: 5px;
  color: #166534;
  background: #dcfce7;
  font-size: 11px;
}
.permission-item small {
  color: var(--gym-muted);
  font-size: 12px;
  line-height: 1.5;
}
@media (max-width: 900px) {
  .stat-grid[style] {
    grid-template-columns: 1fr !important;
  }
  .permission-grid {
    grid-template-columns: 1fr;
  }
}
</style>
