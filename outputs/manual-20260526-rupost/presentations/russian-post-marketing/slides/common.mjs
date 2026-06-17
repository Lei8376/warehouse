const C = {
  ink: "#142033",
  muted: "#5E6D82",
  soft: "#EEF6FF",
  paper: "#F8FBFF",
  green: "#1F5EFF",
  green2: "#0F8FCF",
  red: "#D64545",
  gold: "#7AA7FF",
  line: "#D8E5F4",
  white: "#FFFFFF",
  dark: "#0B1F3A",
};

const font = "Microsoft YaHei";

export function addBase(presentation, ctx, section = "") {
  const slide = presentation.slides.add();
  ctx.addShape(slide, { x: 0, y: 0, w: ctx.W, h: ctx.H, fill: C.paper });
  ctx.addShape(slide, { x: 0, y: 0, w: 14, h: ctx.H, fill: C.green });
  if (section) {
    ctx.addText(slide, {
      text: section,
      x: 52,
      y: 30,
      w: 360,
      h: 26,
      fontSize: 13,
      color: C.green,
      bold: true,
      typeface: font,
    });
  }
  ctx.addText(slide, {
    text: "俄罗斯邮局-集运（全俄）",
    x: 1040,
    y: 30,
    w: 170,
    h: 24,
    fontSize: 11,
    color: C.muted,
    align: "right",
    typeface: font,
  });
  return slide;
}

export function title(ctx, slide, text, sub = "") {
  ctx.addText(slide, {
    text,
    x: 52,
    y: 66,
    w: 760,
    h: 86,
    fontSize: 33,
    bold: true,
    color: C.ink,
    typeface: font,
  });
  if (sub) {
    ctx.addText(slide, {
      text: sub,
      x: 54,
      y: 154,
      w: 760,
      h: 38,
      fontSize: 16,
      color: C.muted,
      typeface: font,
    });
  }
}

export function pill(ctx, slide, text, x, y, w, color = C.green) {
  ctx.addShape(slide, { x, y, w, h: 32, fill: color, line: ctx.line(color, 0) });
  ctx.addText(slide, {
    text,
    x: x + 14,
    y: y + 6,
    w: w - 28,
    h: 20,
    fontSize: 12,
    color: C.white,
    bold: true,
    align: "center",
    typeface: font,
  });
}

export function metric(ctx, slide, value, label, x, y, w = 170, accent = C.green) {
  ctx.addShape(slide, { x, y, w, h: 116, fill: C.white, line: ctx.line(C.line, 1) });
  ctx.addShape(slide, { x, y, w: 6, h: 116, fill: accent, line: ctx.line(accent, 0) });
  ctx.addText(slide, { text: value, x: x + 22, y: y + 22, w: w - 36, h: 38, fontSize: 28, bold: true, color: accent, typeface: font });
  ctx.addText(slide, { text: label, x: x + 22, y: y + 68, w: w - 36, h: 34, fontSize: 12.5, color: C.muted, typeface: font });
}

export function card(ctx, slide, heading, body, x, y, w, h, accent = C.green) {
  ctx.addShape(slide, { x, y, w, h, fill: C.white, line: ctx.line(C.line, 1) });
  ctx.addShape(slide, { x, y, w, h: 7, fill: accent, line: ctx.line(accent, 0) });
  ctx.addText(slide, { text: heading, x: x + 22, y: y + 22, w: w - 44, h: 34, fontSize: 18, bold: true, color: C.ink, typeface: font });
  ctx.addText(slide, { text: body, x: x + 22, y: y + 62, w: w - 44, h: h - 78, fontSize: 13, color: C.muted, typeface: font });
}

export function footnote(ctx, slide, text) {
  ctx.addText(slide, {
    text,
    x: 54,
    y: 682,
    w: 860,
    h: 20,
    fontSize: 9.5,
    color: "#7B8780",
    typeface: font,
  });
}

export function phonePlaceholder(ctx, slide, label, x, y, w, h) {
  ctx.addShape(slide, { x, y, w, h, fill: C.white, line: ctx.line(C.ink, 1.4) });
  ctx.addShape(slide, { x: x + 8, y: y + 8, w: w - 16, h: 24, fill: C.soft, line: ctx.line(C.soft, 0) });
  ctx.addText(slide, { text: "截图占位", x: x + 10, y: y + h / 2 - 14, w: w - 20, h: 22, fontSize: 13, color: C.muted, align: "center", typeface: font });
  ctx.addText(slide, { text: label, x, y: y + h + 10, w, h: 34, fontSize: 12, color: C.ink, align: "center", typeface: font });
}

export function palette() {
  return C;
}
