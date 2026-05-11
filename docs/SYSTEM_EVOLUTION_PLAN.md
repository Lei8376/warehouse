# 系统完备性评估与演进规划

> 基于 TMS 功能文档对比 + 当前系统架构审计
> 日期：2026-04-07

---

## 一、当前系统能力诚实评估

### 1.1 已有模块（16 张表 / 69 个 Java 文件）

| 模块 | 已实现内容 | 完备度 |
|------|-----------|--------|
| 认证 auth | 注册/登录/JWT/权限控制 | ✅ 完整 |
| 用户 user | 用户信息管理 | ✅ 完整 |
| 包裹 parcel | 预报、入库、状态流转、商品明细 | ✅ 完整 |
| 地址 address | 收件人地址簿 CRUD | ✅ 完整 |
| 渠道 channel | 渠道配置、阶梯计费、货代加价 | ✅ 完整 |
| 订单 order | 合包订单、计费快照、支付状态 | ✅ 完整 |
| WMS | 扫码入库、称重计费、分配发货 | ✅ 核心完整 |
| 发货 shipment | 运单号、面单存储、轨迹URL | ⚠️ 轨迹查询未实现 |
| 财务 finance | 分账账本、提现申请、支付流水 | ⚠️ AP端缺失（无服务商账单） |
| 货代 agent | 货代机构、加价规则 | ✅ 完整 |
| 集成 integration | 货满舱/中邮 API 封装 | ✅ 完整 |

### 1.2 当前系统的本质定性

**当前系统是一个正向无错工作流（Happy Path）的 MVP。**

它只能处理：预报 → 入库 → 称重 → 发货 → 收款 这一条"一切正常"的主链路。

以下是客观存在的三类系统性风险（非假设，而是集运业务的日常）：

| 风险类别 | 具体场景 | 当前系统的处理能力 |
|---------|---------|-----------------|
| 逆向物流 | 破损件、违禁品、客户拒收 | ❌ 无状态机，无处理流程 |
| 财务对账 | 货满舱实际收费 ≠ 系统预估 | ❌ 无服务商账单核对 |
| 基础数据 | HS 编码验证、偏远邮编拦截 | ❌ 无字典库，依赖人工 |

---

## 二、TMS vs 当前系统：逐模块差距分析

### 2.1 操作模块

| TMS 功能 | 当前系统 | 差距等级 | 说明 |
|---------|---------|---------|------|
| 运单全生命周期管理 | ✅ 有 | — | 基本覆盖 |
| **客户问题件处理** | ❌ 无 | 🔴 高风险 | 异常件无法走标准流程 |
| **服务商索赔管理** | ❌ 无 | 🟡 中风险 | 丢件/破损无理赔记录 |
| 运单轨迹查询 | ⚠️ 仅URL | 🟡 中风险 | 未调用货满舱轨迹接口 |
| **客户税号审核** | ❌ 无 | 🟡 中风险 | VAT/EORI 合规性无校验 |

### 2.2 销售/定价模块

| TMS 功能 | 当前系统 | 差距等级 | 说明 |
|---------|---------|---------|------|
| **运费试算（客户侧）** | ❌ 无用户端 | 🔴 核心缺失 | 用户无法预知运费，体验差 |
| **偏远地区查询** | ❌ 无 | 🟡 中风险 | 偏远附加费无法前置告知 |
| **应付费用试算（AP侧）** | ❌ 无 | 🔴 核心缺失 | 无法评估每笔订单利润 |
| **HS 税率查询** | ❌ 无 | 🟡 中风险 | 报关合规无支撑 |
| 多币种汇率 | ❌ 无 | 🟢 低优先 | 当前仅 USD |

### 2.3 财务模块

