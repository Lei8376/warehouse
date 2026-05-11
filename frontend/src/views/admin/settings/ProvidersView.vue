<template>
  <div class="p-8 max-w-7xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <h2 class="page-title">服务商管理</h2>
    </header>

    <div class="grid grid-cols-12 gap-6">
      <!-- 左：服务商列表 -->
      <div class="col-span-4">
        <div class="bg-surface-container-lowest rounded-3xl shadow-card">
          <div class="p-5 border-b border-surface-container-low flex items-center justify-between">
            <h3 class="font-bold text-on-surface text-base">服务商</h3>
            <button @click="showAddProvider=true" class="btn-primary h-8 px-4 flex items-center gap-1.5 text-sm">
              <span class="material-symbols-outlined text-sm">add</span>新增服务商
            </button>
          </div>
          <!-- 搜索 -->
          <div class="p-4">
            <input v-model="searchProvider" type="text" placeholder="输入API服务商别名、服务商名称、服务渠道名称、服务渠道代码"
              class="input-field h-9 text-xs w-full" />
          </div>
          <!-- 服务商列表 -->
          <div class="space-y-0.5 px-3 pb-3">
            <div v-for="p in filteredProviders" :key="p.id"
              @click="selectProvider(p)"
              :class="['flex items-center justify-between p-3 rounded-xl cursor-pointer transition-all',
                selectedProvider?.id === p.id ? 'bg-primary/10 border border-primary/20' : 'hover:bg-surface-container-low']">
              <div>
                <p class="font-bold text-on-surface text-sm">{{ p.name }}</p>
                <p class="text-[10px] text-outline mt-0.5">{{ p.channels?.length || 0 }} 个渠道</p>
              </div>
              <div class="flex items-center gap-2">
                <span :class="['w-2 h-2 rounded-full', p.enabled ? 'bg-green-500' : 'bg-surface-container-high']"></span>
                <span class="text-[10px] font-bold" :class="p.enabled ? 'text-green-600' : 'text-outline'">
                  {{ p.enabled ? '已生效' : '停用' }}
                </span>
                <button class="text-outline hover:text-primary transition-colors">
                  <span class="material-symbols-outlined text-sm">edit</span>
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 右：服务渠道列表 -->
      <div class="col-span-8">
        <div class="bg-surface-container-lowest rounded-3xl shadow-card h-full">
          <div class="p-5 border-b border-surface-container-low flex items-center justify-between">
            <h3 class="font-bold text-on-surface text-base">
              服务渠道
              <span v-if="selectedProvider" class="text-outline font-normal text-sm ml-2">
                — {{ selectedProvider.name }}
              </span>
            </h3>
            <button v-if="selectedProvider" class="btn-primary h-8 px-4 flex items-center gap-1.5 text-sm">
              <span class="material-symbols-outlined text-sm">add</span>新增服务渠道
            </button>
          </div>

          <div v-if="!selectedProvider" class="flex flex-col items-center justify-center h-64 text-outline">
            <span class="material-symbols-outlined text-5xl mb-3 text-primary/20">hub</span>
            <p class="text-sm">请先从左侧选择一个服务商</p>
          </div>

          <div v-else class="overflow-x-auto">
            <table class="data-table">
              <thead>
                <tr>
                  <th>服务渠道名称</th>
                  <th>状态</th>
                  <th>记泡规则</th>
                  <th>成本价</th>
                  <th>API 配置</th>
                  <th>轨迹</th>
                  <th>服务归类</th>
                  <th>创建时间</th>
                </tr>
              </thead>
              <tbody>
                <tr v-if="!selectedProvider.channels?.length">
                  <td colspan="8" class="text-center py-10 text-outline text-sm">
                    暂无服务渠道，点击"新增服务渠道"添加
                  </td>
                </tr>
                <tr v-for="ch in selectedProvider.channels" :key="ch.id">
                  <td>
                    <p class="font-bold text-on-surface text-sm">{{ ch.name }}</p>
                    <p class="text-[10px] text-outline">{{ ch.code }}</p>
                  </td>
                  <td>
                    <div class="flex items-center gap-2">
                      <label class="relative inline-flex items-center cursor-pointer">
                        <input type="checkbox" :checked="ch.enabled" class="sr-only peer" @change="toggleChannel(ch)" />
                        <div class="w-9 h-5 bg-surface-container-high peer-checked:bg-primary rounded-full transition-colors after:content-[''] after:absolute after:top-0.5 after:left-0.5 after:bg-white after:rounded-full after:h-4 after:w-4 after:transition-all peer-checked:after:translate-x-4"></div>
                      </label>
                      <span class="text-xs" :class="ch.enabled ? 'text-green-600 font-bold' : 'text-outline'">
                        {{ ch.enabled ? '已生效' : '停用' }}
                      </span>
                    </div>
                  </td>
                  <td>
                    <span v-if="ch.volumeDivisor" class="text-xs text-on-surface">1/{{ ch.volumeDivisor }}</span>
                    <span v-else class="text-xs text-outline">未设置</span>
                  </td>
                  <td>
                    <div class="flex items-center gap-1 text-xs">
                      <span class="text-on-surface-variant">运费</span>
                      <span :class="ch.hasPriceRule ? 'text-green-500' : 'text-error'">
                        <span class="material-symbols-outlined text-sm">{{ ch.hasPriceRule ? 'check_circle' : 'cancel' }}</span>
                      </span>
                      <span class="text-on-surface-variant">杂费</span>
                      <span class="text-outline"><span class="material-symbols-outlined text-sm">cancel</span></span>
                    </div>
                  </td>
                  <td>
                    <div class="flex items-center gap-1 text-xs">
                      <span class="text-outline">查件代码</span>
                      <span :class="ch.apiConfigured ? 'text-green-500' : 'text-error'">
                        <span class="material-symbols-outlined text-sm">{{ ch.apiConfigured ? 'check_circle' : 'cancel' }}</span>
                      </span>
                    </div>
                  </td>
                  <td>
                    <span class="text-xs text-on-surface-variant">{{ ch.trackingType || '自动生成轨迹' }}</span>
                  </td>
                  <td>
                    <span class="badge badge-grey text-xs">{{ ch.serviceType || '专线' }}</span>
                  </td>
                  <td class="text-xs text-outline">{{ formatDate(ch.createdAt) }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>

    <!-- 新增服务商弹窗 -->
    <div v-if="showAddProvider" class="fixed inset-0 bg-black/30 flex items-center justify-center z-50 p-4" @click.self="showAddProvider=false">
      <div class="bg-surface-container-lowest rounded-3xl p-8 w-full max-w-md shadow-primary-md">
        <h3 class="font-bold text-on-surface text-xl mb-5">新增服务商</h3>
        <div class="space-y-4">
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">服务商名称 *</label>
            <input v-model="newProvider.name" type="text" class="input-field" placeholder="如：货满舱" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">服务类型</label>
            <select v-model="newProvider.serviceType" class="input-field">
              <option value="EXPRESS">快递</option>
              <option value="SEA">海运</option>
              <option value="AIR">空运</option>
              <option value="RAIL">铁路</option>
            </select>
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">联系人</label>
            <input v-model="newProvider.contact" type="text" class="input-field" placeholder="联系人姓名" />
          </div>
          <div class="flex gap-3">
            <button @click="submitProvider" class="btn-primary flex-1">创建</button>
            <button @click="showAddProvider=false" class="btn-secondary px-6">取消</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/api/request'

const searchProvider = ref('')
const selectedProvider = ref<any>(null)
const showAddProvider = ref(false)
const newProvider = ref({ name: '', serviceType: 'EXPRESS', contact: '' })
const providers = ref<any[]>([])

const filteredProviders = computed(() => {
  const kw = searchProvider.value.toLowerCase()
  return providers.value.filter(p => !kw || p.name.toLowerCase().includes(kw))
})

// 加载物流渠道列表转换为服务商+渠道结构
async function loadList() {
  try {
    const res = await request.get('/admin/channel/list', { params: { size: 100 } })
    const channels = res.data?.records || res.data?.list || res.data || []
    // 按 providerType 分组
    const providerMap: Record<string, any> = {}
    channels.forEach((ch: any) => {
      const key = ch.providerType || 'MANUAL'
      if (!providerMap[key]) {
        providerMap[key] = { id: key, name: providerName(key), enabled: true, channels: [] }
      }
      providerMap[key].channels.push({
        id: ch.id, name: ch.name, code: ch.code, enabled: ch.enabled,
        volumeDivisor: ch.volumeDivisor, hasPriceRule: true, apiConfigured: key !== 'MANUAL',
        serviceType: '专线', createdAt: ch.createdAt,
      })
    })
    providers.value = Object.values(providerMap)
  } catch {
    // fallback 展示
    providers.value = [
      { id: 'HUOMC', name: '货满舱', enabled: true, channels: [] },
      { id: 'CHINA_POST', name: '中国邮政', enabled: true, channels: [] },
      { id: 'MANUAL', name: '手工渠道', enabled: true, channels: [] },
    ]
  }
}

function providerName(key: string) {
  const m: Record<string, string> = { HUOMC: '货满舱', CHINA_POST: '中国邮政', MANUAL: '手工渠道' }
  return m[key] || key
}
function selectProvider(p: any) { selectedProvider.value = p }
function toggleChannel(ch: any) { ch.enabled = !ch.enabled }
function formatDate(d: string) { return d ? new Date(d).toLocaleDateString('zh-CN') : '' }
function submitProvider() {
  if (!newProvider.value.name) { ElMessage.warning('请填写服务商名称'); return }
  providers.value.push({ id: Date.now(), name: newProvider.value.name, enabled: true, channels: [] })
  showAddProvider.value = false
  ElMessage.success('服务商已添加')
}

onMounted(loadList)
</script>
