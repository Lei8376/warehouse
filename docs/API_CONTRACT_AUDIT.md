# API 数据契约审计报告
> 内部系统 vs 货满舱（维斯特诺）OMS 接口
> 审计日期：2026-04-07

---

## 一、接口比对总览

| 维度 | 内部系统当前状态 | 货满舱API要求 | 差距等级 |
|------|----------------|--------------|---------|
| 收件人必填字段 | ✅ 已覆盖（姓名/国家/地址/电话） | ConsigneeName + CountryCode + Address1 + Telephone 为强制必填 | ✅ 对齐 |
| 商品英文品名 | ✅ `cargoNameEn`（@NotBlank） | `BoxInvoiceList.EnName`（必填） | ✅ 对齐 |
| 商品单重（KG） | ⚠️ `carogoWeight`（克，Integer） | `BoxInvoiceList.GrossWeight`（KG，Decimal 13,3，**必填**） | ⚠️ 单位不一致，需换算 |
| 申报单价 | ✅ `cargoValue`（单价）+ `cost`（申报价值） | `UnitPrice`（必填）+ `DeclaredUnitPrice`（必填）+ `ToTalPrice`（必填） | ⚠️ `ToTalPrice` 未在 DTO 强制计算 |
| 申报总价 | ❌ 未在 DTO 中独立字段 | `BoxInvoiceList.ToTalPrice`（**必填**，= 单价 × 数量） | ❌ 缺失，需补充 |
| HsCode | ✅ `cargoSerial`（HS税号） | `BoxInvoiceList.HsCode`（非必填） | ✅ 已有，字段名映射即可 |
| 是否带电（isBattery） | ⚠️ `batteryFlag`（Integer，在 Parcel 实体） | `BoxInvoiceList.IsBattery`（Boolean，**在商品明细行**） | ⚠️ 粒度不一致：当前为包裹级，API 要求商品行级 |
| 是否带磁（isMagnet） | ❌ 系统中不存在此字段 | `BoxInvoiceList.IsMagnet`（Boolean） | ❌ 完全缺失 |
| 是否液体（isLiquid） | ❌ 系统中不存在此字段 | `BoxInvoiceList.IsLiquid`（Boolean） | ❌ 完全缺失 |
| 是否粉末（isPowder） | ❌ 系统中不存在此字段 | `BoxInvoiceList.IsPowder`（Boolean） | ❌ 完全缺失 |
| 箱号（BoxNo） | ❌ DTO 中无独立箱号概念 | `BoxInvoiceList.BoxNo`（String 50，**必填**） | ❌ 缺失，需系统自动生成 |
| 箱体尺寸（L/W/H） | ✅ `PackOrder` 中有 `lengthCm/widthCm/heightCm` | `BoxInvoiceList.Length/Width/Height`（CM，非必填） | ⚠️ 字段在订单层不在商品明细层 |
| 费用明细拆分 | ❌ `WeighResultVO` 仅含运费合计 | 费用试算返回：运费 + 燃油附加费 + 其他费（独立字段） | ❌ 回调数据截断风险 |
| `FinanceLedger` 费用字段 | ❌ 仅 `baseFreight/agentProfit/valueAddedFee` | 货满舱返回 `freightAmount` + `otherFee[]` 数组 | ❌ 对账数据会丢失附加费分项 |
| `AssignShipmentRequest.internationalNo` | ⚠️ `@NotBlank` 强制必填 | 货满舱自动返回运单号，不需要手工填写 | ⚠️ 当渠道为 HUOMC 时应设为可选 |

---

## 二、字段差距详细说明

### 2.1 `ParcelItemDTO` —— 必须新增 4 个字段

| 字段名 | 类型 | 货满舱对应字段 | 说明 |
|--------|------|--------------|------|
| `isMagnet` | Boolean | `IsMagnet` | 是否带磁，影响航空运输许可 |
| `isLiquid` | Boolean | `IsLiquid` | 是否液体，影响危险品分类 |
| `isPowder` | Boolean | `IsPowder` | 是否粉末，影响危险品分类 |
| `totalPrice` | BigDecimal | `ToTalPrice`（必填） | 申报总价 = `cargoValue × cargoQuantity` |

**`batteryFlag` 迁移**：需从包裹级（`ParcelForecastDTO`）下移至商品行级（`ParcelItemDTO`），变更类型 `Integer→Boolean`。

---

### 2.2 `ParcelItem` 实体 —— 同步新增字段

