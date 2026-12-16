# 前端页面功能规格文档（v3）

> 用于前端页面设计与联调开发（基于当前后端已实现接口）
> 覆盖：核心交易链路 + 新增 5 个增强模块（运费试算、异常件、轨迹、对账、字典）

---

## 一、文档目标

- 给前端提供可直接落地的页面设计依据（页面、字段、交互、接口）
- 明确货满舱 API 对应字段，避免联调时出现必填缺失
- 统一角色权限（`USER` / `ADMIN`）与路由边界

---

## 二、页面信息架构

### 2.1 用户端

- `包裹预报` `/user/parcel`
- `地址簿` `/user/address`
- `我的订单` `/user/order`
- `运费试算` `/user/freight-trial`（新增）
- `异常件中心` `/user/abnormal`（新增）
- `物流轨迹` `/user/tracking`（新增）

### 2.2 管理员端

- `WMS 扫码入库` `/admin/wms/scan`
- `WMS 称重计费` `/admin/wms/weigh`
- `WMS 分配发货` `/admin/wms/ship`
- `物流渠道管理` `/admin/channel`
- `异常件工单管理` `/admin/abnormal`（新增）
- `物流轨迹监控` `/admin/tracking`（新增）
- `服务商对账` `/admin/reconcile`（新增）
- `系统字典管理` `/admin/dict`（新增）

---

## 三、用户端页面规格

### 3.1 包裹预报（`/user/parcel`）

#### 页面结构

- Step1 基础信息
- Step2 收件人信息
- Step3 商品明细（多行）

#### 必须采集字段（关键）

- 收件路由：`receiverNation`、`receiverProvince`、`receiverCity`、`receiverAddress`
- 清关明细：`cargoNameEn`、`cargoSerial(HS)`
- 安检属性：`isBattery`、`isMagnet`、`isLiquid`、`isPowder`
- 申报金额：`cargoValue` + `totalPrice`

#### 交互规则

- 商品明细支持增删行
- `totalPrice` 默认 `单价 × 数量` 自动算，允许手改
- 勾选带电时展开 `batteryDescription`
- 提交前做必填校验、国家码2位大写校验

---

### 3.2 运费试算（新增，`/user/freight-trial`）

#### 页面目标

用户预报前先比较多渠道报价，减少下单后改单。

#### 输入字段

- `countryCode`（必填）
- `province`、`city`、`postCode`
- `weightKg`（必填）
- `lengthCm`、`widthCm`、`heightCm`
- `hasBattery`、`hasMagnet`、`hasLiquid`、`hasPowder`
- `productCode`（可选）

#### 接口

- `POST /common/freight/trial`

#### 输出展示

- `productCode` / `productName`
- `aging`
- `freightAmount`
- `otherFees`（燃油/偏远等）
- `totalAmount`
- `chargeValue` / `chargeUnit`
- `formula`

#### 交互建议

- 默认返回全部渠道并支持按总价排序
- 支持“去预报”按钮（携带渠道参数跳转）

---

### 3.3 异常件中心（新增，`/user/abnormal`）

#### 接口

- `GET /user/abnormal/my`
- `GET /user/abnormal/{id}`

#### 列表字段

- `ticketNo`
- `trackingNo`
- `abnormalTypeName`
- `statusName`
- `resolution`
- `createdAt`

#### 交互建议

- 状态用颜色标签区分
- 支持详情弹窗查看完整处理记录

---

### 3.4 物流轨迹（新增，`/user/tracking`）

#### 接口

- `GET /user/tracking/my/summary`
- `GET /user/tracking/{orderId}`
- `POST /user/tracking/{orderId}/sync`

#### 页面结构

- 摘要列表（每单最新1条）
- 轨迹时间线（详情）

#### 展示字段

- `orderNo`
- `internationalNo`
- `trackTime`
- `trackArea`
- `trackContent`
- `trackStatus`

---

## 四、管理员端页面规格

### 4.1 异常件工单管理（新增，`/admin/abnormal`）

#### 接口

- `POST /admin/abnormal/create`
- `POST /admin/abnormal/resolve`
- `GET /admin/abnormal/list`
- `GET /admin/abnormal/{id}`

#### 创建工单表单

- `parcelId`（必填）
- `orderNo`
- `abnormalType`（必填）
- `description`

#### 处理工单表单

