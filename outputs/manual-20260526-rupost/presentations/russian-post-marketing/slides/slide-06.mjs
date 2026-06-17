import { addBase, title, phonePlaceholder, palette } from "./common.mjs";

export default async function slide06(presentation, ctx) {
  const C = palette();
  const slide = addBase(presentation, ctx, "05 小程序页面占位");
  title(ctx, slide, "小程序截图建议按“下单闭环”展示，而不是只放首页", "你后续补图时，优先补这些页面，客户会更容易理解怎么操作。");
  const labels = ["个人中心登录", "仓库地址ID", "提交打包", "填写收货人", "付款/订单状态"];
  labels.forEach((label, i) => phonePlaceholder(ctx, slide, label, 82 + i * 235, 220, 150, 270));
  ctx.addShape(slide, { x: 90, y: 600, w: 1100, h: 54, fill: C.white, line: ctx.line(C.line, 1) });
  ctx.addText(slide, { text: "替换建议", x: 118, y: 616, w: 90, h: 22, fontSize: 13, color: C.green, bold: true, typeface: "Microsoft YaHei" });
  ctx.addText(slide, { text: "每张截图只讲一个动作，旁边保留简短说明；不要把完整价目表塞进截图流程页。", x: 212, y: 616, w: 780, h: 24, fontSize: 14, color: C.ink, typeface: "Microsoft YaHei" });
  return slide;
}