| TMS 功能 | 当前系统 | 差距等级 | 说明 |
|---------|---------|---------|------|
| 收款记录 | ✅ payment_record | — | 已覆盖 |
| **付款记录（向服务商）** | ❌ 无 | 🔴 高风险 | AP 端完全空白 |
| **运单费用审核** | ❌ 无 | 🔴 高风险 | 无法审核计费正确性 |
| **客户账单** | ❌ 无 | 🟡 中风险 | 无周期性账单生成 |
| 客户余额 | ⚠️ 仅提现申请 | 🟡 中风险 | 无余额账户概念 |
| **服务商对账单** | ❌ 无 | 🔴 高风险 | 货满舱账单无核对机制 |

### 2.4 设置/基础数据模块

| TMS 功能 | 当前系统 | 差距等级 | 说明 |
|---------|---------|---------|------|
| 服务商管理 | ✅ logistics_channel | — | 已覆盖基础 |
| **费用类型字典** | ❌ 无 | 🟡 中风险 | 附加费分类无标准化 |
| **问题件类型字典** | ❌ 无 | 🟡 中风险 | 依赖 remark 文本 |
| **轨迹类型字典** | ❌ 无 | 🟢 低优先 | 轨迹状态无标准化 |
| **FBA 仓库字典** | ❌ 无 | 🟢 低优先 | FBA 发货无支撑 |
| 汇率管理 | ❌ 无 | 🟢 低优先 | 暂不处理多币种 |
| **系统配置（规则引擎）** | ❌ 无 | 🟡 中风险 | 体积系数等硬编码 |

---

## 三、演进路径规划（按风险权重排序）

### Phase 2A：堵住资金漏洞（3 个新模块，2周）

#### 模块一：服务商对账引擎 `provider-bill`

**解决的问题**：货满舱/中邮实际收费 ≠ 系统预估，差额无处记录。

新建表：
```sql
-- 服务商账单表（货满舱定期发来的账单导入）
CREATE TABLE provider_bill (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    provider_type    VARCHAR(32) NOT NULL COMMENT 'HUOMC/CHINA_POST',
    bill_period      VARCHAR(20) NOT NULL COMMENT '账单周期，如 2026-04',
    bill_no          VARCHAR(100) COMMENT '服务商账单号',
    total_amount     DECIMAL(12,2) NOT NULL COMMENT '服务商应收总额',
    currency_code    VARCHAR(10) DEFAULT 'CNY',
    status           TINYINT DEFAULT 0 COMMENT '0=待核对,1=已核对,2=有差异',
    reconcile_time   DATETIME,
    created_at       DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 账单明细行（对应每票运单的实际费用）
CREATE TABLE provider_bill_item (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    bill_id          BIGINT NOT NULL,
    our_order_no     VARCHAR(100) COMMENT '我方订单号',
    provider_waybill VARCHAR(100) COMMENT '服务商运单号',
    charge_weight    DECIMAL(8,3) COMMENT '计费重量 KG',
    freight_amount   DECIMAL(10,2) COMMENT '运费',
    fuel_surcharge   DECIMAL(10,2) DEFAULT 0 COMMENT '燃油附加费',
    remote_surcharge DECIMAL(10,2) DEFAULT 0 COMMENT '偏远附加费',
    other_fee        DECIMAL(10,2) DEFAULT 0 COMMENT '其他费用',
    total_amount     DECIMAL(10,2) COMMENT '合计',
    system_amount    DECIMAL(10,2) COMMENT '系统预估金额',
    diff_amount      DECIMAL(10,2) COMMENT '差额（正=服务商多收）',
    diff_reason      VARCHAR(200) COMMENT '差异原因备注',
    status           TINYINT DEFAULT 0 COMMENT '0=待核对,1=已核对'
);
```

后端 API：
- `POST /admin/provider-bill/import` — 导入服务商账单（Excel/CSV）
- `GET  /admin/provider-bill/list` — 账单列表
- `POST /admin/provider-bill/{id}/reconcile` — 触发自动核对
- `GET  /admin/provider-bill/{id}/diff` — 查看差异明细

---

#### 模块二：异常件状态机 `abnormal`

