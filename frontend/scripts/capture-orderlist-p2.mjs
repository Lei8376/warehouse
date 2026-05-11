import { chromium } from 'playwright'

const baseUrl = 'http://127.0.0.1:4174'

const mockOrder = {
  id: 9001,
  orderNo: 'PO202604250001',
  status: 'PENDING_PICK',
  orderType: '集运打包',
  warehouseCode: 'WH-A',
  channelCode: 'CH-01',
  customerName: '测试客户',
  customerCode: 'C000123',
  receiverName: '张三',
  receiverPhone: '13800001111',
  receiverAddress: 'Shibuya, Tokyo',
  receiverPassport: 'P1234567',
  receiverPostCode: '1500001',
  paymentStatus: 0,
  settlementMethod: 'MONTHLY',
  printStatus: 0,
  payableAmount: 120.5,
  paidAmount: 0,
  billingWeight: 2.4,
  boxCount: 1,
  billingMethod: 'VOLUME',
  createdAt: new Date().toISOString(),
  pickTime: null,
  packTime: null,
  quoteTime: null,
  payTime: null,
}

const browser = await chromium.launch({ headless: true })
const context = await browser.newContext({ viewport: { width: 1680, height: 960 } })
const page = await context.newPage()

await page.addInitScript(() => {
  localStorage.setItem('access_token', 'mock-token')
  localStorage.setItem('user_info', JSON.stringify({
    id: 1,
    username: 'admin',
    role: 'ADMIN',
  }))
})

// 空列表截图：确认顶部 CRUD 入口仍然显示
await page.route('**/api/admin/ops/orders**', async route => {
  await route.fulfill({
    status: 200,
    contentType: 'application/json',
    body: JSON.stringify({ code: 200, data: { records: [], total: 0 }, message: 'ok' }),
  })
})
await page.goto(`${baseUrl}/admin/order-list`, { waitUntil: 'networkidle' })
await page.screenshot({ path: 'orderlist-p2-empty-toolbar.png', fullPage: true })
await page.unroute('**/api/admin/ops/orders**')

// 非空列表和行操作截图
await page.route('**/api/admin/ops/orders**', async route => {
  await route.fulfill({
    status: 200,
    contentType: 'application/json',
    body: JSON.stringify({ code: 200, data: { records: [mockOrder], total: 1 }, message: 'ok' }),
  })
})
await page.route('**/api/admin/ops/orders/9001/pick-detail**', async route => {
  await route.fulfill({
    status: 200,
    contentType: 'application/json',
    body: JSON.stringify({
      code: 200,
      data: {
        orderId: 9001,
        orderNo: 'PO202604250001',
        userId: 10001,
        customerCode: 'C000123',
        warehouseCode: 'WH-A',
        receiverName: '张三',
        receiverPhone: '13800001111',
        receiverAddress: 'Shibuya, Tokyo',
        receiverPassport: 'P1234567',
        receiverPostCode: '1500001',
        items: [
          { itemId: 501, trackingNo: 'YT123456789', goodsName: 'Shoes', itemWeight: 1.2, shelfNo: 'A-01-01', pickStatus: 0, remark: 'fragile' },
        ],
      },
      message: 'ok',
    }),
  })
})
await page.route('**/api/admin/ops/orders/9001/logs**', async route => {
  await route.fulfill({
    status: 200,
    contentType: 'application/json',
    body: JSON.stringify({ code: 200, data: [], message: 'ok' }),
  })
})

await page.reload({ waitUntil: 'networkidle' })
await page.screenshot({ path: 'orderlist-p2-non-empty-actions.png', fullPage: true })

// 点击“修改”打开 P2 弹窗截图
await page.getByRole('button', { name: '修改' }).first().click()
await page.waitForTimeout(400)
await page.screenshot({ path: 'orderlist-p2-edit-dialog.png', fullPage: true })

await browser.close()
