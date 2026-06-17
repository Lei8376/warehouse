import { addBase, title, palette, pill } from "./common.mjs";

export default async function slide10(presentation, ctx) {
  const C = palette();
  const slide = addBase(presentation, ctx, "09 后续补充");
  title(ctx, slide, "下一版补齐素材后，可直接变成客户版营销 PPT", "当前初稿已经预留截图、流程、返利和规则说明的位置。");
  const items = [
    ["小程序截图", "登录、仓库ID、提交打包、收货人、付款/订单状态"],
    ["品牌信息", "公司名称、LOGO、客服二维码、联系手机号/微信"],
    ["真实案例", "典型重量报价、到达城市、签收/取货反馈"],
    ["规则确认", "TIR禁寄清单、敏感货询价口径、当地派送费用说明"],
  ];
  items.forEach((it, i) => {
    const x = 100 + (i % 2) * 540;
    const y = 220 + Math.floor(i / 2) * 170;
    ctx.addShape(slide, { x, y, w: 470, h: 124, fill: C.white, line: ctx.line(C.line, 1) });
    pill(ctx, slide, String(i + 1), x + 26, y + 28, 42, i === 0 ? C.red : C.green);
    ctx.addText(slide, { text: it[0], x: x + 90, y: y + 28, w: 310, h: 28, fontSize: 20, bold: true, color: C.ink, typeface: "Microsoft YaHei" });
    ctx.addText(slide, { text: it[1], x: x + 90, y: y + 66, w: 330, h: 34, fontSize: 13, color: C.muted, typeface: "Microsoft YaHei" });
  });
  ctx.addShape(slide, { x: 100, y: 590, w: 1080, h: 56, fill: C.green, line: ctx.line(C.green, 0) });
  ctx.addText(slide, { text: "建议下一步：你把小程序步骤截图发来，我把第6页改成真实操作页，并把封底换成正式联系方式。", x: 132, y: 607, w: 970, h: 24, fontSize: 16, bold: true, color: C.white, typeface: "Microsoft YaHei" });
  return slide;
}
