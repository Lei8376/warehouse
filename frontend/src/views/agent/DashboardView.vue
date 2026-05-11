<template>
  <div>
    <el-row :gutter="16" class="stat-row">
      <el-col :span="6" v-for="stat in stats" :key="stat.label">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-icon">{{ stat.icon }}</div>
          <div class="stat-value">{{ stat.value }}</div>
          <div class="stat-label">{{ stat.label }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="mt-16">
      <el-col :span="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>快捷操作</span>
            </div>
          </template>
          <el-space wrap>
            <el-button type="primary" @click="$router.push('/agent/channel')">设置加价规则</el-button>
            <el-button @click="$router.push('/agent/customer')">查看客户</el-button>
            <el-button @click="$router.push('/agent/finance')">财务结算</el-button>
          </el-space>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header><span>账号信息</span></template>
          <el-descriptions :column="1">
            <el-descriptions-item label="用户名">{{ authStore.userInfo?.username }}</el-descriptions-item>
            <el-descriptions-item label="真实姓名">{{ authStore.userInfo?.realName }}</el-descriptions-item>
            <el-descriptions-item label="角色">货代</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useAuthStore } from '@/store/auth'

const authStore = useAuthStore()

const stats = ref([
  { icon: '👥', value: '--', label: '名下用户数' },
  { icon: '📦', value: '--', label: '今日预报量' },
  { icon: '🛒', value: '--', label: '待支付订单' },
  { icon: '💰', value: '--', label: '累计利润(元)' },
])
</script>

<style scoped>
.stat-row { margin-bottom: 16px; }
.mt-16 { margin-top: 0; }
.stat-card { text-align: center; padding: 8px 0; }
.stat-icon { font-size: 32px; margin-bottom: 8px; }
.stat-value { font-size: 28px; font-weight: 700; color: #409eff; margin-bottom: 4px; }
.stat-label { font-size: 13px; color: #909399; }
.card-header { display: flex; align-items: center; justify-content: space-between; }
</style>