**解决的问题**：破损/违禁/拒收件占用货架，系统无法驱动出库。

在 `parcel` 表扩展异常处理状态，新增工单：
```sql
CREATE TABLE abnormal_ticket (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    parcel_id        BIGINT NOT NULL,
    ticket_no        VARCHAR(50) UNIQUE NOT NULL COMMENT '问题件单号 AB+时间戳',
    abnormal_type    VARCHAR(50) NOT NULL COMMENT '问题类型（见字典表）',
    description      TEXT COMMENT '问题描述',
    status           TINYINT DEFAULT 0 COMMENT '0=待处理,1=客户确认中,2=已处理,3=已退件',
    handler_id       BIGINT COMMENT '处理人',
    customer_action  VARCHAR(20) COMMENT 'RESEND=重发,ABANDON=放弃,RETURN=退回',
    resolution       TEXT COMMENT '处理结果',
    resolved_at      DATETIME,
    created_at       DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
```

状态机流转：
```
包裹状态: PENDING_IN → ABNORMAL（扫码时标记）
                              ↓
                      创建 abnormal_ticket
                              ↓
              ┌───────────────┼──────────────┐
          客户确认重发     客户放弃处理    客户要求退回
              ↓                ↓              ↓
         重新预报           释放货架        退件出库
         新包裹             标记销单        生成退件运单
```

后端 API：
- `POST /admin/abnormal/create` — 创建问题件工单
- `GET  /admin/abnormal/list` — 工单列表（支持状态筛选）
- `POST /admin/abnormal/{id}/resolve` — 处理工单（指定 customerAction）
- `GET  /user/abnormal/my` — 用户查看自己的问题件

---

#### 模块三：运费试算（用户端）

**解决的问题**：用户预报前不知道运费，无法做决策。

后端复用货满舱 `TrialChargeWeight` 接口：
- `POST /user/freight/trial` — 运费试算

请求体：
```json
{
  "countryCode": "US",
  "province": "California",
  "city": "Los Angeles",
  "postCode": "90001",
  "weightKg": 1.5,
  "lengthCm": 20,
  "widthCm": 15,
  "heightCm": 10,
  "hasBattery": false
}
```

响应：各渠道报价列表（productName/totalAmount/aging/formula）

---

### Phase 2B：提升运营效率（2 个新模块，2周）

#### 模块四：基础数据字典 `dict`

**解决的问题**：异常类型、轨迹状态、费用类型全部硬编码，无法运营配置。

```sql
CREATE TABLE sys_dict (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    dict_type   VARCHAR(50) NOT NULL COMMENT '字典类型：ABNORMAL_TYPE/TRACK_STATUS/FEE_TYPE',
    dict_code   VARCHAR(50) NOT NULL COMMENT '字典代码',
    dict_name   VARCHAR(100) NOT NULL COMMENT '中文名称',
    dict_name_en VARCHAR(100) COMMENT '英文名称',
    sort_order  INT DEFAULT 0,
    is_system   TINYINT DEFAULT 0 COMMENT '系统内置不可删除',
    remark      VARCHAR(200),
    deleted     TINYINT DEFAULT 0,
    UNIQUE KEY uk_type_code (dict_type, dict_code)
);
```

初始化数据：
- `ABNORMAL_TYPE`：重量不符/违禁品/破损/客户暂扣/地址有误
- `TRACK_STATUS`：待发运/运输中/清关中/清关完成/已签收/异常
- `FEE_TYPE`：运费/燃油附加费/偏远附加费/报关费/关税/操作费

API：
- `GET /admin/dict/{type}` — 获取某类型字典

---

#### 模块五：物流轨迹主动查询

**解决的问题**：货满舱支持轨迹查询，但当前系统没有调用，用户只能看到一个 URL。

后端定时任务（每6小时）+ 主动查询接口：
- `GET  /user/shipment/{orderId}/tracking` — 查询轨迹（调用货满舱 QueryOrderTracking）
- `POST /admin/shipment/sync-tracking` — 批量同步轨迹

