import { addBase, title, card, palette } from "./common.mjs";

export default async function slide08(presentation, ctx) {
  const C = palette();
  const slide = addBase(presentation, ctx, "07 风险说明");
  title(ctx, slide, "把关键限制前置，减少售后争议", "营销页要敢讲规则：姓名、申报、保价、禁寄和赔偿边界。");
  card(ctx, slide, "保价", "按申报外币价值折算人民币声明价值，最高不超过2万元；最低保价费10元。", 70, 218, 260, 210, C.green);
  card(ctx, slide, "保险费率", "30美金/公斤以内按1%；30-50美金/公斤按2%；50-100美金/公斤按3%。", 360, 218, 260, 210, C.gold);
  card(ctx, slide, "赔偿边界", "保价邮件按保价金额/比例赔偿；未保价最高不超过已收取资费；因我司原因延误每件赔偿资费50%。", 650, 218, 260, 210, C.red);
  card(ctx, slide, "索赔与通关", "寄件人需正确填写邮编、地址与收件人姓名；自交寄日起60日内提出索赔。", 940, 218, 260, 210, "#4A6785");
  ctx.addShape(slide, { x: 90, y: 500, w: 1100, h: 86, fill: C.dark, line: ctx.line(C.dark, 0) });
  ctx.addText(slide, { text: "特别提示", x: 128, y: 524, w: 110, h: 24, fontSize: 16, bold: true, color: C.gold, typeface: "Microsoft YaHei" });
  ctx.addText(slide, { text: "TIR电商包裹有品名限制，服装/鞋类占比、军品、无人机、电子烟、液体粉末、药品、电子设备、知名IP等需提前核验。", x: 242, y: 524, w: 880, h: 32, fontSize: 15, color: C.white, typeface: "Microsoft YaHei" });
  return slide;
}
