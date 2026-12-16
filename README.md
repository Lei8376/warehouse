# 集运平台系统

基于 S2B2C 模式的集运仓储管理平台，支持三角色（用户/货代/主管理员）统一登录，含完整的 WMS 仓储作业、渠道底价管理、财务结算功能。

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端框架 | Spring Boot 3.2.x + Spring Security |
| ORM | MyBatis-Plus 3.5.x |
| 认证 | JWT（jjwt 0.12.x）+ Redis Token 黑名单 |
| 数据库 | MySQL 8.0 |
| 缓存 | Redis |
| 接口文档 | Knife4j (OpenAPI 3) |
| 前端框架 | Vue 3 + TypeScript + Vite |
| UI 组件库 | Element Plus |
| 状态管理 | Pinia |
| HTTP 客户端 | Axios |

## 项目结构

```
warehouse/
├── backend/          # Spring Boot 后端
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/warehouse/
│       │   ├── config/           # 全局配置
│       │   ├── common/           # 通用类（Result、ErrorCode、异常处理）
│       │   ├── security/         # JWT 认证
│       │   └── module/
│       │       ├── auth/         # 登录/注册
│       │       ├── user/         # 用户管理
│       │       ├── agent/        # 货代管理
│       │       ├── channel/      # 渠道与底价
│       │       ├── parcel/       # 包裹预报
│       │       ├── order/        # 打包订单
│       │       ├── shipment/     # 发货出库
│       │       ├── finance/      # 财务结算
│       │       └── wms/          # WMS 仓储作业（核心）
│       └── resources/
│           ├── application.yml
│           └── db/migration/V1__init.sql  # 建表脚本
└── frontend/         # Vue3 前端
    └── src/
        ├── api/      # Axios 接口层
        ├── store/    # Pinia 状态管理
        ├── router/   # 路由（含权限守卫）
        ├── views/    # 页面组件
        └── components/layout/  # 布局组件
```

## 快速启动

### 1. 数据库初始化

```sql
-- 执行建表脚本
source backend/src/main/resources/db/migration/V1__init.sql;
```

### 2. 修改后端配置

设置 `WAREHOUSE_DB_USERNAME` 和 `WAREHOUSE_DB_PASSWORD`，或在开发机的 `~/.config/warehouse/local-secrets.properties` 文件中设置同名属性，文件权限使用 `600`。默认数据库为本机 MySQL 的 `warehouse_db`，Redis 使用本机 6379。货满舱通过 `WAREHOUSE_HUOMC_TOKEN_ID` 和 `WAREHOUSE_HUOMC_ACCESS_TOKEN` 配置。

### 3. 启动后端

```bash
cd backend
mvn spring-boot:run
```

后端启动后访问：
- 接口文档：http://localhost:8080/api/doc.html
- Swagger UI：http://localhost:8080/api/swagger-ui.html

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端访问：http://localhost:5173

### 5. 管理员登录与部署

- 使用当前数据库的管理员账号登录。部署前修改初始化管理员密码，并轮换曾写入配置文件的数据库密码和有效外部接口密钥。
- 正式环境通过 HTTPS 从同一域名提供前端和 `/api`，代理需保留原始 Host。设置高熵 `JWT_SECRET`（至少 32 个字节），同一部署的所有后端实例使用同一签名密钥。回环开发机不配置密钥时，每次启动生成临时密钥，重启后需要重新登录。
- Vite 和后端默认绑定回环地址。若反向代理与后端不在同一主机，按部署网络配置 `WAREHOUSE_BIND_ADDRESS`。显式跨源部署通过 `WAREHOUSE_ALLOWED_ORIGINS` 列出受信任的同站点 HTTPS 来源，使用逗号分隔。HTTP 回环调试可在浏览器不接受 Secure Cookie 时显式设置 `WAREHOUSE_SECURE_COOKIE=false`。

## 角色权限

| 角色 | 路由前缀 | 说明 |
|------|----------|------|
| ADMIN | /admin/** | 主管理员，拥有全部权限 |
| AGENT | /agent/** | 货代，管理名下客户和加价规则 |
| USER | /user/** | 普通用户，包裹预报和订单管理 |

## 核心业务流程

```
用户预报包裹并选填库位 → 仓库扫码、拍照和称重入库 → 用户申请合包 →
拣货下架释放库位 → 封箱拍照称重 → 报价、发送通知和付款 → 获取国际运单号 → 扫原入库快递单号出库
```

## 待扩展功能（已留接口注释）

- [ ] RabbitMQ 消息队列（扫码入库高并发削峰）
- [ ] 微信小程序端（当前为 Web 端，后期改为 uni-app）
- [ ] OSS 文件存储（包裹照片/称重视频）
- [ ] 推广链接/小程序码生成


cd /Users/sl8376/warehouse/backend
mvn clean spring-boot:run

cd /Users/sl8376/warehouse/frontend
npm install
npm run dev

### 微信收款与报价通知

本地未配置微信时，仍可使用站内报价消息及人工确认到账。线上配置通过环境变量注入，文件密钥保存在部署机器的受限目录。

| 功能 | 环境变量及配置 |
| --- | --- |
| 微信 Native 扫码支付 | `WAREHOUSE_WECHAT_PAY_APP_ID`、`WAREHOUSE_WECHAT_PAY_MERCHANT_ID`、`WAREHOUSE_WECHAT_PAY_MERCHANT_SERIAL`、`WAREHOUSE_WECHAT_PAY_PRIVATE_KEY_PATH`、`WAREHOUSE_WECHAT_PAY_PUBLIC_KEY_PATH`、`WAREHOUSE_WECHAT_PAY_PUBLIC_KEY_ID`、`WAREHOUSE_WECHAT_PAY_API_V3_KEY`、`WAREHOUSE_WECHAT_PAY_NOTIFY_URL`。回调填写公开 HTTPS 地址，以 `/api/payment/wechat/notify` 结尾。 |
| 微信公众号报价通知 | `WAREHOUSE_WECHAT_OA_APP_ID`、`WAREHOUSE_WECHAT_OA_SECRET`、`WAREHOUSE_WECHAT_OA_NOTIFICATION_PAGE`、`WAREHOUSE_WECHAT_OA_TEMPLATE_ID`、`WAREHOUSE_WECHAT_OA_ORDER_FIELD`、`WAREHOUSE_WECHAT_OA_AMOUNT_FIELD`。页面填写公开 HTTPS 用户消息页，以 `/user/notifications` 结尾。两个字段名使用公众号后台批准的模板字段。用户需在微信内登录并绑定账号、关注服务号。 |
| 线上会话签名 | `WAREHOUSE_JWT_SECRET` 使用独立生成的长随机密钥。 |

上线验收时，确认 Native 付款已开通，微信公众号已设置网页授权域名及模板消息权限，再实测已绑定用户收到报价、扫码付款、回调到账和发货队列。
