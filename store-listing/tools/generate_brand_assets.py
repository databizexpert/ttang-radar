#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
땡처리 레이더 (TtangRadar) 브랜드 에셋 생성 스크립트 (Python + Pillow)

생성 파일
  · store-listing/images/icon_512.png                 512×512 고해상도 앱 아이콘
  · store-listing/images/feature_graphic_1024x500.png 피처 그래픽
  · store-listing/images/screenshot_01~03.png         스토어 스크린샷 목업 (1080×1920)
  · app/src/main/res/mipmap-*/ic_launcher*.png        런처 아이콘 (레거시 + 어댑티브 전경)

사용법
  python3 store-listing/tools/generate_brand_assets.py
"""
import os
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
PROJECT = os.path.abspath(os.path.join(HERE, "..", ".."))
IMAGES = os.path.join(PROJECT, "store-listing", "images")
RES = os.path.join(PROJECT, "app", "src", "main", "res")
FONTS = "/workspace/Pickl_Workspace/_assets/fonts"

F_EXTRA = os.path.join(FONTS, "NanumGothic-ExtraBold.ttf")
F_BOLD = os.path.join(FONTS, "NotoSansKR-Bold.ttf")
F_REG = os.path.join(FONTS, "NotoSansKR-Regular.ttf")

NAVY_TOP = (20, 24, 31)
NAVY_BOTTOM = (35, 46, 62)
RED = (217, 56, 58)
RED_LIGHT = (232, 82, 80)
WHITE = (255, 255, 255)
TEXT_DARK = (17, 18, 20)
QUIET = (107, 112, 120)
FAINT = (154, 160, 168)
AMBER = (201, 122, 0)
GREEN = (20, 128, 74)
CARD = (255, 255, 255)
FILL = (240, 242, 245)
GROUND = (246, 247, 249)


def font(path, size):
    return ImageFont.truetype(path, int(size))


def vgradient(w, h, top, bottom):
    img = Image.new("RGB", (w, h), top)
    d = ImageDraw.Draw(img)
    for y in range(h):
        t = y / max(1, h - 1)
        d.line([(0, y), (w, y)], fill=(
            int(top[0] + (bottom[0] - top[0]) * t),
            int(top[1] + (bottom[1] - top[1]) * t),
            int(top[2] + (bottom[2] - top[2]) * t),
        ))
    return img.convert("RGBA")


def draw_text_center(draw, box, text, fnt, fill):
    x0, y0, x1, y1 = box
    bb = draw.textbbox((0, 0), text, font=fnt)
    tw, th = bb[2] - bb[0], bb[3] - bb[1]
    tx = x0 + (x1 - x0 - tw) / 2 - bb[0]
    ty = y0 + (y1 - y0 - th) / 2 - bb[1]
    draw.text((tx, ty), text, font=fnt, fill=fill)


def draw_radar(layer, cx, cy, size, strength=1.0, sweep=True):
    """원형 레이더 링 + 레드 스윕 웨지를 그린다 (RGBA 레이어)."""
    d = ImageDraw.Draw(layer, "RGBA")
    for i, frac in enumerate([0.16, 0.26, 0.36, 0.46, 0.56]):
        r = size * frac
        alpha = int(max(8, 40 - i * 6) * strength)
        d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=(255, 255, 255, alpha),
                  width=max(2, int(size * 0.011)))
    if sweep:
        r = size * 0.56
        d.pieslice([cx - r, cy - r, cx + r, cy + r], start=-95, end=-30,
                   fill=(217, 56, 58, int(34 * strength)))
        d.line([(cx, cy), (cx + r * 0.93, cy - r * 0.50)],
               fill=(217, 56, 58, int(120 * strength)), width=max(2, int(size * 0.008)))


def draw_tag(layer_size, tag_w, tag_h, text, text_size, angle=-18):
    """가격표(땡 태그) 레이어를 반환한다. 중앙 정렬, 구멍 펀칭 포함."""
    S = layer_size
    tag = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(tag)
    x0 = (S - tag_w) / 2
    y0 = (S - tag_h) / 2
    x1, y1 = x0 + tag_w, y0 + tag_h
    radius = int(tag_h * 0.28)

    # 그림자
    shadow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    sd.rounded_rectangle([x0 + tag_h * 0.04, y0 + tag_h * 0.09, x1 + tag_h * 0.04, y1 + tag_h * 0.09],
                         radius=radius, fill=(0, 0, 0, 90))
    shadow = shadow.rotate(angle, resample=Image.BICUBIC, center=(S / 2, S / 2))

    # 태그 본체 (레드 그라데이션)
    body = Image.new("RGB", (int(tag_w), int(tag_h)), RED)
    bd = ImageDraw.Draw(body)
    for y in range(int(tag_h)):
        t = y / max(1, tag_h - 1)
        bd.line([(0, y), (int(tag_w), y)], fill=(
            int(RED_LIGHT[0] + (RED[0] - RED_LIGHT[0]) * t),
            int(RED_LIGHT[1] + (RED[1] - RED_LIGHT[1]) * t),
            int(RED_LIGHT[2] + (RED[2] - RED_LIGHT[2]) * t),
        ))
    mask = Image.new("L", (int(tag_w), int(tag_h)), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, tag_w - 1, tag_h - 1], radius=radius, fill=255)
    tag.paste(body, (int(x0), int(y0)), mask)

    # 구멍 펀칭 (오른쪽 끝)
    hr = tag_h * 0.085
    hx = x1 - tag_h * 0.22
    hy = (y0 + y1) / 2
    d.ellipse([hx - hr, hy - hr, hx + hr, hy + hr], fill=(0, 0, 0, 0))
    d.ellipse([hx - hr - 2, hy - hr - 2, hx + hr + 2, hy + hr + 2],
              outline=(255, 255, 255, 110), width=max(1, int(tag_h * 0.018)))

    # 텍스트 (구멍 왼쪽 영역 중앙)
    tf = font(F_EXTRA, text_size)
    draw_text_center(d, (x0, y0, hx - hr * 0.4, y1), text, tf, (255, 255, 255, 255))
    return tag.rotate(angle, resample=Image.BICUBIC, center=(S / 2, S / 2)), shadow


def make_icon(size=512, with_bg=True, safe_scale=1.0):
    """앱 아이콘 이미지 (RGBA)."""
    if with_bg:
        img = vgradient(size, size, NAVY_TOP, NAVY_BOTTOM)
    else:
        img = Image.new("RGBA", (size, size), (0, 0, 0, 0))

    radar = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw_radar(radar, size / 2, size / 2, size, strength=1.0)
    img.alpha_composite(radar)

    tag_w = size * 0.60 * safe_scale
    tag_h = size * 0.375 * safe_scale
    text_size = size * 0.215 * safe_scale
    tag, shadow = draw_tag(size, tag_w, tag_h, "땡", text_size, angle=-18)
    img.alpha_composite(shadow)
    img.alpha_composite(tag)
    return img


def rounded(img, radius):
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, img.size[0] - 1, img.size[1] - 1], radius=radius, fill=255)
    out = img.copy()
    out.putalpha(mask)
    return out


def circle_mask(img):
    mask = Image.new("L", img.size, 0)
    d = ImageDraw.Draw(mask)
    d.ellipse([0, 0, img.size[0] - 1, img.size[1] - 1], fill=255)
    out = img.copy()
    out.putalpha(mask)
    return out


def pill(draw, x, y, text, fnt, fg, bg, pad_x=16, pad_y=8):
    bb = draw.textbbox((0, 0), text, font=fnt)
    tw, th = bb[2] - bb[0], bb[3] - bb[1]
    w, h = tw + pad_x * 2, th + pad_y * 2
    draw.rounded_rectangle([x, y, x + w, y + h], radius=h // 2, fill=bg)
    draw.text((x + pad_x - bb[0], y + pad_y - bb[1]), text, font=fnt, fill=fg)
    return x + w


# ─────────────────────────────────────────────────────────────────────────────
# 1) 512 아이콘 · 피처 그래픽
# ─────────────────────────────────────────────────────────────────────────────

def build_icon():
    icon = make_icon(512).convert("RGB")
    icon.save(os.path.join(IMAGES, "icon_512.png"), "PNG", optimize=True)
    return icon


def build_feature_graphic(icon512):
    W, H = 1024, 500
    img = vgradient(W, H, (16, 19, 25), (29, 40, 54))
    radar = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    draw_radar(radar, 860, 250, 900, strength=1.0)
    img.alpha_composite(radar)

    # 오른쪽 딜 카드 3장
    cards = [
        ("해외숙소 3성+", "도쿄 5성 스위트", "1,024,501원", "-40%"),
        ("국내숙소 3성+", "휘닉스 평창 조식 포함", "379,000원", "-28%"),
        ("입장권", "에버랜드 자유이용권", "31,200원", "-52%"),
    ]
    cx, cw, ch, gap, top = 684, 300, 108, 16, 60
    for i, (cat, title, price, disc) in enumerate(cards):
        y = top + i * (ch + gap)
        card = Image.new("RGBA", (cw, ch), (0, 0, 0, 0))
        cd = ImageDraw.Draw(card, "RGBA")
        cd.rounded_rectangle([0, 0, cw - 1, ch - 1], radius=20, fill=(255, 255, 255, 245))
        pill(cd, 16, 12, cat, font(F_BOLD, 13), (107, 112, 120), FILL, pad_x=10, pad_y=4)
        cd.text((16, 40), title, font=font(F_BOLD, 19), fill=TEXT_DARK)
        cd.text((16, 70), price, font=font(F_EXTRA, 19), fill=TEXT_DARK)
        db = cd.textbbox((0, 0), disc, font=font(F_EXTRA, 17))
        cd.text((cw - 16 - (db[2] - db[0]), 72), disc, font=font(F_EXTRA, 17), fill=RED)
        img.alpha_composite(card, (cx, y))

    # 왼쪽 아이콘 + 타이틀 (이하 알파 블렌딩을 위해 RGB 로 변환)
    ic = rounded(icon512.copy(), 30).resize((128, 128), Image.LANCZOS)
    img.alpha_composite(ic, (54, 62))
    img = img.convert("RGB")
    d = ImageDraw.Draw(img, "RGBA")
    d.text((206, 62), "땡처리 레이더", font=font(F_EXTRA, 68), fill=WHITE)
    d.text((210, 156), "해외숙소·국내숙소·항공권·입장권 딜 한눈에", font=font(F_BOLD, 20), fill=(182, 186, 196))

    x = 210
    for label in ["실시간 딜 피드", "3성급+ 숙소", "최대 98% 할인"]:
        x = pill(d, x, 218, label, font(F_BOLD, 18), WHITE, (255, 255, 255, 30), pad_x=14, pad_y=8) + 10

    d.text((56, 442), "TtangRadar  ·  땡처리 딜 한눈에  ·  Google AdMob 수익화 적용", font=font(F_REG, 17), fill=(142, 150, 162))

    out = img.convert("RGB")
    out.save(os.path.join(IMAGES, "feature_graphic_1024x500.png"), "PNG", optimize=True)
    return out


# ─────────────────────────────────────────────────────────────────────────────
# 2) 런처 아이콘 (레거시 mipmap + 어댑티브 전경)
# ─────────────────────────────────────────────────────────────────────────────

def build_launcher_icons(icon512):
    densities = {
        "mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192,
    }
    for dpi, px in densities.items():
        folder = os.path.join(RES, f"mipmap-{dpi}")
        os.makedirs(folder, exist_ok=True)
        legacy = icon512.resize((px, px), Image.LANCZOS)
        legacy.save(os.path.join(folder, "ic_launcher.png"))
        round_icon = circle_mask(icon512.copy()).resize((px, px), Image.LANCZOS)
        round_icon.save(os.path.join(folder, "ic_launcher_round.png"))

        # 어댑티브 아이콘 전경: 108dp 캔버스, 콘텐츠는 중앙 66dp 안전영역 안에만 배치
        fg_px = int(px * 108 / 48)
        fg = make_icon(fg_px, with_bg=False, safe_scale=0.74)
        fg.save(os.path.join(folder, "ic_launcher_foreground.png"))


# ─────────────────────────────────────────────────────────────────────────────
# 3) 스토어 스크린샷 목업 (1080×1920) — 실제 앱 UI를 그대로 옮긴 목업
# ─────────────────────────────────────────────────────────────────────────────

CARD_H = 466


def draw_banner(img, d):
    """하단 고정 AdMob 배너 자리."""
    W, H = img.size
    bh = 150
    by = H - bh
    d.rectangle([0, by - 4, W, H], fill=CARD)
    d.line([(0, by - 4), (W, by - 4)], fill=(225, 228, 233), width=3)
    d.rounded_rectangle([40, by + 16, W - 40, by + 118], radius=14, outline=(200, 205, 212), width=2)
    d.text((W // 2 - 180, by + 48), "Google AdMob 배너 광고 (320×50)", font=font(F_BOLD, 26), fill=FAINT)


def draw_deal_card(img, d, x, y, w, deal):
    cat, stars, title, loc, price, orig, disc, sched, note, src, saved = deal
    pad = 30
    cx0, cy0, cx1 = x, y, x + w
    ch = CARD_H
    d.rounded_rectangle([cx0, cy0 + 4, cx1, cy0 + ch + 4], radius=40, fill=(230, 233, 238))
    d.rounded_rectangle([cx0, cy0, cx1, cy0 + ch], radius=40, fill=CARD)
    px = cx0 + pad
    py = cy0 + pad
    # 배지
    bx = px
    bx = pill(d, bx, py, cat, font(F_BOLD, 22), QUIET, FILL, pad_x=16, pad_y=8) + 10
    if stars:
        bx = pill(d, bx, py, "★ " + stars, font(F_BOLD, 22), AMBER, FILL, pad_x=16, pad_y=8) + 10
    pill(d, bx, py, src, font(F_BOLD, 22), QUIET, FILL, pad_x=16, pad_y=8)
    # 하트
    hx, hy = cx1 - pad - 20, py + 16
    if saved:
        d.ellipse([hx - 17, hy - 17, hx + 17, hy + 17], fill=RED)
        d.text((hx - 11, hy - 19), "♥", font=font(F_BOLD, 28), fill=WHITE)
    else:
        d.text((hx - 12, hy - 20), "♡", font=font(F_BOLD, 32), fill=QUIET)
    # 제목
    ty = py + 66
    d.text((px, ty), title, font=font(F_EXTRA, 38), fill=TEXT_DARK)
    # 위치 (핀 대신 레드 도트)
    d.ellipse([px + 2, ty + 72, px + 20, ty + 90], fill=RED)
    d.text((px + 30, ty + 58), loc, font=font(F_REG, 24), fill=QUIET)
    # 가격 박스
    py2 = ty + 104
    d.rounded_rectangle([px, py2, cx1 - pad, py2 + 118], radius=24, fill=FILL)
    d.text((px + 22, py2 + 16), price, font=font(F_EXTRA, 42), fill=TEXT_DARK)
    if orig:
        pb = d.textbbox((0, 0), price, font=font(F_EXTRA, 42))
        ow = pb[2] - pb[0]
        d.text((px + 22 + ow + 14, py2 + 34), orig, font=font(F_REG, 24), fill=FAINT)
        ob = d.textbbox((0, 0), orig, font=font(F_REG, 24))
        d.line([(px + 22 + ow + 14, py2 + 48), (px + 22 + ow + 14 + ob[2] - ob[0], py2 + 48)], fill=FAINT, width=2)
    d.text((px + 22, py2 + 72), sched, font=font(F_REG, 22), fill=QUIET)
    db = d.textbbox((0, 0), disc, font=font(F_EXTRA, 24))
    d.text((cx1 - pad - 22 - (db[2] - db[0]), py2 + 46), disc, font=font(F_EXTRA, 24), fill=RED)
    # 노트
    d.text((px, py2 + 138), note, font=font(F_REG, 23), fill=QUIET)
    # 하단 액션
    d.text((px, cy0 + ch - 64), "자세히 보기", font=font(F_BOLD, 27), fill=TEXT_DARK)
    ab = d.textbbox((0, 0), "→", font=font(F_EXTRA, 32))
    d.text((cx1 - pad - (ab[2] - ab[0]), cy0 + ch - 68), "→", font=font(F_EXTRA, 32), fill=RED)
    return ch


def screenshot_shell(tab_index=0, tabs=None):
    W, H = 1080, 1920
    img = Image.new("RGB", (W, H), GROUND)
    d = ImageDraw.Draw(img, "RGBA")

    # 상태바 (9:41)
    d.rectangle([0, 0, W, 56], fill=NAVY_TOP)
    d.text((50, 14), "9:41", font=font(F_BOLD, 26), fill=WHITE)
    d.rounded_rectangle([W - 120, 20, W - 44, 40], radius=6, outline=WHITE, width=3)
    d.rounded_rectangle([W - 112, 25, W - 78, 36], radius=2, fill=WHITE)

    # 헤더 그라데이션
    hh = 330
    header = vgradient(W, hh, NAVY_TOP, (35, 42, 53)).convert("RGB")
    img.paste(header, (0, 56))
    d = ImageDraw.Draw(img, "RGBA")
    d.text((50, 100), "땡처리 레이더", font=font(F_EXTRA, 62), fill=WHITE)
    d.text((52, 188), "해외·국내 숙소, 항공권, 입장권 핫딜을 한눈에 · 20개 딜", font=font(F_REG, 25), fill=(200, 204, 212))
    d.text((52, 232), "실시간 피드 · 12월 19일 09:41 업데이트", font=font(F_REG, 21), fill=(150, 156, 166))
    d.ellipse([W - 132, 110, W - 52, 190], fill=(255, 255, 255, 40))
    # 새로고침 아이콘 (원형 화살표) — 폰트에 글리프가 없어 직접 그림
    rc = (W - 92, 150)
    d.arc([rc[0] - 19, rc[1] - 19, rc[0] + 19, rc[1] + 19], start=35, end=320, fill=WHITE, width=5)
    d.polygon([(rc[0] + 8, rc[1] - 25), (rc[0] + 26, rc[1] - 14), (rc[0] + 8, rc[1] - 3)], fill=WHITE)

    # 탭
    if tabs is None:
        tabs = [("전체", 20), ("해외숙소 3성+", 6), ("국내숙소 3성+", 4), ("항공권", 4), ("입장권", 4), ("기타", 2), ("찜한 딜", 2)]
    tx = 40
    ty = 406
    for i, (label, cnt) in enumerate(tabs):
        active = i == tab_index
        f = font(F_BOLD, 26)
        text = f"{label} {cnt}"
        bb = d.textbbox((0, 0), text, font=f)
        w = bb[2] - bb[0] + 44
        if tx + w > W - 30:
            break
        d.rounded_rectangle([tx, ty, tx + w, ty + 64], radius=32,
                            fill=(17, 18, 20) if active else CARD)
        d.text((tx + 22, ty + 16), text, font=f, fill=WHITE if active else QUIET)
        tx += w + 12

    draw_banner(img, d)
    return img, d, H - 150


DEALS = [
    ("해외숙소 3성+", "5성급", "게이오 프라자 호텔 도쿄 — 클럽층 스위트 킹", "일본 도쿄 신주쿠구", "1,024,501원", "1,707,501원", "40% 할인", "12.19(토)~12.20(일) 1박, 성인 2명", "71㎡ 스위트·클럽 라운지·조식 포함, 남은 객실 1개", "부킹닷컴", False),
    ("해외숙소 3성+", "4성급", "Sofiana My Khe Hotel & Spa — 디럭스 더블룸", "베트남 다낭 미케해변", "68,925원", "206,982원", "약 67% 할인", "12.19(토)~12.20(일) 1박, 성인 2명", "조식 포함·평점 9.5(후기 3,644개)", "부킹닷컴", True),
    ("입장권", "", "용인 에버랜드 초특가 할인 자유이용권", "경기 용인", "31,200원", "65,000원", "52% OFF", "오늘 사용 가능 · 즉시 바우처", "평점 4.8(후기 5,033개)·100K+ 예약", "KKday", False),
]


def build_screenshots():
    # 1) 전체 탭
    img, d, by = screenshot_shell(tab_index=0)
    y = 506
    for i, deal in enumerate(DEALS):
        if y + 160 > by:
            break
        ch = draw_deal_card(img, d, 40, y, 1000, deal)
        y += ch + 26
    draw_banner(img, d)  # 카드가 배너 위로 넘치지 않게 배너를 마지막에 다시 그림
    img.convert("RGB").save(os.path.join(IMAGES, "screenshot_01.png"), "PNG", optimize=True)

    # 2) 해외숙소 탭 + 딜 상세 바텀시트
    img2, d2, by2 = screenshot_shell(tab_index=1)
    draw_deal_card(img2, d2, 40, 506, 1000, DEALS[0])
    d2 = ImageDraw.Draw(img2, "RGBA")
    sheet_top = 860
    d2.rectangle([0, sheet_top, 1080, 1920], fill=(0, 0, 0, 130))
    d2.rounded_rectangle([0, sheet_top + 30, 1080, 1920], radius=52, fill=CARD)
    d2.rounded_rectangle([470, sheet_top + 58, 610, sheet_top + 72], radius=8, fill=(210, 214, 220))
    sx = 60
    x = sx
    x = pill(d2, x, sheet_top + 110, "해외숙소 3성+", font(F_BOLD, 24), QUIET, FILL, pad_x=16, pad_y=8) + 10
    x = pill(d2, x, sheet_top + 110, "★ 5성급", font(F_BOLD, 24), AMBER, FILL, pad_x=16, pad_y=8) + 10
    pill(d2, x, sheet_top + 110, "출처 · 부킹닷컴", font(F_BOLD, 24), QUIET, FILL, pad_x=16, pad_y=8)
    d2.text((sx, sheet_top + 178), "게이오 프라자 호텔 도쿄 프리미어 그랜드", font=font(F_EXTRA, 42), fill=TEXT_DARK)
    d2.text((sx, sheet_top + 242), "— 클럽층 '프리미어 그랜드' 스위트 킹룸", font=font(F_EXTRA, 42), fill=TEXT_DARK)
    d2.ellipse([sx + 2, sheet_top + 330, sx + 22, sheet_top + 350], fill=RED)
    d2.text((sx + 32, sheet_top + 316), "일본 도쿄 신주쿠구(도초마에역 300m)", font=font(F_REG, 27), fill=QUIET)
    d2.rounded_rectangle([sx, sheet_top + 380, 1020, sheet_top + 560], radius=26, fill=FILL)
    d2.text((sx + 26, sheet_top + 400), "1,024,501원", font=font(F_EXTRA, 52), fill=TEXT_DARK)
    d2.text((sx + 380, sheet_top + 424), "1,707,501원", font=font(F_REG, 28), fill=FAINT)
    w_line = d2.textbbox((0, 0), "1,707,501원", font=font(F_REG, 28))[2]
    d2.line([(sx + 380, sheet_top + 442), (sx + 380 + w_line, sheet_top + 442)], fill=FAINT, width=3)
    d2.text((sx + 26, sheet_top + 480), "2026.12.19(토)~12.20(일) 1박, 성인 2명", font=font(F_REG, 25), fill=QUIET)
    d2.text((1020 - 200, sheet_top + 430), "40% 할인", font=font(F_EXTRA, 30), fill=RED)
    d2.text((sx, sheet_top + 590), "상세 정보", font=font(F_BOLD, 24), fill=RED)
    d2.text((sx, sheet_top + 628), "71㎡ 스위트·클럽 라운지 이용·조식 포함, 환불 불가·온라인 결제,", font=font(F_REG, 27), fill=TEXT_DARK)
    d2.text((sx, sheet_top + 670), "세금 및 기타 요금 포함(도쿄도 숙박세 별도), 남은 객실 1개", font=font(F_REG, 27), fill=TEXT_DARK)
    d2.rounded_rectangle([sx, sheet_top + 780, sx + 300, sheet_top + 900], radius=26, outline=(205, 210, 217), width=3, fill=CARD)
    d2.text((sx + 70, sheet_top + 820), "♡  찜하기", font=font(F_BOLD, 30), fill=QUIET)
    d2.rounded_rectangle([sx + 326, sheet_top + 780, 1020, sheet_top + 900], radius=26, fill=TEXT_DARK)
    d2.text((sx + 470, sheet_top + 818), "최저가 딜 보러가기", font=font(F_BOLD, 34), fill=WHITE)
    d2.text((sx, sheet_top + 936), "외부 예약 사이트(Chrome 커스텀 탭)로 이동합니다. 결제·예약은 해당 사이트에서 진행됩니다.", font=font(F_REG, 20), fill=QUIET)
    img2.convert("RGB").save(os.path.join(IMAGES, "screenshot_02.png"), "PNG", optimize=True)

    # 3) 찜한 딜 탭
    img3, d3, by3 = screenshot_shell(tab_index=6)
    y = 506
    for deal in (DEALS[1], DEALS[2]):
        ch = draw_deal_card(img3, d3, 40, y, 1000, deal)
        y += ch + 26
    draw_banner(img3, d3)
    img3.convert("RGB").save(os.path.join(IMAGES, "screenshot_03.png"), "PNG", optimize=True)


def main():
    os.makedirs(IMAGES, exist_ok=True)
    icon = build_icon()
    build_feature_graphic(icon)
    build_launcher_icons(icon)
    build_screenshots()
    print("Done. Generated:")
    for name in sorted(os.listdir(IMAGES)):
        p = os.path.join(IMAGES, name)
        im = Image.open(p)
        print(f"  store-listing/images/{name}  {im.size[0]}x{im.size[1]}")


if __name__ == "__main__":
    main()
