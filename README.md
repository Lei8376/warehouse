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

编辑 `backend/src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/warehouse_db?...
    username: root
    password: 你的数据库密码
  data:
    redis:
      host: localhost
      port: 6379
```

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

### 5. 默认管理员账号

| 用户名 | 密码 | 角色 |
|--------|------|------|
| admin | Admin@123 | 管理员 |

## 角色权限

| 角色 | 路由前缀 | 说明 |
|------|----------|------|
| ADMIN | /admin/** | 主管理员，拥有全部权限 |
| AGENT | /agent/** | 货代，管理名下客户和加价规则 |
| USER | /user/** | 普通用户，包裹预报和订单管理 |

## 核心业务流程

```
用户预报包裹 → 仓库扫码入库 → 用户选包裹下单 → 支付订单 →
仓库称重计费（快照写入） → 分配国际运单号 → 发货出库 → 用户物流追踪
```

## 待扩展功能（已留接口注释）

- [ ] 微信支付接入（`OrderController.pay()` 处已标注 TODO）
- [ ] RabbitMQ 消息队列（扫码入库高并发削峰）
- [ ] 微信小程序端（当前为 Web 端，后期改为 uni-app）
- [ ] OSS 文件存储（包裹照片/称重视频）
- [ ] 推广链接/小程序码生成