| 字段名 | DB 列名 | 类型 | 说明 |
|--------|---------|------|------|
| `isBattery` | `is_battery` | tinyint(1) | 商品行级带电标识（替换包裹级 `battery_flag`） |
| `isMagnet` | `is_magnet` | tinyint(1) | 带磁标识 |
| `isLiquid` | `is_liquid` | tinyint(1) | 液体标识 |
| `isPowder` | `is_powder` | tinyint(1) | 粉末标识 |
| `totalPrice` | `total_price` | decimal(12,2) | 申报总价（= 单价 × 数量） |
| `boxNo` | `box_no` | varchar(50) | 发货箱号（发货时自动赋值：orderNo + 序号） |

---

### 2.3 `WeighResultVO` 和 `FinanceLedger` —— 费用明细拆分

**货满舱费用试算响应（`TrialChargeWeight`）返回结构：**
```json
{
  "freightAmount": 300,
  "freightCurrencyCode": "CNY",
  "otherFee": [
    { "feeKindName": "燃油附加费", "amount": 9, "currencyCode": "CNY" },
    { "feeKindName": "偏远附加费", "amount": 15, "currencyCode": "CNY" }
  ],
  "totalAmount": 324,
  "chargeValue": 15,
  "chargeUnit": "KG"
}
```

**当前 `FinanceLedger` 缺失字段：**

| 需新增字段 | DB 列名 | 类型 | 说明 |
|-----------|---------|------|------|
| `fuelSurcharge` | `fuel_surcharge` | decimal(10,2) | 燃油附加费 |
| `remoteSurcharge` | `remote_surcharge` | decimal(10,2) | 偏远地区附加费 |
| `otherFeeDetail` | `other_fee_detail` | text | 其他附加费 JSON 快照（防止字段遗漏） |
| `providerWaybillNo` | `provider_waybill_no` | varchar(100) | 货满舱运单号（对账用） |
| `chargeWeight` | `charge_weight` | decimal(8,3) | 供应商计费重量（KG） |

---

### 2.4 `AssignShipmentRequest` —— `internationalNo` 改为可选

当 `LogisticsChannel.providerType = HUOMC` 时，运单号由货满舱自动返回，无需手工输入。需将 `@NotBlank` 改为条件校验。

---

## 三、前端页面需新增的输入组件

### 3.1 包裹预报 —— 商品明细步骤（Step 3）新增字段

| 字段 | 控件类型 | 说明 |
|------|---------|------|
| 是否带磁（isMagnet） | Switch 开关 | 默认关 |
| 是否液体（isLiquid） | Switch 开关 | 默认关 |
| 是否粉末（isPowder） | Switch 开关 | 默认关 |
| 是否带电（isBattery） | Switch 开关 | 从包裹级移至每行商品（默认关） |
| 申报总价（totalPrice） | 数字输入框 | 可自动计算：单价 × 数量，允许手动覆盖 |

### 3.2 WMS 发货 —— 分配运单界面

| 修改项 | 当前状态 | 修改后 |
|--------|---------|--------|
| 国际运单号输入框 | 强制必填 | 当渠道为 HUOMC 时隐藏（自动获取），MANUAL 时保持必填 |
| 费用明细展示 | 仅显示总金额 | 新增燃油费、偏远费等分项展示 |
| 面单操作 | 无 | 新增「打印面单」按钮，点击打开货满舱返回的 PDF URL |

---

## 四、需执行的代码修改清单

### 后端（按优先级排序）

| 优先级 | 文件 | 操作 |
|--------|------|------|
| 🔴 P0 | `ParcelItemDTO.java` | 新增 `isMagnet/isLiquid/isPowder/totalPrice`，`batteryFlag` 改 `isBattery` |
| 🔴 P0 | `ParcelItem.java` | 同步实体字段 |
| 🔴 P0 | `HuoMcOrderRequest.BoxInvoice` | 确认 `grossWeight` 单位为 KG（当前系统克→KG 换算逻辑已在 `HuoMcLogisticsProvider` 中，需验证） |
| 🟡 P1 | `AssignShipmentRequest.java` | `internationalNo` 去掉 `@NotBlank`，改为 `@Schema(description="MANUAL渠道必填，HUOMC自动获取")` |
| 🟡 P1 | `FinanceLedger.java` | 新增 `fuelSurcharge/remoteSurcharge/otherFeeDetail/providerWaybillNo/chargeWeight` |
| 🟡 P1 | `WeighResultVO.java` | 新增 `fuelSurcharge/remoteSurcharge/otherFeeDetail` |
| 🟢 P2 | V4 数据库迁移脚本 | `parcel_item` 表新增字段，`finance_ledger` 表新增字段 |

