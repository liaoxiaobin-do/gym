<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { memberApi } from '@/api/gym'
import type { MemberProfile } from '@/types'
import { formatDate } from '@/utils/format'

const loading = ref(false)
const saving = ref(false)
const profile = ref<MemberProfile | null>(null)
const form = reactive({
  gender: '',
  birthday: '',
  heightCm: undefined as number | undefined,
  weightKg: undefined as number | undefined,
  emergencyContact: '',
})

async function load() {
  loading.value = true
  try {
    profile.value = await memberApi.profile()
    Object.assign(form, {
      gender: profile.value.gender || '',
      birthday: profile.value.birthday || '',
      heightCm: profile.value.heightCm,
      weightKg: profile.value.weightKg,
      emergencyContact: profile.value.emergencyContact || '',
    })
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载个人资料失败')
  } finally {
    loading.value = false
  }
}

async function save() {
  saving.value = true
  try {
    profile.value = await memberApi.updateProfile({
      gender: form.gender || undefined,
      birthday: form.birthday || undefined,
      heightCm: form.heightCm,
      weightKg: form.weightKg,
      emergencyContact: form.emergencyContact || undefined,
    })
    ElMessage.success('个人资料已更新')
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
        <h1>个人资料</h1>
        <p>维护会员基础身体数据与紧急联系人。账号、姓名和手机号由管理员统一维护。</p>
      </div>
    </div>

    <div v-loading="loading" class="stat-grid" style="grid-template-columns: 300px minmax(0, 1fr); align-items: start">
      <section class="surface surface-pad" style="text-align: center">
        <div class="user-avatar" style="width: 84px; height: 84px; margin: 4px auto 16px; font-size: 34px; border-radius: 25px">
          {{ profile?.displayName?.charAt(0) || '会' }}
        </div>
        <h2 style="margin-bottom: 6px; color: var(--gym-ink)">{{ profile?.displayName }}</h2>
        <p style="color: var(--gym-muted); margin-bottom: 14px">@{{ profile?.username }} · {{ profile?.phone || '未绑定手机号' }}</p>
        <el-tag type="success" round>会员等级 {{ profile?.membershipLevel ?? '—' }} 级</el-tag>
        <div class="detail-item" style="margin-top: 20px; text-align: left">
          <small>会员到期日</small>
          <strong>{{ formatDate(profile?.membershipExpireAt) }}</strong>
        </div>
      </section>

      <section class="surface surface-pad">
        <h3 style="margin-bottom: 18px; color: var(--gym-ink)">身体数据与联系人</h3>
        <el-form label-position="top">
          <div class="detail-grid">
            <el-form-item label="性别">
              <el-select v-model="form.gender" clearable style="width: 100%">
                <el-option label="男" value="男" />
                <el-option label="女" value="女" />
              </el-select>
            </el-form-item>
            <el-form-item label="生日">
              <el-date-picker v-model="form.birthday" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
            <el-form-item label="身高（cm）">
              <el-input-number v-model="form.heightCm" :min="50" :max="250" style="width: 100%" />
            </el-form-item>
            <el-form-item label="体重（kg）">
              <el-input-number v-model="form.weightKg" :min="20" :max="300" :precision="2" :step="0.5" style="width: 100%" />
            </el-form-item>
          </div>
          <el-form-item label="紧急联系人">
            <el-input v-model="form.emergencyContact" placeholder="姓名与联系电话" maxlength="100" />
          </el-form-item>
          <el-button type="primary" :loading="saving" @click="save">保存修改</el-button>
        </el-form>
      </section>
    </div>
  </div>
</template>
