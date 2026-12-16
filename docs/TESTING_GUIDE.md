# 集运平台测试指南

> **当前状态**：数据库 V2/V3 迁移已完成，后端编译通过，可以启动测试。

---

## 一、启动服务

### 1.1 启动后端

```bash
# 终止占用 8080 端口的进程（如有）
lsof -ti:8080 | xargs kill -9

# 在 IDEA 中运行 WarehouseApplication
# 或命令行：
cd /Users/sl8376/warehouse/backend
mvn spring-boot:run
```

启动成功标志：
```
Started WarehouseApplication in X.XXX seconds
Tomcat started on port(s): 8080
```

### 1.2 启动前端

```bash
cd /Users/sl8376/warehouse/frontend
npm install   # 首次运行需要
npm run dev
```

启动成功后访问：`http://localhost:5173`

---

## 二、接口文档（Swagger）

后端启动后，打开浏览器访问：

```
http://localhost:8080/api/doc.html
```

这是 Knife4j 接口文档页面，可以在线测试所有后端 API。

---

## 三、测试账号

| 角色 | 用户名 | 密码 | 说明 |
|------|--------|------|------|
| 管理员 | admin | admin123 | WMS 后台全权限 |
| 普通用户 | 自行注册 | 自定 | 用户端功能 |
| 货代 | 需管理员创建 | - | 货代端功能 |

> 注册地址：前端 `/register` 或接口 `POST /api/auth/register`

---

## 四、后端接口测试（Swagger）

打开 `http://localhost:8080/api/doc.html`，按以下顺序测试：

### Step 1：注册 + 登录

```
POST /api/auth/register
{
  "username": "testuser",
  "password": "test123456",
  "email": "test@test.com",
  "realName": "测试用户"
}

POST /api/auth/login
{
  "username": "testuser",
  "password": "test123456"
}
```

登录后复制返回的 `token`，点击 Swagger 右上角 **Authorize**，填入：
```
Bearer <你的token>
```

### Step 2：预报包裹

```
POST /api/user/parcel/forecast
{
  "trackingNo": "SF1234567890",
  "carrier": "顺丰",
  "goodsName": "电子产品",
  "declaredValue": 50.00,
  "quantity": 1,
  "receiverName": "John Smith",
  "receiverNation": "US",
  "receiverProvince": "California",
  "receiverCity": "Los Angeles",
  "receiverAddress": "123 Main St",
  "receiverPostCode": "90001",
  "receiverMobile": "13800000000",
  "items": [
    {
      "cargoName": "手机壳",
      "cargoNameEn": "Phone Case",
      "cargoQuantity": 1,
      "cargoValue": 50.00,
      "cargoCurrency": "USD"
    }
  ]
}
```

### Step 3：管理员 WMS 操作

先用 admin 账号登录获取 token，然后：

```
# 扫码入库
POST /api/wms/scan-in
{
  "trackingNo": "SF1234567890",
  "shelfNo": "A-01"
}

# 查看待入库包裹列表
GET /api/wms/parcel/list?status=0
```

### Step 4：测试货满舱渠道（需要真实 API 密钥）

先确认 `application.yml` 中配置正确：
```yaml
huomc:
  token-id: 745
  access-token: ${WAREHOUSE_HUOMC_ACCESS_TOKEN}  # 真实值放 ~/.config/warehouse/local-secrets.properties，勿写入仓库
```

然后在 Swagger 测试发货接口：
```
POST /api/wms/assign-shipment
{
  "orderId": 1,
  "carrier": "货满舱国际小包"
}
```

---

## 五、前端页面测试路径

前端启动后（`http://localhost:5173`）按顺序测试：

### 5.1 用户端测试

| 页面路径 | 功能 | 测试要点 |
|---------|------|---------|
| `/login` | 登录 | 输入账号密码，跳转成功 |
| `/register` | 注册 | 填写信息，验证注册成功 |
| `/user/parcel` | 包裹列表 | 查看已预报包裹 |
| `/user/parcel` → 点「预报包裹」 | 预报新包裹 | 三步骤表单：基础信息→收件人→商品明细 |
| `/user/address` | 地址簿 | 增删改查收件人地址，设为默认 |
| `/user/order` | 订单列表 | 查看合包订单状态 |

### 5.2 管理员端测试

