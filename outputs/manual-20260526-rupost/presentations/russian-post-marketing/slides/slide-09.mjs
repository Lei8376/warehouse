import { addBase, title, palette } from "./common.mjs";

export default async function slide09(presentation, ctx) {
  const C = palette();
  const slide = addBase(presentation, ctx, "08 选线话术");
  title(ctx, slide, "销售可以用“三问一选”快速推荐线路", "降低客户决策成本，也减少客服反复解释完整价目表。");
  const qs = [
    ["问重量", "轻小件0.5kg起，5kg以上关注TIR是否更合适"],
    ["问时效", "不急走陆运；10-15天走航空；急件走特快"],
    ["问品类", "普货、敏感货、电商包裹、禁寄品分别处理"],
  ];
  qs.forEach((q, i) => {
    const x = 95 + i * 375;
    ctx.addShape(slide, { x, y: 230, w: 320, h: 180, fill: C.white, line: ctx.line(C.line, 1) });
    ctx.addText(slide, { text: q[0], x: x + 28, y: 258, w: 180, h: 34, fontSize: 24, bold: true, color: i === 1 ? C.red : C.green, typeface: "Microsoft YaHei" });
    ctx.addText(slide, { text: q[1], x: x + 28, y: 310, w: 250, h: 54, fontSize: 14, color: C.muted, typeface: "Microsoft YaHei" });
  });
  const rows = [
    ["追求低价", "国际陆运包裹", "22-28天，0.5kg低门槛"],
    ["追求平衡", "国际航空包裹", "10-15天，适合更快的个人包裹"],
    ["追求速度", "国际航空特快", "1-2天，适合急件"],
    ["电商/批量", "TIR陆运包裹", "15-22天，5kg起，注意禁寄品"],
  ];
  rows.forEach((r, i) => {
    const y = 470 + i * 44;
    ctx.addShape(slide, { x: 150, y, w: 980, h: 38, fill: i % 2 ? "#F7FAF8" : C.white, line: ctx.line(C.line, 1) });
    ctx.addText(slide, { text: r[0], x: 175, y: y + 9, w: 180, h: 20, fontSize: 13, bold: true, color: C.ink, typeface: "Microsoft YaHei" });
    ctx.addText(slide, { text: r[1], x: 385, y: y + 9, w: 220, h: 20, fontSize: 13, bold: true, color: C.green, typeface: "Microsoft YaHei" });
    ctx.addText(slide, { text: r[2], x: 640, y: y + 9, w: 430, h: 20, fontSize: 13, color: C.muted, typeface: "Microsoft YaHei" });
  });
  return slide;
}
