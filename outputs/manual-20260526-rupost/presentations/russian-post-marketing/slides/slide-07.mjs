import { addBase, title, palette } from "./common.mjs";

export default async function slide07(presentation, ctx) {
  const C = palette();
  const slide = addBase(presentation, ctx, "06 推广返利");
  title(ctx, slide, "5% 推广返还，把客户分享变成持续获客入口", "适合在朋友圈、社群、采购群和留学生/华人社群传播。");
  const nodes = [
    ["老客户", 150, 330, C.green],
    ["分享小程序", 390, 230, C.gold],
    ["朋友下单", 635, 330, C.green2],
    ["5%返还到账户", 885, 230, C.red],
    ["提现/复购", 1010, 430, C.green],
  ];
  nodes.forEach(async () => {});
  for (const [text, x, y, color] of nodes) {
    ctx.addShape(slide, { x, y, w: 150, h: 82, fill: color, line: ctx.line(color, 0) });
    ctx.addText(slide, { text, x: x + 12, y: y + 25, w: 126, h: 28, fontSize: 16, bold: true, color: C.white, align: "center", typeface: "Microsoft YaHei" });
  }
  const arrows = [
    [304, 354, 70, 30],
    [546, 277, 70, 95],
    [790, 354, 76, -70],
    [958, 314, 74, 106],
  ];
  for (const [x, y, w, h] of arrows) {
    await ctx.addLucideIcon(slide, { icon: "ArrowRight", x, y, w: 44, h: 44, color: C.ink, strokeWidth: 1.8 });
  }
  ctx.addShape(slide, { x: 120, y: 538, w: 1040, h: 88, fill: C.soft, line: ctx.line(C.line, 1) });
  ctx.addText(slide, { text: "页面组合建议：个人中心 → 我的推广好友 → 推广订单明细/返点明细 → 海报推广链接 → 可提现金额。", x: 152, y: 562, w: 930, h: 25, fontSize: 16, bold: true, color: C.ink, typeface: "Microsoft YaHei" });
  ctx.addText(slide, { text: "销售话术：寄包裹本身是刚需，返利机制让客户愿意把小程序分享给身边同样需要寄俄罗斯的人。", x: 152, y: 592, w: 930, h: 24, fontSize: 13, color: C.muted, typeface: "Microsoft YaHei" });
  return slide;
}