- `ticketId`
- `customerAction`：`RESEND` / `ABANDON` / `RETURN`
- `resolution`

---

### 4.2 物流轨迹监控（新增，`/admin/tracking`）

#### 接口

- `GET /admin/tracking/{orderId}`
- `POST /admin/tracking/{orderId}/sync`
- `POST /admin/tracking/batch-sync`

#### 页面能力

- 按订单查看轨迹
- 单票实时同步
- 全量批量同步（需二次确认）

---

### 4.3 服务商对账（新增，`/admin/reconcile`）

#### 接口

- `POST /admin/reconcile/bill/create`
- `POST /admin/reconcile/bill/{billId}/reconcile`
- `GET /admin/reconcile/bill/list`
- `GET /admin/reconcile/bill/{billId}/items`
- `GET /admin/reconcile/bill/{billId}/result`

#### 页面模块

- 账单列表
- 新建账单
- 账单明细
- 差异报告

#### 列表字段

- `billNo`
- `providerType`
- `billPeriod`
- `totalAmount`
- `status`
- `diffAmount`
- `reconcileTime`

#### 差异报告字段

- `billTotalAmount`
- `systemTotalAmount`
- `totalDiffAmount`
- 明细：`ourOrderNo` / `providerWaybill` / `billAmount` / `systemAmount` / `diffAmount` / `diffReason`

---

### 4.4 系统字典管理（新增，`/admin/dict`）

#### 接口

- `GET /common/dict/{dictType}`
- `GET /admin/dict/types`
- `GET /admin/dict/list`
- `POST /admin/dict`
- `PUT /admin/dict/{id}`
- `DELETE /admin/dict/{id}`

#### 页面规则

- `isSystem=1` 项前端禁用删除
- 支持按字典类型筛选

---

## 五、统一状态枚举（前端常量）

### 5.1 异常工单状态

- `0` 待处理
- `1` 客户确认中
- `2` 已处理
- `3` 已退件
- `4` 已销单

### 5.2 异常处置动作

- `RESEND` 重新发货
- `ABANDON` 放弃处理
- `RETURN` 退回寄件人

### 5.3 对账状态

- `0` 待核对
- `1` 核对中
- `2` 已核对
- `3` 有差异

---

## 六、前端 API 文件拆分建议

- `src/api/parcel.ts`
- `src/api/wms.ts`
- `src/api/freight.ts`（新增）
- `src/api/abnormal.ts`（新增）
- `src/api/tracking.ts`（新增）
- `src/api/reconcile.ts`（新增）
- `src/api/dict.ts`（新增）

---

## 七、联调顺序建议

1. 运费试算 + 字典（依赖最小）
2. 异常件（依赖字典）
3. 轨迹（依赖发货订单）
4. 对账（管理员财务链路）

---

## 八、与货满舱 API 对齐说明

- 运费试算和轨迹同步均直接围绕货满舱接口语义设计
- 费用附加项使用 `otherFees` 动态渲染，不硬编码 fee type
- 轨迹状态优先展示后端返回文案，再用字典映射做兜底

## 后台列表查询

新建或调整后台列表查询时，参照「已入库」页面的工具栏。查询放在独立白底描边卡片内，主搜索框在左，按业务需要添加客户、日期或库位等筛选，右侧依次放蓝底「查询」和描边「重置」。支持回车提交，重置后回到第一页。分段切换和批量操作放在查询下方的独立工具栏。

优先复用 `AdminQueryBar.vue` 与全局 `admin-query` 样式。独立的扫码作业区保留自身布局。


### 管理端列表查询

管理端新增或调整查询时，沿用「已入库」的布局。复用 `AdminQueryBar`，把准确匹配或扫码的单号放在第一位，经插槽追加页面支持的筛选条件，最后放「查询」和「重置」。筛选输入与结果分类、批量操作分成两行。结果分类使用共享的 `admin-query-segments` 样式。

### 管理端条目列表

以「已入库」条目列表为参考。表格占满内容区，按字段用途分配列宽，单行数据的行高约为 52 像素。单号和状态优先显示，地址、备注等长文本使用单行省略号。复用 `AdminTableText`，仅当文字被截断时，通过悬停或键盘聚焦查看全文。点击记录行或单号打开右侧详情抽屉。业务操作使用独立按钮，分页放在表格底部右侧。窄屏允许表格横向滚动。
