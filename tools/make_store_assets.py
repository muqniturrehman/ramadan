"""
Builds the Google Play graphics from the app's own screenshots.

Run the screenshot tests first (they write app/build/screenshots and app/build/store):
    gradlew :app:testDebugUnitTest
then:
    python tools/make_store_assets.py

Needs Pillow with Raqm (for Urdu text). Writes everything into store/.
"""
import glob
import os
import shutil
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHOTS = os.path.join(ROOT, "app", "build", "screenshots")
BUILT = os.path.join(ROOT, "app", "build", "store")
OUT = os.path.join(ROOT, "store")

NIGHT = (11, 16, 48)
INDIGO = (43, 33, 96)
DAWN = (229, 142, 58)
GOLD = (245, 196, 81)
WHITE = (240, 240, 255)
DIM = (190, 192, 230)


def font(names, size):
    for n in names:
        for path in glob.glob(n):
            return ImageFont.truetype(path, size)
    sys.exit("Font not found: %s" % names)


INTER_BOLD = ["/usr/share/fonts/opentype/inter/Inter-Bold.otf", "C:/Windows/Fonts/segoeuib.ttf"]
INTER_MED = ["/usr/share/fonts/opentype/inter/Inter-Medium.otf", "C:/Windows/Fonts/segoeui.ttf"]
NASKH_BOLD = ["/tmp/robolectric-nativeruntime-assets/fonts-*/fonts/NotoNaskhArabic-Bold.ttf", "C:/Windows/Fonts/arialbd.ttf"]
NASKH = ["/tmp/robolectric-nativeruntime-assets/fonts-*/fonts/NotoNaskhArabic-Regular.ttf", "C:/Windows/Fonts/arial.ttf"]


def gradient(w, h, stops):
    """Vertical gradient through (position, colour) stops."""
    img = Image.new("RGB", (w, h))
    px = img.load()
    for y in range(h):
        t = y / (h - 1)
        for i in range(len(stops) - 1):
            (p0, c0), (p1, c1) = stops[i], stops[i + 1]
            if p0 <= t <= p1:
                k = (t - p0) / (p1 - p0) if p1 > p0 else 0
                col = tuple(int(c0[j] + (c1[j] - c0[j]) * k) for j in range(3))
                break
        for x in range(w):
            px[x, y] = col
    return img


def stars(img, pts, r=3):
    d = ImageDraw.Draw(img)
    for x, y in pts:
        d.ellipse((x - r, y - r, x + r, y + r), fill=(255, 255, 255, 150))


def wrap(draw, text, fnt, max_w, rtl=False):
    words, lines, line = text.split(" "), [], ""
    for w in words:
        trial = (line + " " + w).strip()
        kw = {"direction": "rtl", "language": "ur"} if rtl else {}
        if draw.textlength(trial, font=fnt, **kw) <= max_w:
            line = trial
        else:
            lines.append(line)
            line = w
    lines.append(line)
    return lines


def centred_lines(draw, lines, fnt, y, fill, W, gap, rtl=False):
    kw = {"direction": "rtl", "language": "ur"} if rtl else {}
    for ln in lines:
        w = draw.textlength(ln, font=fnt, **kw)
        draw.text(((W - w) / 2, y), ln, font=fnt, fill=fill, **kw)
        y += fnt.size + gap
    return y


def rounded(img, radius):
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, img.width - 1, img.height - 1), radius, fill=255)
    out = Image.new("RGBA", img.size)
    out.paste(img, (0, 0), mask)
    return out


def phone(shot_path, width, show_h):
    """The app screenshot inside a simple dark phone frame, cut off at show_h."""
    shot = Image.open(shot_path).convert("RGB")
    shot = shot.crop((0, 0, shot.width, min(shot.height, int(shot.width * 2.17))))
    scale = width / shot.width
    shot = shot.resize((width, int(shot.height * scale)), Image.LANCZOS)
    shot = shot.crop((0, 0, width, min(shot.height, show_h)))
    bezel = 14
    frame = Image.new("RGBA", (width + 2 * bezel, shot.height + 2 * bezel), (0, 0, 0, 0))
    ImageDraw.Draw(frame).rounded_rectangle((0, 0, frame.width - 1, frame.height + 80), 70, fill=(6, 8, 24, 255), outline=(90, 96, 150, 255), width=3)
    frame.alpha_composite(rounded(shot.convert("RGBA"), 56), (bezel, bezel))
    return frame


