import { addBase, title, card, palette } from "./common.mjs";

export default async function slide02(presentation, ctx) {
  const C = palette();
  const slide = addBase(presentation, ctx, "01 市场切入");
  title(ctx, slide, "把俄罗斯个人购物集运做成“下单后等收货”的简单体验", "核心不是单条运价，而是让客户知道：寄得到、算得清、流程有人管。");
  card(ctx, slide, "客户痛点", "个人海淘/采购分散，包裹多、渠道不确定；俄文地址、邮编、护照姓名与海关规则容易出错；客户需要清晰价格与可预期时效。", 62, 214, 342, 250, C.red);
  card(ctx, slide, "产品承诺", "俄罗斯境内邮政取货，覆盖全俄；个人购物供个人使用、价值低于200美金正常无关税；小程序统一下单与状态流转。", 469, 214, 342, 250, C.green);
  card(ctx, slide, "增长抓手", "用“5%好友返还”把老客户变成获客入口：分享小程序、查看推广订单与返点明细、可提现金额直接提现。", 876, 214, 342, 250, C.gold);
  ctx.addShape(slide, { x: 100, y: 535, w: 1060, h: 78, fill: C.soft, line: ctx.line(C.line, 1) });
  ctx.addText(slide, { text: "一句话销售主张", x: 132, y: 552, w: 160, h: 24, fontSize: 13, color: C.green, bold: true, typeface: "Microsoft YaHei" });
  ctx.addText(slide, { text: "中国仓库合包发出，俄罗斯邮局取货；轻小件走邮政陆运控成本，急件走航空/特快，电商批量走TIR。", x: 132, y: 580, w: 960, h: 26, fontSize: 18, bold: true, color: C.ink, typeface: "Microsoft YaHei" });
  return slide;
}
