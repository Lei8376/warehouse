# 包裹与订单模块改造日志（2026-04-17）

## 本次目标
- 聚焦复刻“包裹 + 订单”业务闭环。
- 补齐订单级拣货/打包/报价流程。
- 不改营销页，不做无关模块重构。

## 后端改动

### 1) 数据库迁移
- 新增 `backend/src/main/resources/db/migration/V8__order_pick_pack_quote.sql`
  - 扩展 `pack_order`：收货快照、费用字段、状态时间、备注、件包统计等。
  - 扩展 `pack_order_item`：拣货/打包状态、时间、操作人、货位快照。
  - 新增 `pack_order_box`：件包信息、重量体积、计费、图片、备注。
  - 新增 `pack_order_fee`：报价附加费用明细。

### 2) 实体与状态
- `PackOrder`：新增收货、费用、时间、备注等字段；状态改为流程化常量：
  - `PENDING_PICK(10)` → `PENDING_PACK(20)` → `PENDING_QUOTE(30)` → `PENDING_PAY(40)` ...
- 为兼容旧代码保留别名：
  - `PAID = PENDING_PACK`
  - `PACKING = PENDING_SHIP`
- `Parcel.Status` 新增 `PICKED = 28` 中间态。
- `PackOrderItem` 新增拣货/打包字段与快照字段。
- 新增实体/Mapper：
  - `PackOrderBox`, `PackOrderFee`
  - `PackOrderBoxMapper`, `PackOrderFeeMapper`

### 3) 用户端下单语义（提交打包申请）
- `OrderServiceImpl#createOrder` 改造：
  - 允许 `channelId` 为空（后台后选渠道）。
  - 创建订单初始状态改为 `PENDING_PICK`。
  - 包裹状态改为 `Parcel.Status.PENDING_PICK`。
  - 写入收货快照字段。
  - 增加包裹锁定校验：被未取消/未完成订单占用的包裹不能重复下单。
- 支付/取消逻辑跟随新状态更新：
  - 支付后状态进入 `PENDING_CONFIRM`。
  - 取消允许在拣货前链路阶段执行，恢复包裹到 `IN_STOCK`。

### 4) 管理端订单流程接口
- 在 `AdminOpsController` 新增：
  - `GET /admin/ops/orders/{id}/pick-detail`
  - `POST /admin/ops/orders/{id}/pick/scan`
  - `POST /admin/ops/orders/{id}/pick/all`
  - `GET /admin/ops/orders/{id}/pack-detail`
  - `POST /admin/ops/orders/{id}/pack/complete`
  - `GET /admin/ops/orders/{id}/quote-detail`
  - `POST /admin/ops/orders/{id}/quote/confirm`
  - `GET /admin/ops/orders/{id}/logs`
- `AdminOpsService` / `AdminOpsServiceImpl` 补齐上述方法实现：
  - 订单级拣货（扫码/一键），更新 item 与 parcel，释放库位，写日志。
  - 订单级打包：保存 `pack_order_box`，更新件包数、计费重，订单转 `PENDING_QUOTE`。
  - 订单级报价：保存费用快照，更新应付金额，订单转 `PENDING_PAY`。
  - 订单日志查询：从 `operation_log` 聚合返回。
- `pageOrders` 与 `AdminOrderListVO` 字段扩展，支持完整状态 tab 与更多展示字段。

## 前端改动

### 1) API
- `frontend/src/api/adminOps.ts` 新增订单级流程 API：
  - `orderPickDetail/orderPickScan/orderPickAll`
  - `orderPackDetail/orderPackComplete`
  - `orderQuoteDetail/orderQuoteConfirm`
  - `orderLogs`
- `frontend/src/api/order.ts` 更新注释语义：`create` 为“提交打包申请（待拣货）”。

### 2) 管理端订单页
- `frontend/src/views/admin/ops/OrderListView.vue` 重构为流程型订单列表：
  - 状态 tab：全部、待拣货、待打包、待报价、待支付、待确认、待发货、已发货、已完成、已出库、已取消、退款中、退款完成。
  - 展示订单/用户/收货/费用/重量/备注/时间字段。
  - 状态按钮：按状态显示拣货/打包/报价。
  - 支持查看订单日志。

### 3) 新增订单级弹窗组件
- `OrderPickDialog.vue`：扫码拣货 / 一键下架全部。
- `OrderPackDialog.vue`：维护件包信息并提交打包完成。
- `OrderQuoteDialog.vue`：报价附加费录入并确认报价。

### 4) 包裹列表状态 tab 对齐
- `frontend/src/views/admin/ops/PackageListView.vue` 调整为参考状态集（含已签收、待入库、已入库、拼团中、已下架、已打包、已出库等）。

## 验证结果
- 后端编译：`mvn -q -DskipTests compile` ✅ 通过
- 前端构建：`npm run build` ✅ 通过
- 后端 `mvn test`：因本地 `.m2` 权限提权执行被中断，未完成（需你本机授权后再跑一次）。

## 补充（本次会话已执行）
- 已直接执行数据库迁移（TCP 连接本地 MySQL）：
  - 执行命令：`mysql --protocol=TCP -h 127.0.0.1 -P 3306 -u root -p**** -D warehouse_db < V8__order_pick_pack_quote.sql`
  - 校验结果：`pack_order` 新字段存在，`pack_order_box` / `pack_order_fee` 两表创建成功。

## 第二轮细化（已完成）
- `OrderPickDialog.vue`
  - 增加拣货图片上传入口与摄像头入口占位提示。
- `OrderPackDialog.vue`
  - 增加线路、服务选项、路线费/操作费/箱子费/自定义费/件包总价/备注字段。
  - 增加订单计费模式单箱校验（`ORDER` 模式只能 1 箱）。
- `OrderQuoteDialog.vue`
  - 增加自定义费用列表（名称、英文名、金额、类型、删除）。
  - 增加只读汇总区：件包总价、订单总价、实际报价（实时计算展示）。

## 第三轮细化（已完成）
- `OrderPickDialog.vue`
  - 从“占位提示”升级为真实摄像头能力：打开摄像头、拍照、关闭释放流。
  - 支持图片上传、拍照结果预览、删除图片。
- `OrderPackDialog.vue`
  - 每个箱子支持本地上传图片与摄像头拍照。
  - 支持按箱预览与删除图片，提交时图片随 `boxes[].images` 一并提交。
- `OrderQuoteDialog.vue`
  - 打开报价弹窗时自动回填历史报价数据（偏远费、超重费、超长费、附加费、仓储费、验货费、报价备注、自定义费用）。
  - 继续支持实时汇总“订单总价/实际报价”只读显示。
- 后端同步
  - `OrderQuoteDetailVO` 新增费用与备注字段返回。
  - `AdminOpsServiceImpl#getOrderQuoteDetail` 返回报价回填字段。

## 待你本地确认
- 执行 Flyway 迁移后，按业务链路验证：
  1. 包裹待入库 -> 入库
  2. 用户提交打包申请 -> 待拣货
  3. 管理端拣货 -> 待打包
  4. 打包完成 -> 待报价
  5. 报价确认 -> 待支付
