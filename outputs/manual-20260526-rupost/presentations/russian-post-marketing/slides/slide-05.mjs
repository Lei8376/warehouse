import { addBase, title, palette } from "./common.mjs";

export default async function slide05(presentation, ctx) {
  const C = palette();
  const slide = addBase(presentation, ctx, "04 履约流程");
  title(ctx, slide, "从复制仓库ID到付款收货，流程拆成 5 个客户动作", "这一页后续可替换成小程序真实截图流程页。");
  const steps = [
    ["登录小程序", "点击“我的”登录，进入个人中心"],
    ["复制仓库地址ID", "ID必须保留，用于仓库识别客户账户"],
    ["通知取货/快递入仓", "100kg以上可免费取货，低于100kg收费；也可快递到仓库"],
    ["提交打包", "采购到齐后填写收货人信息，姓名需与护照一致"],
    ["付款等待收货", "仓库打包完成后，客户点击付款并等待邮局取货"],
  ];
  const startX = 78, y = 300, gap = 38, boxW = 198;
  for (let i = 0; i < steps.length; i += 1) {
    const s = steps[i];
    const x = startX + i * (boxW + gap);
    ctx.addShape(slide, { x, y, w: boxW, h: 192, fill: C.white, line: ctx.line(C.line, 1) });
    ctx.addShape(slide, { x: x + 18, y: y - 45, w: 56, h: 56, fill: i === 3 ? C.red : C.green, line: ctx.line("transparent", 0), geometry: "ellipse" });
    ctx.addText(slide, { text: String(i + 1), x: x + 18, y: y - 33, w: 56, h: 30, fontSize: 22, bold: true, color: C.white, align: "center", typeface: "Microsoft YaHei" });
    ctx.addText(slide, { text: s[0], x: x + 18, y: y + 26, w: boxW - 36, h: 30, fontSize: 18, bold: true, color: C.ink, typeface: "Microsoft YaHei" });
    ctx.addText(slide, { text: s[1], x: x + 18, y: y + 70, w: boxW - 36, h: 86, fontSize: 12.5, color: C.muted, typeface: "Microsoft YaHei" });
    if (i < steps.length - 1) {
      await ctx.addLucideIcon(slide, { icon: "ArrowRight", x: x + boxW + 5, y: y + 72, w: 30, h: 30, color: C.green, strokeWidth: 2 });
    }
  }
  ctx.addShape(slide, { x: 130, y: 555, w: 1020, h: 54, fill: C.soft, line: ctx.line(C.line, 1) });
  ctx.addText(slide, { text: "关键提醒：俄罗斯邮局取货时，收货人姓名必须与护照真实姓名一致；地址、邮编、姓名错误可能影响通关和取货。", x: 158, y: 571, w: 960, h: 24, fontSize: 14, bold: true, color: C.red, typeface: "Microsoft YaHei" });
  return slide;
}
