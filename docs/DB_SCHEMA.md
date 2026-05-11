# 数据库字段说明文档

数据库：`warehouse_db`  
字符集：`utf8mb4`  
排序规则：`utf8mb4_unicode_ci`

---

## 1. sys_user — 系统用户表（三角色统一）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT AUTO_INCREMENT | 用户ID |
| username | VARCHAR(50) UNIQUE | 用户名（唯一，登录凭证） |
| password | VARCHAR(100) | BCrypt 加密密码 |
| real_name | VARCHAR(50) | 真实姓名 |
| phone | VARCHAR(20) | 手机号 |
| email | VARCHAR(100) | 邮箱 |
| role | VARCHAR(20) | 角色：USER / AGENT / ADMIN |
| status | TINYINT | 状态：1=正常, 0=禁用 |
| avatar | VARCHAR(500) | 头像URL |
| last_login_time | DATETIME | 最后登录时间 |
| last_login_ip | VARCHAR(50) | 最后登录IP |
| created_at | DATETIME | 创建时间 |
| updated_at | DATETIME | 更新时间 |
| deleted | TINYINT | 逻辑删除：0=正常, 1=已删除 |

---

## 2. agent — 货代机构表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 货代ID |
| user_id | BIGINT UNIQUE | 关联 sys_user.id |
| company_name | VARCHAR(100) | 公司/店铺名称 |
| contact_name | VARCHAR(50) | 联系人 |
| contact_phone | VARCHAR(20) | 联系电话 |
| invite_code | VARCHAR(32) UNIQUE | 专属邀请码（用于用户绑定） |
| settlement_rate | DECIMAL(5,4) | 结算费率（预留，默认1.0） |
| deposit | DECIMAL(12,2) | 保证金余额 |
| status | TINYINT | 1=正常, 0=停用 |

---

## 3. user_agent_bind — 用户货代绑定关系（不可修改）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | ID |
| user_id | BIGINT UNIQUE | 用户ID（一用户只能绑一个货代） |
| agent_id | BIGINT | 货代ID |
| bind_time | DATETIME | 绑定时间 |

> **设计说明**：`user_id` 设置唯一索引，业务层禁止修改绑定关系，确保数据一致性。

---

## 4. logistics_channel — 物流渠道表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 渠道ID |
| name | VARCHAR(100) | 渠道名称，如"标准航空小包" |
| code | VARCHAR(50) UNIQUE | 渠道代码，如"AIR_STANDARD" |
| volume_divisor | INT | 材积除数（cm³/kg），常用5000/6000 |
| description | VARCHAR(500) | 渠道说明 |
| status | TINYINT | 1=启用, 0=停用 |
| sort_order | INT | 排序权重（升序） |

---

## 5. channel_price_rule — 渠道阶梯底价表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | ID |
| channel_id | BIGINT | 渠道ID |
| min_weight | DECIMAL(8,3) | 重量区间起（kg，含） |
| max_weight | DECIMAL(8,3) | 重量区间止（kg，不含，NULL=无上限） |
| first_weight | DECIMAL(8,3) | 首重计费（kg） |
| first_price | DECIMAL(10,2) | 首重价格（元） |
| additional_weight | DECIMAL(8,3) | 续重单位（kg） |
| additional_price | DECIMAL(10,2) | 续重单价（元/续重单位） |

> **计费公式**：`运费 = first_price + CEILING((billing_weight - first_weight) / additional_weight) * additional_price`

---

## 6. agent_price_rule — 货代二级加价规则表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | ID |
| agent_id | BIGINT | 货代ID |
| channel_id | BIGINT | 渠道ID |
| markup_type | VARCHAR(20) | FIXED=固定金额, PERCENT=百分比 |
| markup_value | DECIMAL(10,4) | 加价值（FIXED单位元；PERCENT如0.15=15%） |

> **底价保护**：`markup_value` 不能为负数，系统强制校验。

**唯一索引**：`(agent_id, channel_id)` — 每个货代对每个渠道只有一条规则。

---

## 7. parcel — 包裹主表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 包裹ID |
| user_id | BIGINT | 归属用户 |
| agent_id | BIGINT | 货代ID（**强关联，不可篡改**） |
| tracking_no | VARCHAR(64) UNIQUE | 国内快递单号 |
| carrier | VARCHAR(50) | 国内快递公司 |
| goods_name | VARCHAR(255) | 物品名称 |
| declared_value | DECIMAL(10,2) | 申报价值（元） |
| quantity | INT | 件数 |
| shelf_no | VARCHAR(32) | 货架位编号 |
| status | TINYINT | 10=待入库, 20=已入库, 30=待打包, 40=打包中, 50=已发货 |
| in_time | DATETIME | 入库时间 |
| in_operator | BIGINT | 入库操作员ID |
| is_abnormal | TINYINT | 0=正常, 1=异常 |
| abnormal_type | VARCHAR(50) | PROHIBITED/UNCLAIMED/OTHER |
| abnormal_remark | VARCHAR(500) | 异常说明 |
| photo_urls | TEXT | 包裹照片URL列表（JSON数组） |
| weight_video | VARCHAR(500) | 称重视频URL |