新增 `shipment_track` 表：
```sql
CREATE TABLE shipment_track (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id     BIGINT NOT NULL,
    track_time   DATETIME NOT NULL,
    track_area   VARCHAR(200) COMMENT '当前地点',
    track_content VARCHAR(500) COMMENT '轨迹描述',
    track_status VARCHAR(50) COMMENT '轨迹状态码',
    created_at   DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_order_id (order_id)
);
```

---

### Phase 2C：按需引入（低优先级，排期灵活）

| 功能 | 优先级 | 说明 |
|------|--------|------|
| 系统配置表（替换硬编码） | 🟢 P3 | 体积系数、最大件重等可配置 |
| 汇率管理 | 🟢 P3 | 支持 USD/CNY/EUR 汇率换算 |
| 客户账单周期生成 | 🟢 P3 | 月结客户批量出账单 |
| FBA 仓库字典 | 🟢 P3 | 亚马逊 FBA 仓库代码库 |
| HS 税率查询 | 🟢 P3 | 接外部 HS 编码查询 API |
| 税号审核（VAT/EORI） | 🟢 P3 | 欧盟 VAT 合规性校验 |

---

## 四、工作量与技术路线

### 优先实施的 5 个模块

| 模块 | 后端工作量 | 前端工作量 | 数据库变更 | 总估算 |
|------|-----------|-----------|-----------|--------|
| 服务商对账引擎 | 3天 | 2天 | 2表 | **5天** |
| 异常件状态机 | 2天 | 2天 | 1表 | **4天** |
| 运费试算（用户端） | 0.5天 | 1天 | 无 | **1.5天** |
| 基础数据字典 | 1天 | 1天 | 1表 | **2天** |
| 物流轨迹查询 | 1天 | 1天 | 1表 | **2天** |
| **合计** | **7.5天** | **7天** | **5表** | **~15天** |

### 实施顺序建议

```
Week 1: 运费试算（1.5天）+ 基础数据字典（2天）+ 异常件状态机后端（2天）
Week 2: 异常件状态机前端（2天）+ 物流轨迹（2天）
Week 3: 服务商对账引擎（5天）
```

---

## 五、数据库迁移预览（下一版本 V5）

```sql
-- 新建 5 张表
CREATE TABLE abnormal_ticket ( ... );      -- 问题件工单
CREATE TABLE provider_bill ( ... );        -- 服务商账单
CREATE TABLE provider_bill_item ( ... );   -- 账单明细
CREATE TABLE shipment_track ( ... );       -- 轨迹记录
CREATE TABLE sys_dict ( ... );             -- 数据字典

-- 修改 parcel 表
ALTER TABLE parcel
    ADD COLUMN abnormal_ticket_id BIGINT NULL COMMENT '关联异常工单ID';
```

---

## 六、当前系统 vs TMS 完备度对比（最终结论）

| 维度 | TMS（成熟系统）| 当前系统 | 本次 Phase 2 后 |
|------|--------------|---------|----------------|
| 正向交易链路 | ✅ | ✅ | ✅ |
| 异常件处理 | ✅ | ❌ | ✅ |
| 服务商对账 | ✅ | ❌ | ✅ |
| 运费试算 | ✅ | ❌ | ✅ |
| 物流轨迹 | ✅ | ⚠️ | ✅ |
| 基础字典 | ✅ | ❌ | ✅ |
| 客户账单 | ✅ | ❌ | 🔜 Phase 3 |
| HS税率查询 | ✅ | ❌ | 🔜 Phase 3 |
| 多币种汇率 | ✅ | ❌ | 🔜 Phase 3 |
| 报表中心 | ✅ | ❌ | 🔜 Phase 3 |
| **完备度估算** | 100% | **35%** | **~65%** |

**结论：Phase 2（约 15 个工作日）可将系统从 MVP 演进到可承接真实业务的生产级系统。**
