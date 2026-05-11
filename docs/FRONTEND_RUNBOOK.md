# 前端项目运行说明书

> 集运管家前端（Vue 3 + Tailwind CSS），从零到运行的完整步骤。

---

## 一、环境要求

| 工具 | 最低版本 | 推荐 | 检查命令 |
|------|---------|------|---------|
| Node.js | 18.x | 20.x LTS | `node -v` |
| npm | 9.x | 10.x | `npm -v` |
| 后端服务 | — | Spring Boot | 监听 `localhost:8080` |

---

## 二、快速启动

```bash
# 1. 进入前端目录
cd /Users/sl8376/warehouse/frontend

# 2. 安装依赖（首次或 package.json 更新后）
npm install

# 3. 启动开发服务器
npm run dev
```

成功后访问：**http://localhost:5173**

---

## 三、环境变量配置

在 `frontend/` 根目录创建 `.env.local` 文件（已被 `.gitignore` 忽略）：

```env
# 后端 API 基础地址（开发环境）
VITE_API_BASE_URL=http://localhost:8080/api
```

> **注意**：开发环境已在 `vite.config.ts` 配置了代理，请求 `/api/*` 自动转发到 `http://localhost:8080`，无需额外配置。

---

## 四、构建生产包

```bash
# 类型检查 + 构建
npm run build

# 预览构建结果（本地静态服务）
npm run preview
```

构建产物在 `dist/` 目录，可直接部署至 Nginx。

---

## 五、完整启动流程（前后端联调）

### 第一步：启动 MySQL 数据库
```bash
# 确认 MySQL 在 3306 端口运行
mysql -u root -p092802 -e "USE warehouse; SHOW TABLES;"
```

### 第二步：启动 Spring Boot 后端
```bash
cd /Users/sl8376/warehouse/backend

# 方式一：Maven 命令
./mvnw spring-boot:run

# 方式二：Cursor 外部终端（推荐，避免沙箱网络限制）
# 打开系统终端（iTerm2 / Terminal.app）执行上述命令
```

确认后端启动成功：访问 http://localhost:8080/api/common/dict/ABNORMAL_TYPE

### 第三步：启动前端开发服务器
```bash
cd /Users/sl8376/warehouse/frontend
npm run dev
```

### 第四步：访问系统
- **登录页**：http://localhost:5173/login
- **管理员账号**：在数据库中创建 role=ADMIN 的用户

---

## 六、测试账号创建（数据库初始化）

```sql
-- 连接数据库
USE warehouse;

-- 创建管理员账号（密码明文，需根据后端 BCrypt 实际加密）
-- 通过后端注册接口 POST /api/auth/register 创建更安全
```

推荐通过后端注册接口：

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123456","realName":"管理员"}'
```

然后手动更新角色：
```sql
UPDATE user SET role = 'ADMIN' WHERE username = 'admin';
```

---

## 七、目录说明

```
frontend/
├── src/
│   ├── api/          # HTTP 请求层（每个模块独立文件）
│   ├── components/   # 公共组件（layout 布局）
│   ├── router/       # 路由 + 权限守卫
│   ├── store/        # Pinia 状态（auth）
│   ├── views/        # 页面组件（按模块分目录）
│   ├── style.css     # Tailwind 全局样式
│   └── main.ts       # 应用入口
├── tailwind.config.js    # 设计系统色板
├── postcss.config.js     # PostCSS
├── vite.config.ts        # Vite 配置（含代理）
└── README.md             # 项目说明文档
```

---

## 八、常见问题排查

### Q1：页面样式完全没有（纯黑白）
- 检查 `style.css` 是否在 `main.ts` 中引入
- 检查 `tailwind.config.js` 是否包含 `.vue` 文件路径
- 运行 `npm run build` 查看是否有构建报错

### Q2：接口报 404
- 确认后端服务已启动（http://localhost:8080）
- 检查 `vite.config.ts` 代理路径是否正确（`/api` → `http://localhost:8080`）

### Q3：接口报 401 Unauthorized
- 未登录或 token 过期，重新登录即可
- 检查 `api/request.ts` 的 `Authorization` 头是否正确注入

### Q4：字体图标显示方块
- 字体来自 Google Fonts，需要联网访问
- 若在内网环境，需要下载 Plus Jakarta Sans 和 Material Symbols 字体并本地化

### Q5：Tailwind 颜色不生效（如 `bg-primary` 无效）
- 确认 `tailwind.config.js` 已正确配置扩展色板
- 确认 `postcss.config.js` 已配置 tailwindcss 插件
- 运行 `npm run build` 查看 PostCSS 是否正确处理

---

## 九、Nginx 部署配置参考

```nginx
server {
    listen 80;
    server_name yourdomain.com;

    root /var/www/warehouse-frontend/dist;
    index index.html;

    # Vue Router History 模式支持
    location / {
        try_files $uri $uri/ /index.html;
    }

    # 反向代理后端 API
    location /api/ {
        proxy_pass http://localhost:8080/api/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

---

## 十、功能覆盖清单

### 已覆盖（完整实现）
- [x] 登录 / 注册
- [x] 我的运单（状态筛选、支付、取消）
- [x] 包裹预报（3步向导，全字段表单）
- [x] 地址簿（CRUD，默认地址）
- [x] 运费试算（多渠道比价）
- [x] 异常件中心（用户端查看）
- [x] 物流轨迹（摘要列表 + 时间线详情 + 手动同步）
- [x] WMS 扫码入库（支持异常标记）
- [x] WMS 称重计费
- [x] WMS 分配发货
- [x] WMS 包裹列表
- [x] 物流渠道管理
- [x] 财务账单查询
- [x] 异常件工单管理（管理员创建/处理）
- [x] 物流轨迹监控（管理员，全量批量同步）
- [x] 服务商对账（账单导入/核对/差异报告）
- [x] 系统数据字典（CRUD，系统条目保护）

### 待补充（参考 TMS 文档可扩展）
- [ ] 用户余额充值/提现
- [ ] 仓库货架空间可视化
- [ ] 公告管理（管理员发布/用户查看）
- [ ] 报表统计（营业额、包裹量趋势图）
- [ ] 消息通知中心
- [ ] 货代工作台数据大盘

详见 `docs/FRONTEND_SPEC.md` 的完整规格说明。
