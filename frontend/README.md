# 集运管家 · 前端项目

> 基于 Vue 3 + TypeScript + Tailwind CSS 构建的现代集运系统前端，采用"数字礼宾"设计语言。

---

## 技术栈

| 依赖 | 版本 | 用途 |
|------|------|------|
| Vue 3 | ^3.5 | 核心框架 |
| TypeScript | ~5.9 | 类型安全 |
| Vite | ^8.0 | 构建工具 |
| Vue Router | ^4.6 | 路由管理 |
| Pinia | ^3.0 | 状态管理 |
| Tailwind CSS | ^3.x | UI 样式系统 |
| Element Plus | ^2.13 | 通知/消息组件 |
| Axios | ^1.14 | HTTP 请求 |
| 系统字体 | — | 界面文字 |
| Material Symbols | — | 本地图标字体 |

---

## 项目结构

```
frontend/
├── src/
│   ├── api/                    # 所有 HTTP 请求封装
│   │   ├── request.ts          # axios 基础配置、JWT 拦截
│   │   ├── auth.ts             # 登录/注册/登出
│   │   ├── parcel.ts           # 包裹预报
│   │   ├── wms.ts              # WMS 仓储操作
│   │   ├── channel.ts          # 物流渠道管理
│   │   ├── freight.ts          # 运费试算
│   │   ├── abnormal.ts         # 异常件工单
│   │   ├── tracking.ts         # 物流轨迹
│   │   ├── reconcile.ts        # 服务商对账
│   │   └── dict.ts             # 数据字典
│   ├── components/
│   │   └── layout/
│   │       ├── UserLayout.vue  # 用户端布局（白色主题）
│   │       ├── AdminLayout.vue # 管理员布局（深色主题）
│   │       └── AgentLayout.vue # 货代布局（深灰主题）
│   ├── router/
│   │   └── index.ts            # 路由定义 + 权限守卫
│   ├── store/
│   │   └── auth.ts             # 用户认证状态
│   ├── views/
│   │   ├── auth/
│   │   │   ├── LoginView.vue
│   │   │   └── RegisterView.vue
│   │   ├── user/               # 用户端页面
│   │   │   ├── order/          # 我的运单
│   │   │   ├── parcel/         # 包裹预报
│   │   │   ├── address/        # 地址簿
│   │   │   ├── freight/        # 运费试算（新）
│   │   │   ├── abnormal/       # 异常件中心（新）
│   │   │   └── tracking/       # 物流轨迹（新）
│   │   ├── admin/              # 管理员端页面
│   │   │   ├── wms/            # WMS 扫码/称重/发货/列表
│   │   │   ├── channel/        # 物流渠道管理
│   │   │   ├── finance/        # 财务账单
│   │   │   ├── abnormal/       # 异常件工单（新）
│   │   │   ├── tracking/       # 轨迹监控（新）
│   │   │   ├── reconcile/      # 服务商对账（新）
│   │   │   └── dict/           # 数据字典（新）
│   │   └── agent/              # 货代端页面
│   ├── style.css               # Tailwind 入口 + 全局样式
│   ├── main.ts                 # 应用入口
│   └── App.vue                 # 根组件
├── tailwind.config.js          # Tailwind + 设计色板配置
├── postcss.config.js           # PostCSS 配置
├── vite.config.ts              # Vite + 代理配置
└── package.json
```

---

## 设计系统

### 色板（"数字礼宾"蓝色主题）

| Token | 值 | 用途 |
|-------|-----|------|
| `primary` | `#005bbf` | 主色调、按钮 |
| `primary-container` | `#1a73e8` | 管理端强调色 |
| `background` | `#f6fafe` | 页面背景 |
| `surface-container-lowest` | `#ffffff` | 卡片背景 |
| `surface-container-low` | `#f0f4f8` | 输入框背景 |
| `on-surface` | `#171c1f` | 主文字 |
| `on-surface-variant` | `#414754` | 次文字 |
| `outline-variant` | `#c1c6d6` | 分割线 |
| `error` | `#ba1a1a` | 错误/危险 |

### 设计原则
- **无边框分割**：用色彩层次替代 `1px border`，卡片通过背景色值差异区分层级
- **圆角标准**：`xl = 0.75rem (12px)`，按钮/卡片统一使用
- **字体**使用操作系统自带的无衬线字体。
- **图标**使用随前端构建部署的 `src/assets/fonts/material-symbols-outlined.woff2`。新增 Material Symbols 图标时，按 [官方指南](https://developers.google.com/fonts/docs/material_symbols) 将源码中使用的图标名称按字母排序并传给 `icon_names`，导出新的 WOFF2 替换本地文件。字体轴使用 `opsz,wght,FILL,GRAD@24,400..600,0..1,0`，用于保留默认、选中和填充样式。

### 两套主题
- **用户端**：浅色（`#f6fafe` 背景），体现礼宾感和专业度
- **管理员/货代端**：深色（`slate-900/800` 背景），体现专业工作台风格

---

## 页面路由

### 用户端 `/user/*`（需登录，USER/AGENT/ADMIN）

| 路由 | 页面 | 说明 |
|------|------|------|
| `/user/orders` | 我的运单 | 订单列表，按状态筛选，支付/取消 |
| `/user/parcels` | 包裹预报 | 3步向导，完整收件人+安检信息 |
| `/user/address` | 地址簿 | 常用地址 CRUD |
| `/user/freight-trial` | 运费试算 | 多渠道比价，支持特殊属性 |
| `/user/abnormal` | 异常件中心 | 查看异常工单状态 |
| `/user/tracking` | 物流轨迹 | 轨迹时间线，支持手动刷新 |

### 管理员端 `/admin/*`（需登录，ADMIN）

| 路由 | 页面 | 说明 |
|------|------|------|
| `/admin/wms/parcels` | 包裹列表 | 仓库所有包裹，状态/关键词筛选 |
| `/admin/wms/scan-in` | 扫码入库 | 扫码/手动，支持异常件标记 |
| `/admin/wms/weigh` | 称重计费 | 录入尺寸重量，自动计费 |
| `/admin/wms/shipment` | 分配发货 | 分配国际运单号，货满舱对接 |
| `/admin/channel` | 渠道管理 | 渠道 CRUD，货满舱 ProductCode 配置 |
| `/admin/finance` | 财务账单 | 财务流水查询 |
| `/admin/abnormal` | 异常件工单 | 创建/处理异常工单 |
| `/admin/tracking` | 轨迹监控 | 按订单查询，全量批量同步 |
| `/admin/reconcile` | 服务商对账 | 导入账单，自动核对差异 |
| `/admin/dict` | 数据字典 | 系统枚举值管理 |

---

## 与后端 API 对应关系

| 前端模块 | 后端控制器 | 备注 |
|---------|-----------|------|
| 包裹预报 | `ParcelController` | 必须传递收件人路由+安检属性 |
| 运费试算 | `FreightController` | 调用货满舱 TrialChargeWeight |
| 异常件 | `AbnormalController` | 双端接口（用户/管理员） |
| 物流轨迹 | `TrackingController` | 调用货满舱 QueryOrderTracking |
| 服务商对账 | `ReconcileController` | 导入账单并核对 |
| 数据字典 | `SysDictController` | 公共读，管理员 CRUD |
| WMS 扫码 | `WmsController` | 入库操作 |
| WMS 发货 | `WmsController` | 调用货满舱 CreateOrder |
