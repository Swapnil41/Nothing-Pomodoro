#!/usr/bin/env python3
"""Regenerate drawable-nodpi/widget_pomodoro_preview_image.png using widget layout math."""

from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
FONT = ROOT / "app" / "src" / "main" / "res" / "font" / "ndot_55.ttf"
OUT = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi" / "widget_pomodoro_preview_image.png"

# Slot (57×130 dp) at 3× pixel density — matches PomodoroWidgetLayoutConstants.
SLOT_W_DP = 57.0
SLOT_H_DP = 130.0
DENSITY = 3.0
OUT_W = int(SLOT_W_DP * DENSITY)
OUT_H = int(SLOT_H_DP * DENSITY)
SUPERSAMPLE = 3

RED = (0xD7, 0x19, 0x21, 255)
GREY = (0x25, 0x26, 0x26, 255)
CARD = (0, 0, 0, 0)  # transparent outside pill — matches live widget bitmap
WHITE = (255, 255, 255, 255)

APP_TIMER_FONT_SP = 115.0
APP_TIMER_DIGIT_WIDTH_DP = 70.0
APP_TIMER_ROW_GAP_DP = 0.0
APP_TIMER_WIDGET_SIZE_FRACTION = 0.76
PROGRESS_FRACTION = 1.0 / 3.0


def front_page_timer_scale(pill_width_dp: float, pill_height_dp: float) -> float:
    block_w = APP_TIMER_DIGIT_WIDTH_DP * 2.0
    block_h = APP_TIMER_FONT_SP * 2.0 + APP_TIMER_ROW_GAP_DP
    fit = min(pill_width_dp / block_w, pill_height_dp / block_h)
    return fit * APP_TIMER_WIDGET_SIZE_FRACTION


def dp(value: float, density: float) -> float:
    return value * density


def sp(value: float, density: float) -> float:
    return value * density


def stadium_mask(size: tuple[int, int]) -> Image.Image:
    """Matches PomodoroWidgetRenderer.verticalStadiumPath (addRoundRect, radius = min(w,h)/2)."""
    w, h = size
    cap = min(w, h) / 2.0
    mask = Image.new("L", size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, w - 1, h - 1), radius=cap, fill=255)
    return mask


def draw_digit_row(
    draw: ImageDraw.ImageDraw,
    text: str,
    center_x: float,
    line_top: float,
    digit_width_px: float,
    line_height_px: float,
    font: ImageFont.FreeTypeFont,
    fill: tuple[int, int, int, int],
) -> None:
    total_width = digit_width_px * len(text)
    x = center_x - total_width / 2.0 + digit_width_px / 2.0
    for digit in text:
        bbox = draw.textbbox((0, 0), digit, font=font)
        glyph_w = bbox[2] - bbox[0]
        glyph_h = bbox[3] - bbox[1]
        baseline = line_top + (line_height_px - glyph_h) / 2.0 + glyph_h
        draw.text((x - glyph_w / 2.0, baseline - glyph_h), digit, font=font, fill=fill)
        x += digit_width_px


def render_preview() -> Image.Image:
    render_w = OUT_W * SUPERSAMPLE
    render_h = OUT_H * SUPERSAMPLE
    density = DENSITY * SUPERSAMPLE

    pill_mask = stadium_mask((render_w, render_h))

    img = Image.new("RGBA", (render_w, render_h), CARD)
    img = Image.composite(Image.new("RGBA", (render_w, render_h), RED), img, pill_mask)

    progress_h = int(render_h * PROGRESS_FRACTION)
    top_mask = Image.new("L", (render_w, render_h), 0)
    ImageDraw.Draw(top_mask).rectangle([0, 0, render_w, progress_h], fill=255)
    progress_mask = ImageChops.multiply(pill_mask, top_mask)
    img = Image.composite(Image.new("RGBA", (render_w, render_h), GREY), img, progress_mask)

    scale = front_page_timer_scale(SLOT_W_DP, SLOT_H_DP)
    font_sp = APP_TIMER_FONT_SP * scale
    font_px = max(1, int(sp(font_sp, density)))
    digit_width_px = dp(APP_TIMER_DIGIT_WIDTH_DP * scale, density)
    row_gap_px = dp(APP_TIMER_ROW_GAP_DP, density)
    line_height_px = sp(font_sp, density)
    stack_height = line_height_px * 2.0 + row_gap_px
    center_x = render_w / 2.0
    y_top = max(0.0, (render_h - stack_height) / 2.0)

    font = ImageFont.truetype(str(FONT), size=font_px)
    timer_layer = Image.new("RGBA", (render_w, render_h), (0, 0, 0, 0))
    draw = ImageDraw.Draw(timer_layer)
    draw_digit_row(draw, "25", center_x, y_top, digit_width_px, line_height_px, font, WHITE)
    y_top += line_height_px + row_gap_px
    draw_digit_row(draw, "00", center_x, y_top, digit_width_px, line_height_px, font, WHITE)
    img = Image.alpha_composite(img, timer_layer)

    if SUPERSAMPLE > 1:
        img = img.resize((OUT_W, OUT_H), Image.Resampling.LANCZOS)
    return img


def main() -> None:
    if not FONT.is_file():
        raise SystemExit(f"Missing font: {FONT}")
    OUT.parent.mkdir(parents=True, exist_ok=True)
    preview = render_preview()
    preview.save(OUT, optimize=True)
    print(f"Wrote {OUT} ({preview.size[0]}x{preview.size[1]})")


if __name__ == "__main__":
    main()
