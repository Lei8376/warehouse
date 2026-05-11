# Warehouse 项目需求与改动交接文档

日期：2026-04-29

项目路径：`C:\Users\8376\Desktop\warehouse`

## 一、原始需求原文

> 我们需要大改我们现在的项目，因为需要频繁点击人力成本过高。第一客户那边提交完，包裹会到签收包裹，点击签收才会到入库。这个功能做如下更改，课后那边提交完直接也会到包裹入库界面（待入库），先不进行签收操作，但是保留这个功能，为了再进行修改。第二在待入库界面，新增我需要是扫秒单号，自动匹配对应的包裹跳出待入库点击的界面，界面是p1，入库位置不要手动选择，自动匹配新的配置。货物类别也不需要必须选择，而且货物类别在用户那边提交包裹的时候不仅填写单号也需要提交货物类别（非必须），所以这边我就不需要人工选择了。这边我在p1的界面只需要按回车键自动拍照。也就是过程精简了，不需要那么多点击的过程。改成拿到货物扫描单号，自动查询，按回车拍照，包裹入库了。

## 二、这轮最终确定的业务流程

### 1. 用户端预报流程

原流程：

用户提交包裹预报 -> 包裹进入签收包裹 -> 后台点击签收 -> 包裹进入待入库

新流程：

用户提交包裹预报 -> 包裹直接进入包裹入库页面的待入库列表

说明：

- 签收包裹功能保留，不删除。
- 后续如果要恢复特殊包裹先签收再入库，可以继续使用签收页面。
- 用户端预报字段改为：
  - 快递单号：必填
  - 货物类别：选填

### 2. 管理员端待入库扫码流程

新流程：

仓库人员拿到包裹 -> 扫描或输入快递单号 -> 系统自动查询待入库包裹 -> 自动打开入库 P1 弹窗 -> 自动打开摄像头拍照层 -> 按回车拍照 -> 拍照成功后自动入库 -> 关闭弹窗 -> 列表刷新 -> 焦点回到扫码输入框 -> 继续下一单

说明：

- 不再需要先点击表格里的“入库”按钮。
- 不再需要手动选择库位。
- 不再要求后台人工选择货物类别。
- 摄像头不可访问时，按回车不会误入库。
- 摄像头未来可访问时，按回车拍照成功后才自动提交入库。

### 3. 库位逻辑

入库库位由系统自动分配。

后端逻辑：

- 如果前端传了 `shelfNo`，按传入库位校验并占用。
- 如果前端没有传 `shelfNo`，后端从仓库配置中自动取第一个空闲库位。
- 如果没有空闲库位，后端返回业务错误：`暂无空闲库位，请先在仓库配置中新增或释放库位`。

### 4. 实时称重预留

入库 P1 弹窗已预留电子秤相关字段和按钮：

- 实时称重
- 自动称重(kg)
- 实时重量(kg)
- 连接电子秤
- 断开电子秤
- 写入重量

当前只是前端预留，不对接真实设备。

后续可对接：

- WebUSB
- Web Serial
- 本地称重服务
- 串口转 HTTP 服务

## 三、这轮修改过的文件

### 后端文件

#### 1. `backend/src/main/java/com/warehouse/module/parcel/service/impl/ParcelServiceImpl.java`

改动目的：

- 用户端包裹预报后，不再进入待签收，而是直接进入待入库。

关键改动：

```java
parcel.setStatus(Parcel.Status.PENDING_IN);
```

原来逻辑是进入 `PENDING_SIGN`，现在改成 `PENDING_IN`。

备注：

- 签收功能未删除。
- 后台人工创建或特殊场景仍可继续使用签收流程。

#### 2. `backend/src/main/java/com/warehouse/module/adminops/service/impl/AdminOpsServiceImpl.java`

改动目的：

- 入库时自动分配库位。
- 支持前端不传 `shelfNo` 的快速扫码入库流程。

关键改动：

- 在 `inboundPackage(...)` 中新增自动库位计算：

```java
String warehouseCode = StringUtils.hasText(request.getWarehouseCode())
        ? request.getWarehouseCode()
        : defaultString(parcel.getWarehouseCode(), "WH-A1");
String shelfNo = StringUtils.hasText(request.getShelfNo())
        ? request.getShelfNo()
        : allocateFirstFreeSlot(warehouseCode);
request.setWarehouseCode(warehouseCode);
request.setShelfNo(shelfNo);
```

- 新增方法：