| 页面路径 | 功能 | 测试要点 |
|---------|------|---------|
| `/admin/dashboard` | 仪表盘 | 数据统计展示 |
| `/admin/wms/scan` | 扫码入库 | 输入快递单号入库 |
| `/admin/wms/weigh` | 称重计费 | 输入重量，验证计费公式 |
| `/admin/wms/ship` | 分配发货 | 选渠道发货，货满舱渠道自动下单 |
| `/admin/channel` | 渠道管理 | 配置货满舱渠道（productCode 等） |

---

## 六、数据库验证

运行以下 SQL 确认迁移成功：

```sql
-- 连接命令
mysql -h 127.0.0.1 -P 3306 -u root -p092802 warehouse_db

-- 验证 V2 字段（包裹收件人快照）
SHOW COLUMNS FROM parcel LIKE 'receiver%';

-- 验证 V2 新表
SHOW CREATE TABLE parcel_item\G
SHOW CREATE TABLE receiver_address\G

-- 验证 V3 字段（货满舱渠道配置）
SHOW COLUMNS FROM logistics_channel LIKE 'huomc%';

-- 验证示例渠道已插入
SELECT id, name, code, provider_type, huomc_product_code FROM logistics_channel;

-- 验证发货表面单字段
SHOW COLUMNS FROM shipment LIKE 'label%';
```

---

## 七、货满舱接口联调

### 7.1 验证签名是否正确

在 Java 测试类中运行：
```java
long timestamp = 1577808000L;
String accessToken = "AAbbcc123456";
String sign = HuoMcSignUtil.sign(accessToken, timestamp);
// 预期结果（来自官方文档示例）
// MD5("AAbbcc123456") = 45df7618f92a4a77858d1858bb96629a
// MD5("45df7618f92a4a77858d1858bb96629a1577808000") = 最终 Sign
System.out.println(sign);
```

### 7.2 查询可用运输方式

在 Swagger 调用（需后端启动）：
```
GET /api/wms/huomc/products
```
或直接测试货满舱 API（需要真实密钥）：
```bash
curl -X GET https://vstn.huomc.com/api/Service/QueryProduct \
  -H "TokenID: 745" \
  -H "Timestamp: $(date +%s)" \
  -H "Sign: <计算后的签名>"
```

### 7.3 费用试算

```
POST https://vstn.huomc.com/api/Service/TrialChargeWeight
Header: TokenID / Timestamp / Sign
Body:
{
  "productCode": "YSFS007",
  "cargoTypeCode": "BAG",
  "invoiceCurrencyCode": "USD",
  "consigneeInfo": {
    "consigneeCountryCode": "US",
    "consigneeCity": "Los Angeles",
    "consigneePostCode": "90001"
  },
  "boxInvoiceList": [{
    "boxNo": "TEST001",
    "weight": 1.5,
    "grossWeight": 1.5,
    "quantity": 1,
    "unitPrice": 20,
    "cnName": "测试商品",
    "enName": "Test Product",
    "unitCode": "PCE"
  }]
}
```

---

## 八、常见问题排查

| 问题 | 排查方法 |
|------|---------|
| 后端 8080 端口被占用 | `lsof -ti:8080 \| xargs kill -9` |
| 前端接口 401 未授权 | 检查 localStorage 中 token 是否过期，重新登录 |
| 货满舱接口 401 | 确认 `application.yml` 中 `token-id` 和 `access-token` 正确 |
| 货满舱接口签名错误 | 检查服务器时间是否准确，时间偏差超过5分钟会被拒绝 |
| 数据库连接失败 | 确认 MySQL 3306 端口正常，用户名 root，密码 092802 |
| 包裹预报失败 | 检查 `parcel_item` 和 `receiver_address` 表是否存在 |

---

## 九、下一步开发计划

| 优先级 | 任务 | 说明 |
|--------|------|------|
| 🔴 高 | 货满舱渠道管理页面 | 前端增加 `huomcProductCode` 等字段的配置界面 |
| 🔴 高 | 面单打印功能 | 发货后从货满舱获取 PDF URL，前端新窗口打印 |
| 🟡 中 | 运费试算接入 | 用户预报时实时展示各渠道运费报价 |
| 🟡 中 | 物流轨迹查询 | 调用 `/api/Service/QueryOrderTracking` 展示包裹状态 |
| 🟢 低 | 合包订单状态通知 | 站内消息通知用户包裹状态变更 |
