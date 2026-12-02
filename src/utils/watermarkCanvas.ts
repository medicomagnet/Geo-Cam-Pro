import { WatermarkConfig, WatermarkPayload } from '../types';

function wrapText(
  ctx: CanvasRenderingContext2D,
  text: string,
  maxWidth: number
): string[] {
  if (!text) return [];
  const words = text.split(/\s+/);
  const lines: string[] = [];
  let current = '';

  for (const word of words) {
    const candidate = current ? `${current} ${word}` : word;
    if (ctx.measureText(candidate).width <= maxWidth) {
      current = candidate;
    } else {
      if (current) lines.push(current);
      current = word;
    }
  }
  if (current) lines.push(current);
  return lines;
}

function drawRoundedRect(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  w: number,
  h: number,
  r: number
) {
  const radius = Math.min(r, w / 2, h / 2);
  ctx.beginPath();
  ctx.moveTo(x + radius, y);
  ctx.arcTo(x + w, y, x + w, y + h, radius);
  ctx.arcTo(x + w, y + h, x, y + h, radius);
  ctx.arcTo(x, y + h, x, y, radius);
  ctx.arcTo(x, y, x + w, y, radius);
  ctx.closePath();
}

function drawLocationPin(
  ctx: CanvasRenderingContext2D,
  cx: number,
  cy: number,
  size: number,
  color: string
) {
  ctx.save();
  ctx.fillStyle = color;
  const r = size * 0.36;
  const topY = cy - size * 0.12;
  const tipY = cy + size * 0.48;

  ctx.beginPath();
  ctx.moveTo(cx, tipY);
  ctx.bezierCurveTo(cx - r * 1.1, cy + size * 0.1, cx - r, topY, cx - r, topY);
  ctx.arc(cx, topY, r, Math.PI, 0, false);
  ctx.bezierCurveTo(cx + r, topY, cx + r * 1.1, cy + size * 0.1, cx, tipY);
  ctx.closePath();
  ctx.fill();

  ctx.fillStyle = '#0b1210';
  ctx.beginPath();
  ctx.arc(cx, topY, r * 0.38, 0, Math.PI * 2);
  ctx.fill();
  ctx.restore();
}

