<template>
  <div>
    <el-alert type="info" :closable="false" show-icon style="margin-bottom:16px"
      title="加价规则设置：加价值不能为负数（底价保护）。PERCENT 模式中，0.15 表示在底价基础上加价 15%。" />

    <el-row :gutter="16">
      <el-col :span="14">
        <el-card>
          <template #header><span class="title">我的加价规则</span></template>
          <el-table :data="myRules" v-loading="rulesLoading" stripe border>
            <el-table-column prop="channelId" label="渠道ID" width="90" />
            <el-table-column label="加价类型" width="100">
              <template #default="{ row }">
                <el-tag :type="row.markupType === 'FIXED' ? '' : 'success'" size="small">
                  {{ row.markupType === 'FIXED' ? '固定金额' : '百分比' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="加价值" width="120">
              <template #default="{ row }">
                {{ row.markupType === 'FIXED' ? `¥${row.markupValue}` : `${(row.markupValue * 100).toFixed(1)}%` }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80">
              <template #default="{ row }">
                <el-button link size="small" @click="openEdit(row)">修改</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>

      <el-col :span="10">
        <el-card>
          <template #header><span class="title">设置加价规则</span></template>
          <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
            <el-form-item label="渠道" prop="channelId">
              <el-select v-model="form.channelId" placeholder="选择渠道" style="width:100%">
                <el-option v-for="c in channels" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="加价类型" prop="markupType">
              <el-radio-group v-model="form.markupType">
                <el-radio value="FIXED">固定金额（元）</el-radio>
                <el-radio value="PERCENT">百分比</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="加价值" prop="markupValue">
              <el-input-number v-model="form.markupValue" :min="0" :precision="4" style="width:100%" />
              <div class="tip">{{ form.markupType === 'FIXED' ? '单位：元，不能为负数' : '如 0.15 表示加价15%，不能为负数' }}</div>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="handleSave" style="width:100%">保存规则</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, reactive } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { channelApi } from '@/api/channel'

const rulesLoading = ref(false)
const saving = ref(false)
const myRules = ref<any[]>([])
const channels = ref<any[]>([])
const formRef = ref<FormInstance>()
const form = reactive({ channelId: undefined as number | undefined, markupType: 'FIXED', markupValue: 0 })
const rules: FormRules = {
  channelId: [{ required: true, message: '请选择渠道', trigger: 'change' }],
  markupType: [{ required: true, message: '请选择加价类型' }],
  markupValue: [{ required: true, message: '请输入加价值' }],
}

async function loadData() {
  rulesLoading.value = true
  try {
    const [rulesRes, channelRes]: any[] = await Promise.all([channelApi.myPriceRules(), channelApi.agentListChannels()])
    myRules.value = rulesRes.data || []
    channels.value = channelRes.data || []
  } finally { rulesLoading.value = false }
}

function openEdit(row: any) {
  form.channelId = row.channelId
  form.markupType = row.markupType
  form.markupValue = row.markupValue
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await channelApi.setPriceRule(form)
    ElMessage.success('加价规则已保存')
    loadData()
  } finally { saving.value = false }
}

onMounted(loadData)
</script>

<style scoped>
.title { font-size: 16px; font-weight: 600; }
.tip { font-size: 12px; color: #909399; margin-top: 4px; }
</style>