---

## 8. pack_order — 打包订单表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 订单ID |
| order_no | VARCHAR(32) UNIQUE | 订单号（WH + yyyyMMddHHmmss + 6位随机） |
| user_id / agent_id / channel_id | BIGINT | 关联ID |
| svc_remove_package | TINYINT | 增值：去外包装 |
| svc_reinforce | TINYINT | 增值：加固 |
| svc_photo | TINYINT | 增值：拍照 |
| actual_weight | DECIMAL(8,3) | 实际重量（kg） |
| volume_weight | DECIMAL(8,3) | 材积重量（kg） |
| billing_weight | DECIMAL(8,3) | 计费重量（取实重/材积重较大值） |
| length_cm / width_cm / height_cm | DECIMAL(8,2) | 尺寸（cm） |
| base_freight | DECIMAL(10,2) | 平台底价运费（**快照，写入后锁定**） |
| agent_markup | DECIMAL(10,2) | 货代加价（**快照**） |
| total_freight | DECIMAL(10,2) | base_freight + agent_markup |
| value_added_fee | DECIMAL(10,2) | 增值服务费 |
| total_amount | DECIMAL(10,2) | 订单总金额 |
| status | TINYINT | 10=待支付, 20=已支付, 30=打包中, 40=已发货, 50=取消 |
| pay_status | TINYINT | 0=未支付, 1=已支付, 2=已退款 |

---

## 9. pack_order_item — 订单包裹明细

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | ID |
| order_id | BIGINT | 订单ID |
| parcel_id | BIGINT | 包裹ID |

---

## 10. shipment — 发货出库记录

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 记录ID |
| order_id | BIGINT UNIQUE | 订单ID（一订单一条发货记录） |
| international_no | VARCHAR(100) | 国际干线运单号 |
| carrier | VARCHAR(100) | 承运商 |
| ship_time | DATETIME | 发货时间 |
| estimated_arrival | DATE | 预计到达日期 |
| tracking_url | VARCHAR(500) | 物流轨迹查询URL |
| label_url | VARCHAR(500) | 面单文件URL |
| customs_doc_url | VARCHAR(500) | 报关文件URL |
| status | TINYINT | 1=已发货, 2=运输中, 3=已到达, 4=异常 |

---

## 11. payment_record — 支付流水表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | ID |
| order_id | BIGINT | 订单ID |
| user_id | BIGINT | 用户ID |
| pay_channel | VARCHAR(20) | 支付渠道（WECHAT） |
| out_trade_no | VARCHAR(64) **UNIQUE** | 商户订单号（**防重复支付核心约束**） |
| transaction_id | VARCHAR(100) | 微信支付流水号 |
| amount | DECIMAL(10,2) | 支付金额 |
| status | TINYINT | 0=待支付, 1=成功, 2=失败, 3=已退款 |
| prepay_id | VARCHAR(100) | 微信预支付ID（预留） |
| openid | VARCHAR(100) | 用户微信OpenID（预留） |

> **防双重扣款**：`out_trade_no` 唯一索引 + 数据库事务，确保微信异步回调重试时幂等。

---

## 12. finance_ledger — 财务分账账本

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | ID |
| order_id | BIGINT UNIQUE | 订单ID |
| user_id / agent_id | BIGINT | 关联ID |
| total_amount | DECIMAL(10,2) | 订单总金额 |
| base_freight | DECIMAL(10,2) | 平台底价（平台收入） |
| agent_profit | DECIMAL(10,2) | 货代利润（加价金额） |
| value_added_fee | DECIMAL(10,2) | 增值服务费（归平台） |
| settle_status | TINYINT | 0=待结算, 1=已结算 |
| settle_time | DATETIME | 结算时间 |

---

## 13. withdraw_apply — 提现申请表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 申请ID |
| agent_id | BIGINT | 货代ID |
| amount | DECIMAL(12,2) | 申请提现金额 |
| bank_name / bank_account / bank_holder | VARCHAR | 收款信息 |
| status | TINYINT | 0=待审批, 1=已通过, 2=已拒绝, 3=已打款 |
| review_remark | VARCHAR(500) | 审批备注 |
| remit_proof | VARCHAR(500) | 打款凭证URL |
| remit_time | DATETIME | 打款时间 |

---

## 14. operation_log — 操作日志表（审计追踪）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | ID |
| user_id | BIGINT | 操作用户ID |
| module | VARCHAR(50) | 模块（PARCEL/ORDER/WMS等） |
| action | VARCHAR(100) | 操作描述 |
| target_id | BIGINT | 操作对象ID |
| detail | TEXT | 操作详情（JSON格式） |
| ip | VARCHAR(50) | 操作IP |
| created_at | DATETIME | 操作时间 |