export function burnWatermarkOnCanvas(
  canvas: HTMLCanvasElement,
  payload: WatermarkPayload,
  config: WatermarkConfig
): void {
  const ctx = canvas.getContext('2d');
  if (!ctx) return;

  const w = canvas.width;
  const h = canvas.height;
  const scale = Math.min(w, h) / 1080;
  const fontMul = config.fontSize === 'small' ? 0.85 : config.fontSize === 'large' ? 1.2 : 1.0;
  const s = scale * fontMul;

  const isLight = config.cardStyle === 'light';
  const isTransparent = config.cardStyle === 'transparent';
  const bgAlpha =
    config.template === 'clean_text_overlay'
      ? 0
      : isTransparent
      ? config.opacity * 0.35
      : config.opacity;

  const bgRgba = isLight
    ? `rgba(248, 251, 249, ${bgAlpha})`
    : `rgba(11, 18, 16, ${bgAlpha})`;

  const primaryText =
    isLight && config.template !== 'clean_text_overlay' ? '#121c18' : '#ffffff';
  const secondaryText =
    isLight && config.template !== 'clean_text_overlay'
      ? '#3f4944'
      : 'rgba(224, 236, 231, 0.92)';
  const accentColor =
    isLight && config.template !== 'clean_text_overlay' ? '#0b6e4f' : '#5ee2b3';

  const metaLine = [
    config.showDateTime ? payload.dateTimeText : '',
    config.showCoordinates ? payload.coordinatesText : '',
    config.showAccuracy ? payload.accuracyText : '',
  ]
    .filter(Boolean)
    .join('  •  ');

  const margin = 28 * scale;
  const padH = 24 * scale;
  const padV = 20 * scale;

  ctx.textBaseline = 'top';

  if (config.template === 'clean_text_overlay') {
    ctx.save();
    ctx.shadowColor = 'rgba(0,0,0,0.92)';
    ctx.shadowBlur = 7 * scale;
    ctx.shadowOffsetX = 2 * scale;
    ctx.shadowOffsetY = 2 * scale;

    const maxW = w - margin * 2;
    const rows: Array<{ text: string; font: string; color: string; size: number }> = [];

    if (config.showAddress) {
      const sz = Math.round(26 * s);
      ctx.font = `700 ${sz}px "Plus Jakarta Sans", sans-serif`;
      wrapText(ctx, payload.addressText, maxW).forEach((line) =>
        rows.push({ text: line, font: ctx.font, color: '#ffffff', size: sz })
      );
    }
    if (metaLine) {
      const sz = Math.round(21 * s);
      ctx.font = `600 ${sz}px "JetBrains Mono", monospace`;
      wrapText(ctx, metaLine, maxW).forEach((line) =>
        rows.push({ text: line, font: ctx.font, color: '#ffffff', size: sz })
      );
    }
    if (config.showMapsUrl) {
      const sz = Math.round(20 * s);
      ctx.font = `700 ${sz}px "JetBrains Mono", monospace`;
      rows.push({ text: payload.mapsUrlText, font: ctx.font, color: '#a0ffd7', size: sz });
    }
    if (config.showCustomNote && payload.customNote.trim()) {
      const sz = Math.round(22 * s);
      ctx.font = `700 ${sz}px "Plus Jakarta Sans", sans-serif`;
      wrapText(ctx, `Note: ${payload.customNote.trim()}`, maxW).forEach((line) =>
        rows.push({ text: line, font: ctx.font, color: '#ffffff', size: sz })
      );
    }

    const totalH = rows.reduce((acc, r) => acc + r.size * 1.32, 0);
    let y = config.position === 'top' ? margin : h - margin - totalH;
    for (const r of rows) {
      ctx.font = r.font;
      ctx.fillStyle = r.color;
      ctx.fillText(r.text, margin, y);
      y += r.size * 1.32;
    }
    ctx.restore();
    return;
  }

  if (config.template === 'modern_glass_banner') {
    const gap = 24 * scale;
    const usableW = w - padH * 2 - gap;
    const leftW = usableW * 0.54;
    const rightW = usableW * 0.46;

    const addrSz = Math.round(23 * s);
    const noteSz = Math.round(19 * s);
    const rightTitleSz = Math.round(20 * s);
    const rightSubSz = Math.round(18 * s);

    ctx.font = `700 ${addrSz}px "Plus Jakarta Sans", sans-serif`;
    const leftAddrLines = config.showAddress ? wrapText(ctx, payload.addressText, leftW) : [];
    ctx.font = `600 ${noteSz}px "Plus Jakarta Sans", sans-serif`;
    const leftNoteLines =
      config.showCustomNote && payload.customNote.trim()
        ? wrapText(ctx, `Note: ${payload.customNote.trim()}`, leftW)
        : [];

    const rightSubText = [
      config.showCoordinates ? payload.coordinatesText : '',
      config.showAccuracy ? payload.accuracyText : '',
    ]
      .filter(Boolean)
      .join(' • ');

    ctx.font = `600 ${rightSubSz}px "JetBrains Mono", monospace`;
    const rightSubLines = rightSubText ? wrapText(ctx, rightSubText, rightW) : [];

    const leftH =
      leftAddrLines.length * (addrSz * 1.32) + leftNoteLines.length * (noteSz * 1.32);
    const rightH =
      (config.showDateTime ? rightTitleSz * 1.38 : 0) +
      rightSubLines.length * (rightSubSz * 1.32) +
      (config.showMapsUrl ? rightSubSz * 1.32 : 0);

    const boxH = Math.max(leftH, rightH) + padV * 2;
    const top = config.position === 'top' ? 0 : h - boxH;

    ctx.fillStyle = bgRgba;
    ctx.fillRect(0, top, w, boxH);

    // Center divider
    ctx.strokeStyle = accentColor;
    ctx.globalAlpha = 0.4;
    ctx.lineWidth = 2 * scale;
    ctx.beginPath();
    ctx.moveTo(padH + leftW + gap / 2, top + padV);
    ctx.lineTo(padH + leftW + gap / 2, top + boxH - padV);
    ctx.stroke();
    ctx.globalAlpha = 1;

    let ly = top + padV;
    ctx.font = `700 ${addrSz}px "Plus Jakarta Sans", sans-serif`;
    ctx.fillStyle = primaryText;
    for (const line of leftAddrLines) {
      ctx.fillText(line, padH, ly);
      ly += addrSz * 1.32;
    }
    ctx.font = `600 ${noteSz}px "Plus Jakarta Sans", sans-serif`;
    ctx.fillStyle = accentColor;
    for (const line of leftNoteLines) {
      ctx.fillText(line, padH, ly);
      ly += noteSz * 1.32;
    }

    let ry = top + padV;
    ctx.textAlign = 'right';
    const rx = w - padH;
    if (config.showDateTime) {
      ctx.font = `700 ${rightTitleSz}px "JetBrains Mono", monospace`;
      ctx.fillStyle = accentColor;
      ctx.fillText(payload.dateTimeText, rx, ry);
      ry += rightTitleSz * 1.38;
    }
    ctx.font = `500 ${rightSubSz}px "JetBrains Mono", monospace`;
    ctx.fillStyle = secondaryText;
    for (const line of rightSubLines) {
      ctx.fillText(line, rx, ry);
      ry += rightSubSz * 1.32;
    }
    if (config.showMapsUrl) {
      ctx.fillText(payload.mapsUrlText, rx, ry);
    }
    ctx.textAlign = 'left';
    return;
  }

  // Templates 1, 2, 3 (Minimal Professional, Classic Location Card, Compact Corner)
  const isCompact = config.template === 'compact_corner';
  const isClassic = config.template === 'classic_location_card';
  const boxW = isCompact ? Math.min(w - margin * 2, w * 0.72) : w - margin * 2;
  const pinSize = config.template === 'minimal_professional' ? 30 * s : 0;
  const pinGap = pinSize > 0 ? 14 * scale : 0;
  const barW = isClassic ? 9 * scale : 0;
  const barGap = isClassic ? 16 * scale : 0;
  const textMaxW = boxW - padH * 2 - pinSize - pinGap - barW - barGap;

  const titleSz = Math.round((isCompact ? 20 : 25) * s);
  const metaSz = Math.round((isCompact ? 17 : 20) * s);
  const urlSz = Math.round((isCompact ? 16.5 : 18.5) * s);
  const headerSz = Math.round(21 * s);

  const drawRows: Array<{ text: string; font: string; color: string; size: number }> = [];

  if (isClassic) {
    const header = [
      config.showDateTime ? payload.dateTimeText : '',
      config.showAccuracy ? payload.accuracyText : '',
    ]
      .filter(Boolean)
      .join('  •  ');
    if (header) {
      ctx.font = `700 ${headerSz}px "Space Grotesk", sans-serif`;
      drawRows.push({ text: header, font: ctx.font, color: accentColor, size: headerSz });
    }
  }

  if (config.showAddress) {
    ctx.font = `700 ${titleSz}px "Plus Jakarta Sans", sans-serif`;
    wrapText(ctx, payload.addressText, textMaxW).forEach((line) =>
      drawRows.push({ text: line, font: ctx.font, color: primaryText, size: titleSz })
    );
  }

  if (isClassic) {
    if (config.showCoordinates) {
      ctx.font = `500 ${metaSz}px "JetBrains Mono", monospace`;
      wrapText(ctx, payload.coordinatesText, textMaxW).forEach((line) =>
        drawRows.push({ text: line, font: ctx.font, color: secondaryText, size: metaSz })
      );
    }
  } else if (metaLine) {
    ctx.font = `500 ${metaSz}px "JetBrains Mono", monospace`;
    wrapText(ctx, metaLine, textMaxW).forEach((line) =>
      drawRows.push({ text: line, font: ctx.font, color: secondaryText, size: metaSz })
    );
  }

  if (config.showMapsUrl) {
    ctx.font = `600 ${urlSz}px "JetBrains Mono", monospace`;
    drawRows.push({
      text: payload.mapsUrlText,
      font: ctx.font,
      color: isClassic ? secondaryText : accentColor,
      size: urlSz,
    });
  }

  if (config.showCustomNote && payload.customNote.trim()) {
    ctx.font = `600 ${metaSz}px "Plus Jakarta Sans", sans-serif`;
    wrapText(ctx, `Note: ${payload.customNote.trim()}`, textMaxW).forEach((line) =>
      drawRows.push({
        text: line,
        font: ctx.font,
        color: isClassic ? primaryText : accentColor,
        size: metaSz,
      })
    );
  }

  const contentH = drawRows.reduce((acc, r) => acc + r.size * 1.32, 0);
  const boxH = Math.max(contentH + padV * 2, pinSize + padV * 2);

  let actualBoxW = boxW;
  if (isCompact && drawRows.length > 0) {
    let maxMeasured = 0;
    for (const r of drawRows) {
      ctx.font = r.font;
      maxMeasured = Math.max(maxMeasured, ctx.measureText(r.text).width);
    }
    actualBoxW = Math.min(boxW, maxMeasured + padH * 2);
  }

  const top = config.position === 'top' ? margin : h - margin - boxH;
  ctx.fillStyle = bgRgba;
  drawRoundedRect(ctx, margin, top, actualBoxW, boxH, 18 * scale);
  ctx.fill();

  if (config.template === 'minimal_professional') {
    ctx.strokeStyle = accentColor;
    ctx.globalAlpha = 0.35;
    ctx.lineWidth = 2 * scale;
    ctx.stroke();
    ctx.globalAlpha = 1;
    drawLocationPin(
      ctx,
      margin + padH + pinSize / 2,
      top + padV + pinSize / 2,
      pinSize,
      accentColor
    );
  } else if (isClassic) {
    ctx.fillStyle = accentColor;
    drawRoundedRect(
      ctx,
      margin + 12 * scale,
      top + 14 * scale,
      barW,
      boxH - 28 * scale,
      barW / 2
    );
    ctx.fill();
  }

  let y = top + padV;
  const textX = margin + padH + pinSize + pinGap + barW + barGap;
  for (const r of drawRows) {
    ctx.font = r.font;
    ctx.fillStyle = r.color;
    ctx.fillText(r.text, textX, y);
    y += r.size * 1.32;
  }
}

export async function exportCanvasToJpeg(
  canvas: HTMLCanvasElement
): Promise<{ dataUrl: string; byteSize: number }> {
  const blob = await new Promise<Blob>((resolve, reject) => {
    canvas.toBlob(
      (b) => (b ? resolve(b) : reject(new Error('Canvas JPEG export failed'))),
      'image/jpeg',
      0.98
    );
  });

  const dataUrl = await new Promise<string>((resolve, reject) => {
    const reader = new FileReader();
    reader.onloadend = () => resolve(String(reader.result));
    reader.onerror = () => reject(reader.error);
    reader.readAsDataURL(blob);
  });

  return { dataUrl, byteSize: blob.size };
}