```java
private String allocateFirstFreeSlot(String warehouseCode)
```

作用：

- 查询 `warehouse_config` 中 `status = 1` 的第一个空闲库位。
- 按仓库、排、层、位排序。
- 找到后返回 `fullSlotCode`。
- 找不到则抛业务错误。

### 前端文件

#### 1. `frontend/src/views/admin/wms/PackageInboundView.vue`

这是本轮核心改动文件。

改动目的：

- 在待入库页面加入扫码入库能力。
- 扫码后自动打开 P1。
- 扫码后自动打开摄像头。
- 按回车拍照。
- 拍照成功后自动入库。
- 自动回到扫码输入框，继续下一单。
- 去掉后台入库时货物类别必选限制。
- 入库位置改为自动匹配，不再手动选择。
- 预留实时称重字段。

主要改动点：

1. 新增扫码输入框

位置：包裹入库页面操作栏。

行为：

- 输入或扫码后自动延迟查询。
- 也支持点击“扫码入库”按钮。
- 匹配成功后自动打开入库 P1。

2. 新增自动扫码方法

```ts
scheduleScanInbound()
handleScanInbound()
```

作用：

- 自动读取 `scanTrackingNo`
- 请求包裹列表接口
- 按 `status = 10` 和 `searchType = tracking` 查询待入库包裹
- 找到后调用：

```ts
openInbound(found, { autoCamera: true })
```

3. 修改 `openInbound`

新增参数：

```ts
options: { autoCamera?: boolean }
```

扫码进入时：

- 打开 P1
- 自动加载空闲库位
- 自动选择第一个空闲库位
- 自动打开摄像头

手动点击表格里的“入库”按钮时：

- 只打开 P1
- 不自动打开摄像头

4. 修改回车拍照逻辑

方法：

```ts
handleInboundEnter(e: KeyboardEvent)
```

行为：

- P1 未打开时不处理。
- 摄像头未打开时，按回车打开摄像头。
- 摄像头已打开且可用时，按回车拍照。
- 拍照成功后自动调用入库。
- 摄像头不可访问时，按回车不会误入库。

5. 修改 `takePhoto`

原来只拍照，没有返回值。

现在改为返回 `boolean`：

- `true`：拍照成功
- `false`：摄像头不可用或拍照失败

这样可以避免无摄像头时误提交入库。

6. 新增自动入库收尾方法

```ts
finishInboundAfterPhoto()
```

作用：

- 关闭摄像头
- 调用入库接口
- 关闭 P1
- 刷新列表
- 焦点回到扫码输入框

7. 修改 `handleInbound`

新增参数：

```ts
options: { silent?: boolean; refocusScan?: boolean }
```

用于自动拍照入库时：

- 不弹多余成功提示或减少干扰
- 自动回到扫码输入框

8. 修改黄色误提示问题

问题：

- 扫码输入框保留焦点。
- 摄像头层按回车时，底层扫码输入框也触发了回车。
- 导致顶部黄色提示：`请先扫描或输入包裹单号`。

修复：

- 扫码成功后让扫码输入框 `blur()`。
- 当 P1 或摄像头层已打开时，空单号回车不再弹黄色提示。
- 自动入库完成后再把焦点放回扫码输入框。

9. 缩小扫码输入区域

问题：

- 扫码输入框之前太长，挤压右侧按钮。

修复：

- 桌面端固定宽度约 `520px`。
- 小屏时占满一行。
- 不再挤压“新增包裹”“批量上架”“批量删除”“批量备注”等按钮。

10. 预留实时称重 UI

新增字段：

```ts
autoWeight
realtimeWeight
scaleConnected
scaleStatus
```

新增方法：

```ts
toggleScaleConnection()
applyRealtimeWeight()
```

当前逻辑：

- 只做 UI 和状态预留。
- 没有真实设备时，不影响入库流程。

#### 2. `frontend/src/api/parcel.ts`

改动目的：

- 用户预报接口类型支持选填货物类别。

改动：

```ts
export interface ParcelForecastPayload {
  trackingNo: string
  goodsName?: string
}
```

#### 3. `frontend/src/views/user/parcel/ParcelForecastView.vue`

改动目的：

- 用户端包裹预报页面增加货物类别选填。
- 成功提示改成进入待入库。

改动：

- 新增 `goodsName` 输入框。
- 提交 payload 增加：

```ts
goodsName: goodsName.value.trim() || undefined
```

- 成功提示改为：

```ts
预报成功，包裹已进入待入库
```

