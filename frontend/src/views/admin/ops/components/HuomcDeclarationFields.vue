<template>
  <div class="space-y-4">
    <p v-if="addressLocked" class="text-sm text-on-surface-variant">收件资料使用用户提交订单时确认的地址。</p>
    <div class="grid grid-cols-1 gap-3 sm:grid-cols-3">
      <label v-for="field in addressFields" :key="field.key" class="space-y-1 text-sm"
        :class="{ 'sm:col-span-3': field.key === 'address' }">
        <span>{{ field.label }} <span class="text-xs text-slate-500">【{{ field.status }}】</span></span>
        <input v-model.trim="details[field.key]" type="text" class="input-field w-full" :maxlength="field.max" :required="field.status === '必填'"
          :list="field.key.endsWith('CurrencyCode') ? 'quote-currency-suggestions' : undefined"
          :pattern="field.key.endsWith('CurrencyCode') ? '[A-Za-z]{3}' : undefined" :placeholder="field.placeholder" :readonly="addressLocked && !field.key.endsWith('CurrencyCode')" />
      </label>
    </div>
    <datalist id="quote-currency-suggestions">
      <option value="USD">美元</option>
      <option value="CNY">人民币</option>
      <option value="EUR">欧元</option>
      <option value="RUB">俄罗斯卢布</option>
    </datalist>
    <div class="flex items-center justify-between gap-3">
      <h4 class="font-semibold">成品箱内商品申报</h4>
      <el-button size="small" :disabled="details.items.length >= 200" @click="details.items.push(emptyDeclarationItem())">添加商品</el-button>
    </div>
    <p class="text-sm text-on-surface-variant">按箱内实际商品逐行申报。申报总价按数量 × 申报单价计算。</p>
    <fieldset v-for="(item, index) in details.items" :key="index" class="space-y-3 rounded-xl border p-3">
      <legend class="px-1 text-sm font-medium">商品 {{ index + 1 }}</legend>
      <div class="grid grid-cols-1 gap-3 sm:grid-cols-3">
        <label v-if="boxes.length > 1" class="text-sm">所属成品箱 <span class="text-xs text-slate-500">【必填】</span>
          <select v-model="item.boxNo" required class="input-field mt-1 w-full">
            <option value="">选择成品箱</option>
            <option v-for="box in boxes" :key="box" :value="box">{{ box }}</option>
          </select>
        </label>
        <label class="text-sm">中文品名 <span class="text-xs text-slate-500">【必填】</span>
          <input v-model.trim="item.cnName" required maxlength="100" class="input-field mt-1 w-full" />
        </label>
        <label class="text-sm">英文品名 <span class="text-xs text-slate-500">【必填】</span>
          <input v-model.trim="item.enName" required maxlength="100" class="input-field mt-1 w-full" />
        </label>
        <label v-for="field in numberFields" :key="field.key" class="text-sm">
          {{ field.label }} <span class="text-xs text-slate-500">【{{ field.required ? '必填' : '选填' }}】</span>
          <input v-model="item[field.key]" type="number" :required="field.required" :min="field.min" :step="field.step" class="input-field mt-1 w-full" />
        </label>
        <label class="text-sm">HS 编码 <span class="text-xs text-slate-500">【选填】</span>
          <input v-model.trim="item.hsCode" maxlength="30" class="input-field mt-1 w-full" />
        </label>
        <label class="text-sm">材质 <span class="text-xs text-slate-500">【选填】</span>
          <input v-model.trim="item.material" maxlength="150" class="input-field mt-1 w-full" />
        </label>
      </div>
      <div class="flex flex-wrap items-center gap-x-4 gap-y-2 text-sm">
        <span>商品属性 <span class="text-xs text-slate-500">【选填】</span></span>
        <label v-for="flag in flags" :key="flag.key"><input v-model="item[flag.key]" type="checkbox" class="mr-1" />{{ flag.label }}</label>
        <span v-if="item.unitPrice !== '' && Number(item.quantity) > 0" class="ml-auto">
          申报总价 {{ (Number(item.unitPrice) * Number(item.quantity)).toFixed(3) }} {{ details.invoiceCurrencyCode }}
        </span>
        <el-button v-if="details.items.length > 1" size="small" @click="details.items.splice(index, 1)">移除此行</el-button>
      </div>
    </fieldset>
  </div>
</template>

<script setup lang="ts">
import { emptyDeclarationItem, type HuomcDeclaration } from './huomcDeclaration'

defineProps<{ addressLocked?: boolean; boxes: string[] }>()
const details = defineModel<HuomcDeclaration>({ required: true })
const addressFields = [
  { key: 'receiverName', label: '收件人姓名', status: '必填', max: 100, placeholder: '' },
  { key: 'receiverPhone', label: '收件电话', status: '必填', max: 30, placeholder: '' },
  { key: 'countryCode', label: '两位国家码', status: '必填', max: 2, placeholder: '例如 US' },
  { key: 'province', label: '省 / 州', status: '按目的地填写', max: 200, placeholder: '' },
  { key: 'city', label: '城市', status: '按目的地填写', max: 200, placeholder: '' },
  { key: 'district', label: '区 / 县', status: '选填', max: 200, placeholder: '' },
  { key: 'postCode', label: '邮编', status: '按目的地填写', max: 20, placeholder: '' },
  { key: 'address', label: '详细地址', status: '必填', max: 200, placeholder: '' },
  { key: 'invoiceCurrencyCode', label: '申报币种', status: '必填', max: 3, placeholder: '例如 USD' },
  { key: 'declaredInvoiceCurrencyCode', label: '出口申报币种', status: '选填', max: 3, placeholder: '例如 CNY' },
] as const

const numberFields = [
  { key: 'quantity', required: true, label: '数量', min: '0.01', step: '0.01' },
  { key: 'unitPrice', required: true, label: '申报单价', min: '0', step: '0.001' },
  { key: 'declaredUnitPrice', required: true, label: '出口申报单价', min: '0', step: '0.001' },
  { key: 'weight', required: false, label: '商品单重（kg）', min: '0.01', step: '0.01' },
] as const

const flags = [
  { key: 'isBattery', label: '带电' },
  { key: 'isMagnet', label: '带磁' },
  { key: 'isLiquid', label: '液体' },
  { key: 'isPowder', label: '粉末' },
] as const
</script>
