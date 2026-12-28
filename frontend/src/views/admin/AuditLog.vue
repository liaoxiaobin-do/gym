<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { auditApi } from '@/api/gym'
import type { AuditLog } from '@/types'
import { formatDateTime } from '@/utils/format'

const logs = ref<AuditLog[]>([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    logs.value = await auditApi.recent(300)
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载审计日志失败')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-head">
      <div>
        <h1>审计日志</h1>
        <p>记录登录、预约成功、候补递补、RBAC 变更等关键操作，并关联 traceId 与客户端地址。</p>
      </div>
      <el-button @click="load">刷新</el-button>
    </div>
    <section class="surface surface-pad">
      <el-table v-loading="loading" :data="logs" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column label="时间" width="165">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column prop="action" label="动作" width="190">
          <template #default="{ row }"><code>{{ row.action }}</code></template>
        </el-table-column>
        <el-table-column label="对象" width="150">
          <template #default="{ row }">{{ row.resourceType }} #{{ row.resourceId || '—' }}</template>
        </el-table-column>
        <el-table-column prop="actorUserId" label="操作人 ID" width="100">
          <template #default="{ row }">{{ row.actorUserId || '系统' }}</template>
        </el-table-column>
        <el-table-column prop="detail" label="详情" min-width="260" show-overflow-tooltip />
        <el-table-column prop="ip" label="IP" width="130" />
        <el-table-column prop="traceId" label="TraceId" width="190" show-overflow-tooltip>
          <template #default="{ row }"><span class="mono">{{ row.traceId || '—' }}</span></template>
        </el-table-column>
      </el-table>
    </section>
  </div>
</template>
