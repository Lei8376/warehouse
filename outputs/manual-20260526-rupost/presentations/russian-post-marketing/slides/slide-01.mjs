import { addBase, metric, palette } from "./common.mjs";

export default async function slide01(presentation, ctx) {
  const C = palette();
  const slide = addBase(presentation, ctx);
  ctx.addShape(slide, { x: 0, y: 0, w: ctx.W, h: ctx.H, fill: C.dark });
  ctx.addShape(slide, { x: 0, y: 0, w: 14, h: ctx.H, fill: C.red });
  ctx.addShape(slide, { x: 820, y: 0, w: 460, h: ctx.H, fill: C.green });
  ctx.addShape(slide, { x: 900, y: 112, w: 260, h: 260, fill: "#FFFFFF20", line: ctx.line("#FFFFFF20", 0), geometry: "ellipse" });
  ctx.addShape(slide, { x: 962, y: 174, w: 136, h: 136, fill: "#FFFFFF22", line: ctx.line("#FFFFFF22", 0), geometry: "ellipse" });
  await ctx.addLucideIcon(slide, { icon: "PackageCheck", x: 974, y: 186, w: 112, h: 112, color: "#FFFFFF", strokeWidth: 1.6 });
  ctx.addText(slide, { text: "俄罗斯全境邮政集运解决方案", x: 62, y: 102, w: 705, h: 96, fontSize: 40, bold: true, color: C.white, typeface: "Microsoft YaHei" });
  ctx.addText(slide, { text: "小程序下单 · 邮局取货 · 多线路选择 · 推广返利", x: 64, y: 216, w: 620, h: 34, fontSize: 18, color: "#DCE8E1", typeface: "Microsoft YaHei" });
  ctx.addShape(slide, { x: 64, y: 292, w: 578, h: 1.5, fill: "#FFFFFF44" });
  ctx.addText(slide, { text: "面向在俄个人购物、电商包裹与跨境集运客户，提供从中国仓库入库、合包、付款到俄罗斯境内邮政取货的一站式体验。", x: 64, y: 322, w: 610, h: 74, fontSize: 18, color: "#F3F8F5", typeface: "Microsoft YaHei" });
  metric(ctx, slide, "0.5kg", "起寄重量，陆运低至32.5元", 64, 468, 180, C.red);
  metric(ctx, slide, "4条", "陆运 / 航空 / 特快 / TIR", 270, 468, 180, C.gold);
  metric(ctx, slide, "5%", "小程序好友推广返还", 476, 468, 180, C.green2);
  ctx.addText(slide, { text: "营销 PPT 初稿", x: 928, y: 462, w: 210, h: 36, fontSize: 22, bold: true, color: C.white, align: "center", typeface: "Microsoft YaHei" });
  ctx.addText(slide, { text: "后续替换小程序截图与品牌素材", x: 905, y: 506, w: 260, h: 26, fontSize: 14, color: "#DCE8E1", align: "center", typeface: "Microsoft YaHei" });
  return slide;
}