#### 4. `frontend/src/views/user/ForecastView.vue`

改动目的：

- 另一个用户端预报入口同步支持货物类别选填。
- 避免不同菜单入口行为不一致。

改动：

- 表单从：

```ts
{ trackingNo: '' }
```

改为：

```ts
{ trackingNo: '', goodsName: '' }
```

- 提交时传 `goodsName`。
- 成功提示改为进入待入库。

#### 5. `frontend/src/views/user/parcel/ParcelListView.vue`

改动目的：

- 我的包裹页里的包裹预报弹窗同步支持货物类别选填。

改动：

- 新增 `goodsName` 输入框。
- 提交时传 `goodsName`。
- 成功提示改为进入待入库。

## 四、对接口和数据状态的影响

### 1. 用户预报接口

接口：

```http
POST /api/user/parcel/forecast
```

新 payload：

```json
{
  "trackingNo": "快递单号",
  "goodsName": "货物类别，可选"
}
```

状态变化：

```text
预报提交 -> parcel.status = 10
```

也就是：

```text
PENDING_IN / 待入库
```

### 2. 管理员入库接口

接口：

```http
POST /api/admin/ops/packages/{id}/inbound
```

前端可能提交：

```json
{
  "warehouseCode": "WH-A1",
  "shelfNo": "A-1-1",
  "goodsType": "货物类别，可为空",
  "weight": 1.23,
  "length": 10,
  "width": 10,
  "height": 10,
  "photos": ["base64 image"]
}
```

说明：

- `shelfNo` 可以为空，后端会自动分配。
- `goodsType` 可以为空。
- `photos` 有拍照成功才传。

状态变化：

```text
待入库 -> 已入库
```

也就是：

```text
PENDING_IN -> IN_STOCK
```

## 五、已验证命令

后端编译：

```powershell
mvn -q -f backend\pom.xml -DskipTests compile
```

前端构建：

```powershell
cd frontend
npm.cmd run build
```

验证结果：

- 后端编译通过。
- 前端构建通过。

## 六、当前注意事项

1. 摄像头不可访问时，前端会显示浏览器错误，例如：

```text
无法访问摄像头：Requested device not found
```

这是当前电脑没有可访问摄像头或浏览器权限不足导致。

2. 无摄像头时，按回车不会自动入库。

这是有意设计，避免没有照片也误提交。

3. 未来摄像头可访问时，流程应为：

```text
扫码 -> 自动打开 P1 -> 自动打开摄像头 -> 回车拍照 -> 自动入库 -> 回到扫码框
```

4. 实时称重只是预留，还没有接真实设备。

后续需要明确电子秤接入方式后再继续开发：

- WebUSB
- Web Serial
- 本地服务
- 串口程序

## 七、这轮还做过的环境和启动相关修复

这些不是核心业务需求，但本轮对当前电脑做过：

1. 整理过双层 `warehouse` 目录问题。
2. 导入过数据库备份。
3. 修过 MySQL 连接参数，增加 `allowPublicKeyRetrieval=true`。
4. 修过 Redis 不启动时导致登录失败的问题。
5. 修过登录时旧 token 干扰登录接口的问题。
6. 修过 Flyway 迁移中 `operation_log` 重复建表问题。

如果另一台电脑已经有正常环境，这部分只作为参考，不一定需要重复。

## 八、建议给下一个 Cursor/Agent 的执行说明

```text
请按本 md 文档同步 Warehouse 项目的扫码入库改造。核心目标不是重写系统，而是减少仓库入库点击成本：
1. 用户预报后直接进入待入库，签收功能保留。
2. 用户预报支持 trackingNo 必填、goodsName 选填。
3. 管理员包裹入库页增加扫码输入，扫描后自动匹配 status=10 的待入库包裹。
4. 匹配成功后自动打开入库 P1，并在扫码路径下自动打开摄像头。
5. 摄像头可用时，按回车拍照成功后自动提交入库，关闭弹窗，刷新列表，焦点回到扫码框继续下一单。
6. 摄像头不可用时，按回车不能误提交入库。
7. 入库货位不再人工选择，前端优先取空闲库位，后端必须兜底自动分配空闲库位。
8. 货物类别不再后台必选，用户端可选填，后台展示即可。
9. P1 中预留实时称重/自动称重/连接电子秤字段，但当前不对接真实设备。
10. 修改完成后运行：
   mvn -q -f backend\pom.xml -DskipTests compile
   cd frontend
   npm.cmd run build
```

