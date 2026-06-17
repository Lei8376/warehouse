import { addBase, title, palette, footnote } from "./common.mjs";

export default async function slide03(presentation, ctx) {
  const C = palette();
  const slide = addBase(presentation, ctx, "02 产品矩阵");
  title(ctx, slide, "四条线路覆盖从低价到极速的不同寄送场景", "销售时先问客户：要省钱、要更快、还是电商包税/批量需求。");
  const rows = [
    ["国际陆运包裹", "22-28天", "0.5kg起", "32.5元起", "个人购物、价格敏感、轻小件"],
    ["国际航空包裹", "10-15天", "0.5kg起", "57.5元起", "要更快但仍关注成本"],
    ["国际航空特快", "1-2天", "0.5kg起", "100元起", "急件、样品、时间敏感"],
    ["TIR陆运包裹", "15-22天", "5kg起", "150元起", "电商包裹包税、市场取货"],
  ];
  const x = 70, y = 210, w = 1140;
  const cols = [245, 170, 150, 160, 415];
  const headers = ["线路", "参考时效", "计费起点", "价格入口", "推荐场景"];
  let cx = x;
  headers.forEach((h, i) => {
    ctx.addShape(slide, { x: cx, y, w: cols[i], h: 46, fill: C.green, line: ctx.line(C.white, 1) });
    ctx.addText(slide, { text: h, x: cx + 14, y: y + 13, w: cols[i] - 28, h: 20, fontSize: 13, bold: true, color: C.white, typeface: "Microsoft YaHei" });
    cx += cols[i];
  });
  rows.forEach((r, ri) => {
    cx = x;
    r.forEach((v, i) => {
      ctx.addShape(slide, { x: cx, y: y + 46 + ri * 76, w: cols[i], h: 76, fill: ri % 2 ? "#F7FAF8" : C.white, line: ctx.line(C.line, 1) });
      ctx.addText(slide, { text: v, x: cx + 14, y: y + 67 + ri * 76, w: cols[i] - 28, h: 35, fontSize: i === 0 ? 16 : 14, bold: i === 0 || i === 3, color: i === 3 ? C.red : C.ink, typeface: "Microsoft YaHei" });
      cx += cols[i];
    });
  });
  footnote(ctx, slide, "价格与时效来自原始报价表；实际承运以货物品类、查验、当地派送/取货安排为准。");
  return slide;
}
