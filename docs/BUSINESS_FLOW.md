# 业务流程说明文档

## 一、系统角色与权限概览

```
主管理员（ADMIN）
  ├── WMS 仓储作业：扫码入库、称重计费、发货出库
  ├── 渠道管理：物流渠道CRUD、阶梯底价配置
  ├── 货代管理：账号开通/停用
  └── 财务中心：全局收款流水、提现审批打款

货代（AGENT）
  ├── 二级定价：对各渠道设置加价规则（底价保护）
  ├── 客户视图：名下用户列表、包裹/订单明细
  └── 财务结算：利润明细、提现申请

用户（USER）
  ├── 包裹预报：录入国内快递单号
  ├── 打包下单：多包裹合并、选渠道、选增值服务
  ├── 支付：订单支付（预留微信支付）
  └── 物流追踪：包裹状态查询
```

---

## 二、核心业务流程

### 2.1 用户注册绑定流程

```
用户访问货代邀请链接（携带 agentCode）
  → 注册账号（POST /auth/register）
  → 系统验证 agentCode → 写入 user_agent_bind 表
  → 后续所有包裹/订单强关联 agent_id（不可修改）
```

**边界说明**：若用户不通过邀请链接注册，则无 agent 绑定，后续无法进行包裹预报。

---

### 2.2 包裹预报流程

```
用户填写国内快递单号 + 物品信息
  → POST /user/parcel/forecast
  → 系统写入 parcel 表，status=10（待入库）
  → agent_id 从 user_agent_bind 自动关联（不可被用户修改）
```

---

### 2.3 WMS 扫码入库流程

```
仓库员工扫描快递单号（扫码枪 → 触发键盘输入）
  → POST /admin/wms/scan-in
  → 系统查找 parcel 记录（tracking_no 唯一索引）
  → 判断是否异常件：
      异常 → 标记 is_abnormal=1，记录异常类型和备注，状态保持待入库
      正常 → 更新 status=20（已入库），记录 shelf_no 和 in_time
```

**高并发说明**：  
大促期间扫码枪并发高峰场景，TODO 标记处预留 RabbitMQ 消息队列接口。  
当前方案：依赖 `tracking_no UNIQUE` 约束 + 数据库事务保障幂等性。

---

### 2.4 用户打包下单流程

```
用户勾选已入库的包裹（status=20）
  → 选择物流渠道、增值服务
  → POST /user/order/create
  → 系统创建 pack_order（status=10 待支付）
  → 关联 pack_order_item 明细
  → 包裹状态更新为 30（待打包）
```

**预估运费**：GET /user/order/estimate  
基于申报价值粗估（称重后以实际快照为准，用户需知晓）

---

### 2.5 支付流程

```
【当前阶段：模拟支付】
POST /user/order/{orderId}/pay
  → 直接标记订单为已支付（payStatus=1，status=20）
  → 系统自动写入 finance_ledger 分账记录

【后期接入微信支付】
POST /user/order/{orderId}/pay
  → 后端调用微信统一下单 API → 返回 prepay_id
  → 前端唤起微信支付
  → 微信异步回调 POST /pay/notify
  → 验签 → 防重校验（out_trade_no UNIQUE）→ 更新订单状态
  → 写入 finance_ledger 分账账本

防双重扣款：payment_record.out_trade_no 唯一索引，回调重试时 INSERT 失败直接返回成功响应
```

---

### 2.6 称重计费快照流程（核心）

```
仓库员工称重后录入尺寸重量
  → POST /admin/wms/weigh
  → 系统计算：
      材积重量 = 长 × 宽 × 高 ÷ 材积除数
      计费重量 = MAX(实际重量, 材积重量)
  → 查找匹配的阶梯底价规则（channel_price_rule）
  → 计算底价运费 = 首重价 + CEIL((计费重-首重) / 续重单位) × 续重单价
  → 查找货代加价规则（agent_price_rule）
  → 底价保护：加价后金额不得低于底价（负加价重置为0）
  → 计算增值服务费（去外包装1元/加固3元/拍照2元）
  → 写入计费快照（base_freight / agent_markup / total_amount）
  → 快照写入后订单状态锁定为"打包中"（status=30）
  → 快照不可再次修改（业务层强制校验）
```

---

### 2.7 发货出库流程

```
仓库员工录入国际干线运单号
  → POST /admin/wms/assign-shipment
  → 写入 shipment 表
  → 更新 pack_order.status=40（已发货）
  → 更新所有关联包裹 status=50（已发货）
  → 用户可通过 tracking_url 查询物流轨迹
```

---

### 2.8 货代定价规则

```
货代登录后台 → 选择可用渠道 → 设置加价规则
  FIXED 模式：运费 = 底价 + N元（N >= 0）
  PERCENT 模式：运费 = 底价 × (1 + P)（P >= 0，如 P=0.15 表示加价15%）

底价保护（服务端强制）：
  - markup_value < 0 → 抛出 AGENT_PRICE_BELOW_FLOOR 错误
  - PERCENT 模式 > 500% → 抛出参数错误
  - 服务端计算时如结果为负 → 自动重置为 0（日志警告）
```

---

### 2.9 财务结算流程

```
支付成功 → finance_ledger 写入分账记录
  total_amount = 订单总金额
  base_freight = 平台底价（平台收入）
  agent_profit = 货代加价金额（货代利润）
  value_added_fee = 增值服务费（归平台）

货代申请提现：
  POST /agent/finance/withdraw
  → 校验余额（sum agent_profit WHERE settle_status=0）
  → 写入 withdraw_apply 表（status=0 待审批）

管理员审批：
  POST /admin/finance/withdraw/review
  → status=1（通过）或 status=2（拒绝）
  → 打款后上传凭证 → status=3（已打款）
  → 批量更新 finance_ledger.settle_status=1（已结算）
```

---

## 三、状态机总览

### 包裹状态

```
10(待入库) → [扫码入库] → 20(已入库)
20(已入库) → [用户下单] → 30(待打包)
30(待打包) → [称重打包] → 40(打包中)
40(打包中) → [发货出库] → 50(已发货)

10(待入库) → [标记异常] → 10(待入库，is_abnormal=1)
```

### 订单状态

```
10(待支付) → [用户支付] → 20(已支付)
20(已支付) → [称重打包] → 30(打包中)
30(打包中) → [发货出库] → 40(已发货)
10(待支付) → [用户取消] → 50(已取消)
```

### 提现申请状态

```
0(待审批) → [管理员通过] → 1(已通过) → [管理员打款] → 3(已打款)
0(待审批) → [管理员拒绝] → 2(已拒绝)
```
