<template>
  <div>
    <el-row :gutter="16" class="mb-16">
      <el-col :span="8">
        <el-card class="balance-card">
          <div class="balance-label">可提现余额</div>
          <div class="balance-value">¥{{ balance }}</div>
          <el-button type="primary" size="small" @click="withdrawDialog = true" style="margin-top:12px">申请提现</el-button>
        </el-card>
      </el-col>
    </el-row>

    <el-card>
      <template #header><span class="title">利润明细账单</span></template>
      <el-table :data="ledgerList" v-loading="loading" stripe border>
        <el-table-column prop="orderId" label="订单ID" width="100" />
        <el-table-column prop="totalAmount" label="订单金额" width="120">
          <template #default="{ row }">¥{{ row.totalAmount }}</template>
        </el-table-column>
        <el-table-column prop="baseFreight" label="平台底价" width="120">
          <template #default="{ row }">¥{{ row.baseFreight }}</template>
        </el-table-column>
        <el-table-column prop="agentProfit" label="我的利润" width="120">
          <template #default="{ row }"><span class="profit">¥{{ row.agentProfit }}</span></template>
        </el-table-column>
        <el-table-column label="结算状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.settleStatus === 1 ? 'success' : 'warning'" size="small">
              {{ row.settleStatus === 1 ? '已结算' : '待结算' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="时间" />
      </el-table>
    </el-card>

    <!-- 申请提现对话框 -->
    <el-dialog v-model="withdrawDialog" title="申请提现" width="480px">
      <el-form :model="withdrawForm" label-width="100px">
        <el-form-item label="提现金额">
          <el-input-number v-model="withdrawForm.amount" :min="1" :max="Number(balance)" :precision="2" style="width:100%" />
          <div class="tip">可提现余额：¥{{ balance }}</div>
        </el-form-item>
        <el-form-item label="收款银行"><el-input v-model="withdrawForm.bankName" /></el-form-item>
        <el-form-item label="收款账号"><el-input v-model="withdrawForm.bankAccount" /></el-form-item>
        <el-form-item label="户名"><el-input v-model="withdrawForm.bankHolder" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="withdrawForm.applyRemark" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="withdrawDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleWithdraw">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/api/request'

const loading = ref(false)
const submitting = ref(false)
const balance = ref('0.00')
const ledgerList = ref<any[]>([])
const withdrawDialog = ref(false)
const withdrawForm = reactive({
  amount: 0,
  bankName: '',
  bankAccount: '',
  bankHolder: '',
  applyRemark: '',
})

async function loadBalance() {
  const res: any = await request.get('/agent/finance/balance')
  balance.value = res.data || '0.00'
}

async function loadLedger() {
  loading.value = true
  try {
    const res: any = await request.get('/agent/finance/ledger', { params: { current: 1, size: 20 } })
    ledgerList.value = res.data?.records || []
  } finally {
    loading.value = false
  }
}

async function handleWithdraw() {
  submitting.value = true
  try {
    await request.post('/agent/finance/withdraw', withdrawForm)
    ElMessage.success('提现申请已提交')
    withdrawDialog.value = false
    await loadBalance()
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadBalance()
  loadLedger()
})
</script>

<style scoped>
.mb-16 { margin-bottom: 16px; }
.balance-card { text-align: center; padding: 16px 0; }
.balance-label { font-size: 14px; color: #909399; }
.balance-value { font-size: 36px; font-weight: 700; color: #67c23a; margin-top: 8px; }
.title { font-size: 16px; font-weight: 600; }
.profit { color: #67c23a; font-weight: 600; }
.tip { font-size: 12px; color: #909399; margin-top: 4px; }
</style>
