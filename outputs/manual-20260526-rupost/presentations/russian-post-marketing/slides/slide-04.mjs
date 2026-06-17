import { addBase, title, palette, footnote } from "./common.mjs";

export default async function slide04(presentation, ctx) {
  const C = palette();
  const slide = addBase(presentation, ctx, "03 价格感知");
  title(ctx, slide, "用几个典型重量，让客户一眼理解“该选哪条线”", "销售页不需要铺满完整价目表，先用关键重量建立价格锚点。");
  const data = [
    { kg: "0.5kg", land: 32.5, air: 57.5, express: 100, tir: null },
    { kg: "1kg", land: 50, air: 100, express: 150, tir: null },
    { kg: "5kg", land: 190, air: null, express: 550, tir: 150 },
    { kg: "10kg", land: 350, air: null, express: 1050, tir: 300 },
    { kg: "20kg", land: 670, air: null, express: 2050, tir: 600 },
    { kg: "30kg", land: 990, air: null, express: 3050, tir: 900 },
  ];
  const x0 = 100, y0 = 592, plotH = 310, groupW = 160, max = 3050;
  const colors = { land: C.green, air: C.gold, express: C.red, tir: "#4A6785" };
  ctx.addShape(slide, { x: 75, y: 214, w: 1128, h: 420, fill: C.white, line: ctx.line(C.line, 1) });
  ctx.addText(slide, { text: "典型重量价格对比（元）", x: 100, y: 235, w: 300, h: 26, fontSize: 15, bold: true, color: C.ink, typeface: "Microsoft YaHei" });
  ["陆运", "航空", "特快", "TIR"].forEach((name, i) => {
    const key = ["land", "air", "express", "tir"][i];
    ctx.addShape(slide, { x: 930 + i * 62, y: 238, w: 12, h: 12, fill: colors[key], line: ctx.line(colors[key], 0) });
    ctx.addText(slide, { text: name, x: 947 + i * 62, y: 233, w: 48, h: 20, fontSize: 11, color: C.muted, typeface: "Microsoft YaHei" });
  });
  data.forEach((d, idx) => {
    const gx = x0 + idx * groupW;
    const bars = [
      ["land", d.land],
      ["air", d.air],
      ["express", d.express],
      ["tir", d.tir],
    ];
    bars.forEach(([k, v], bi) => {
      if (!v) return;
      const h = Math.max(8, (v / max) * plotH);
      ctx.addShape(slide, { x: gx + bi * 25, y: y0 - h, w: 18, h, fill: colors[k], line: ctx.line(colors[k], 0) });
      if (idx === 0 || idx === 5 || k === "tir") {
        ctx.addText(slide, { text: String(v), x: gx + bi * 25 - 12, y: y0 - h - 22, w: 46, h: 18, fontSize: 9.5, color: C.muted, align: "center", typeface: "Microsoft YaHei" });
      }
    });
    ctx.addText(slide, { text: d.kg, x: gx - 12, y: y0 + 16, w: 102, h: 22, fontSize: 12, color: C.ink, align: "center", typeface: "Microsoft YaHei" });
  });
  ctx.addText(slide, { text: "价格话术：轻小件突出0.5kg低门槛；5kg以上突出TIR包税入口；急件突出1-2天而不是单价。", x: 105, y: 620, w: 930, h: 24, fontSize: 14, color: C.green, bold: true, typeface: "Microsoft YaHei" });
  footnote(ctx, slide, "航空包裹报价表为部分重量节点报价；完整阶梯价可保留为附录或小程序自动试算。");
  return slide;
}