### 前端（按优先级排序）

| 优先级 | 页面/组件 | 操作 |
|--------|----------|------|
| 🔴 P0 | `ParcelListView.vue` Step 3 | 商品明细每行新增 4 个 Switch（带电/带磁/液体/粉末）+ 申报总价自动计算 |
| 🔴 P0 | `ParcelListView.vue` Step 3 | 将「带电」从 Step 1 移至 Step 3 每行商品 |
| 🟡 P1 | WMS 发货页面 | 运单号输入框按渠道类型条件显示/隐藏 |
| 🟡 P1 | WMS 发货页面 | 新增「打印面单」按钮 |
| 🟢 P2 | WMS 称重结果展示 | 费用分项展示（燃油费、偏远费） |

---

## 五、货满舱接口字段映射表（最终版）

### 创建运单 `CreateOrder` 字段映射

| 货满舱字段 | 内部系统来源 | 状态 |
|-----------|------------|------|
| `ProductCode` | `LogisticsChannel.huomcProductCode` | ✅ |
| `ShipperHawbCode` | `PackOrder.orderNo` | ✅ |
| `ConsigneeInfo.ConsigneeName` | `Parcel.receiverName` | ✅ |
| `ConsigneeInfo.ConsigneeCountryCode` | `Parcel.receiverNation` | ✅ |
| `ConsigneeInfo.ConsigneeAddress1` | `Parcel.receiverAddress` | ✅ |
| `ConsigneeInfo.ConsigneeTelephone` | `Parcel.receiverMobile` | ✅ |
| `ConsigneeInfo.ConsigneePostCode` | `Parcel.receiverPostCode` | ✅ |
| `ConsigneeInfo.ConsigneeProvince` | `Parcel.receiverProvince` | ✅ |
| `ConsigneeInfo.ConsigneeCity` | `Parcel.receiverCity` | ✅ |
| `BoxInvoiceList.BoxNo` | 自动生成：`orderNo + "-" + item.id` | ✅（已在 HuoMcLogisticsProvider） |
| `BoxInvoiceList.CnName` | `ParcelItem.cargoName` | ✅ |
| `BoxInvoiceList.EnName` | `ParcelItem.cargoNameEn` | ✅ |
| `BoxInvoiceList.GrossWeight` | `ParcelItem.carogoWeight / 1000.0` | ✅（单位换算已实现） |
| `BoxInvoiceList.Quantity` | `ParcelItem.cargoQuantity` | ✅ |
| `BoxInvoiceList.UnitPrice` | `ParcelItem.cargoValue` | ✅ |
| `BoxInvoiceList.DeclaredUnitPrice` | `ParcelItem.cost` | ✅ |
| `BoxInvoiceList.ToTalPrice` | **❌ 未在 DTO 独立字段** | ❌ 需新增 `totalPrice` |
| `BoxInvoiceList.HsCode` | `ParcelItem.cargoSerial` | ✅（字段名映射） |
| `BoxInvoiceList.IsBattery` | **⚠️ 当前在 Parcel 包裹级** | ⚠️ 需下移至商品行 |
| `BoxInvoiceList.IsMagnet` | **❌ 不存在** | ❌ 需新增 |
| `BoxInvoiceList.IsLiquid` | **❌ 不存在** | ❌ 需新增 |
| `BoxInvoiceList.IsPowder` | **❌ 不存在** | ❌ 需新增 |
| `ShipperInfo.ShipperName` | `LogisticsChannel.huomcShipperName` | ✅ |
| `ShipperInfo.ShipperCountryCode` | 固定值 `"CN"` | ✅ |

**结论：7 个字段存在缺口，其中 4 个为安检物理属性，1 个为必填计算字段。**

---

## 六、签名头字段说明（已验证）

文档中实际请求头字段名为（注意大小写）：

| 文档字段名 | 当前代码实现 | 状态 |
|-----------|------------|------|
| `TokenID` | `headers.set("TokenID", ...)` | ✅ |
| `Timestamp` | `headers.set("Timestamp", ...)` | ✅ |
| `Sign` | `headers.set("Sign", ...)` | ✅ |

> 注意：文档错误码表中提到 `HMC-TokenID`、`HMC-Sign`、`HMC-Timestamp`，但实际示例和 Pre 代码块中使用的是不带 `HMC-` 前缀的版本。**建议联调时优先以实际测试结果为准**，若 401 返回 4002/4003/4004 错误码，尝试改为 `HMC-TokenID`、`HMC-Timestamp`、`HMC-Sign`。