def screenshot(name, shot, title, sub, rtl=False, card=False):
    W, H = 1080, 1920
    bg = gradient(W, H, [(0, NIGHT), (0.55, INDIGO), (1, DAWN)]).convert("RGBA")
    stars(bg, [(60, 60), (1020, 90), (40, 420), (1040, 380), (560, 40), (250, 70), (840, 55)])
    d = ImageDraw.Draw(bg)
    tf = font(NASKH_BOLD if rtl else INTER_BOLD, 70 if rtl else 74)
    sf = font(NASKH if rtl else INTER_MED, 38)
    y = 110
    y = centred_lines(d, wrap(d, title, tf, W - 140, rtl), tf, y, WHITE, W, 18 if rtl else 10, rtl)
    y = centred_lines(d, wrap(d, sub, sf, W - 180, rtl), sf, y + 18, GOLD, W, 12, rtl)
    top = y + 70
    if card:
        img = Image.open(os.path.join(SHOTS, shot)).convert("RGB")
        w = 760
        img = img.resize((w, int(img.height * w / img.width)), Image.LANCZOS)
        shadow = Image.new("RGBA", (w + 80, img.height + 80), (0, 0, 0, 0))
        ImageDraw.Draw(shadow).rounded_rectangle((40, 50, w + 40, img.height + 50), 40, fill=(0, 0, 0, 140))
        bg.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(18)), ((W - w) // 2 - 40, top - 40))
        bg.alpha_composite(rounded(img.convert("RGBA"), 40), ((W - w) // 2, top))
    else:
        ph = phone(os.path.join(SHOTS, shot), 720, H - top)
        bg.alpha_composite(ph, ((W - ph.width) // 2, top))
    bg.convert("RGB").save(name, optimize=True)


def feature_graphic(path):
    W, H = 1024, 500
    bg = gradient(W, H, [(0, NIGHT), (0.6, INDIGO), (1, (122, 74, 82))]).convert("RGBA")
    stars(bg, [(60, 50), (200, 420), (980, 60), (900, 430), (520, 40), (700, 460), (40, 300)], r=3)
    # Warm glow behind the logo.
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((60, 60, 440, 440), fill=(229, 142, 58, 70))
    bg.alpha_composite(glow.filter(ImageFilter.GaussianBlur(60)))
    logo = Image.open(os.path.join(BUILT, "logo-1024.png")).convert("RGBA").resize((560, 560), Image.LANCZOS)
    bg.alpha_composite(logo, (-30, -30))
    d = ImageDraw.Draw(bg)
    d.text((430, 124), "Ramadan Rise", font=font(INTER_BOLD, 78), fill=WHITE)
    d.text((434, 230), "Rise for Sehri. Rise in Iman.", font=font(INTER_MED, 40), fill=GOLD)
    small = font(INTER_MED, 28)
    for i, line in enumerate(["Prayer check-ins  ·  Sehri alarm", "Duas with virtues  ·  badges & stories"]):
        d.text((436, 310 + i * 42), line, font=small, fill=DIM)
    bg.convert("RGB").save(path, optimize=True)


def main():
    if not os.path.isdir(SHOTS):
        sys.exit("Run the screenshot tests first: gradlew :app:testDebugUnitTest")
    os.makedirs(os.path.join(OUT, "screenshots", "en"), exist_ok=True)
    os.makedirs(os.path.join(OUT, "screenshots", "ur"), exist_ok=True)
    shutil.copy(os.path.join(BUILT, "icon-512.png"), os.path.join(OUT, "icon-512.png"))
    feature_graphic(os.path.join(OUT, "feature-graphic-1024x500.png"))

    en = [
        ("04_today_fasting_phone.png", "Rise for every fast", "Live Iftar countdown, Sehri alarm and your whole day at a glance"),
        ("09c_prayers_phone.png", "Did you pray? Just tap Yes", "Log all five prayers, even straight from the notification"),
        ("18b_dua_detail.png", "Duas with their virtue and source", "Authentic references from the Quran, Bukhari and Muslim"),
        ("10_journey.png", "Badges, tiers and certificates", "Bronze to Diamond. Excused days never break your streak."),
    ]
    for i, (shot, title, sub) in enumerate(en, 1):
        screenshot(os.path.join(OUT, "screenshots", "en", "%02d.png" % i), shot, title, sub)
    screenshot(os.path.join(OUT, "screenshots", "en", "05.png"), "30_story_today.png",
               "Share your day as a story", "Instagram, WhatsApp, or save it to your gallery", card=True)
    more = [
        ("27_notifications.png", "Helpful, never overwhelming", "10, 15 or 20 reminders a day. You choose."),
        ("16_alarm_check.png", "A Sehri alarm that really wakes you", "Rings like an alarm clock. Test it before Ramadan."),
        ("07_today_urdu.png", "English and Urdu", "Switch language any time, right to left done right"),
    ]
    for i, (shot, title, sub) in enumerate(more, 6):
        screenshot(os.path.join(OUT, "screenshots", "en", "%02d.png" % i), shot, title, sub)

    ur = [
        ("07_today_urdu.png", "ہر روزے کے لیے اٹھیں", "افطار کا لائیو کاؤنٹ ڈاؤن اور سحری کا الارم"),
        ("09b_prayers_urdu.png", "نماز پڑھی؟ بس ”جی“ دبائیں", "پانچوں نمازیں درج کریں، نوٹیفکیشن سے ہی"),
        ("18c_dua_detail_urdu.png", "فضیلت اور حوالے کے ساتھ دعائیں", "قرآن، بخاری اور مسلم کے مستند حوالے"),
        ("10b_journey_urdu.png", "بیج، درجے اور اسناد", "شرعی عذر والے دن آپ کا تسلسل نہیں توڑتے"),
        ("16b_alarm_check_urdu.png", "سحری کا الارم جو واقعی جگائے", "الارم کلاک کی طرح بجتا ہے، رمضان سے پہلے آزما لیں"),
    ]
    for i, (shot, title, sub) in enumerate(ur, 1):
        screenshot(os.path.join(OUT, "screenshots", "ur", "%02d.png" % i), shot, title, sub, rtl=True)
    print("Wrote", OUT)


if __name__ == "__main__":
    main()
