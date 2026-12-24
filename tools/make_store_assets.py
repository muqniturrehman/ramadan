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
import random
import shutil
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont  # noqa: F401

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHOTS = os.path.join(ROOT, "app", "build", "screenshots")
BUILT = os.path.join(ROOT, "app", "build", "store")
OUT = os.path.join(ROOT, "store")

# The app's Sandstone palette in the Noor design (app/src/main/java/com/ramadanrise/app/ui/Theme.kt).
NIGHT = (31, 13, 9)
DEEP = (23, 9, 6)
PANEL = (46, 22, 16)
GOLD = (246, 180, 75)
WHITE = (248, 236, 221)
DIM = (207, 182, 163)
SKY = (11, 26, 72)
FONTS = os.path.join(ROOT, "app", "src", "main", "res", "font")


def font(names, size):
    for n in names:
        for path in glob.glob(n):
            return ImageFont.truetype(path, size)
    sys.exit("Font not found: %s" % names)


# The fonts bundled with the app (all SIL Open Font License). The Noor design uses Readex Pro.
TITLE = [os.path.join(FONTS, "readex_pro_semibold.ttf")]
BODY = [os.path.join(FONTS, "readex_pro_regular.ttf")]
URDU = [os.path.join(FONTS, "gulzar_regular.ttf")]


def page(w, h, inset=30):
    """The app's night: a starry sky fading into warm lamplight brown, like the Today screen."""
    img = Image.new("RGBA", (w, h), NIGHT + (255,))
    d = ImageDraw.Draw(img)
    fade = int(h * .55)
    for y in range(fade):
        t = (y / fade) ** 1.3
        c = tuple(int(SKY[i] + (NIGHT[i] - SKY[i]) * t) for i in range(3))
        d.line((0, y, w, y), fill=c + (255,))
    rnd = random.Random(27)
    for _ in range(int(w * h / 26000)):
        x, y = rnd.uniform(0, w), rnd.uniform(0, fade * .8)
        r = rnd.choice((1.2, 1.6, 2.2))
        d.ellipse((x - r, y - r, x + r, y + r), fill=WHITE + (rnd.randint(90, 220),))
    glow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((w * .1, h * .45, w * .9, h * 1.05), fill=GOLD + (40,))
    img.alpha_composite(glow.filter(ImageFilter.GaussianBlur(int(w * .12))))
    return img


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
    ImageDraw.Draw(frame).rounded_rectangle((0, 0, frame.width - 1, frame.height + 80), 70, fill=DEEP + (255,), outline=WHITE + (150,), width=3)
    frame.alpha_composite(rounded(shot.convert("RGBA"), 56), (bezel, bezel))
    return frame


def screenshot(name, shot, title, sub, rtl=False, card=False):
    W, H = 1080, 1920
    bg = page(W, H)
    d = ImageDraw.Draw(bg)
    tf = font(URDU if rtl else TITLE, 66 if rtl else 72)
    sf = font(URDU if rtl else BODY, 36 if rtl else 40)
    y = 120
    y = centred_lines(d, wrap(d, title, tf, W - 160, rtl), tf, y, WHITE, W, 40 if rtl else 12, rtl)
    y = centred_lines(d, wrap(d, sub, sf, W - 200, rtl), sf, y + 22, GOLD, W, 26 if rtl else 12, rtl)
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
    bg = page(W, H, inset=18)
    logo = Image.open(os.path.join(BUILT, "logo-1024.png")).convert("RGBA").resize((520, 520), Image.LANCZOS)
    bg.alpha_composite(logo, (-20, -10))
    d = ImageDraw.Draw(bg)
    d.text((440, 120), "Ramadan Rise", font=font(TITLE, 80), fill=WHITE)
    d.text((444, 226), "Rise for Sehri. Rise in Iman.", font=font(BODY, 40), fill=GOLD)
    small = font(BODY, 28)
    for i, line in enumerate(["Sehri alarm  ·  Iftar countdown", "Prayer check-ins  ·  duas with sources"]):
        d.text((446, 306 + i * 42), line, font=small, fill=DIM)
    bg.convert("RGB").save(path, optimize=True)


def main():
    if not os.path.isdir(SHOTS):
        sys.exit("Run the screenshot tests first: gradlew :app:testDebugUnitTest")
    os.makedirs(os.path.join(OUT, "screenshots", "en"), exist_ok=True)
    os.makedirs(os.path.join(OUT, "screenshots", "ur"), exist_ok=True)
    shutil.copy(os.path.join(BUILT, "icon-512.png"), os.path.join(OUT, "icon-512.png"))
    feature_graphic(os.path.join(OUT, "feature-graphic-1024x500.png"))

    en = [
        ("04_today_fasting_phone.png", "Rise for every fast", "A living sky counts down to Iftar, with today's prayers as lanterns"),
        ("65_celebration_fast.png", "Light a lantern for every fast", "Each fast you keep lights up your month"),
        ("09c_prayers_phone.png", "Did you pray? Just tap Yes", "Log all five prayers, even straight from the notification"),
        ("51_journey_phone.png", "Your Ramadan journey", "30 lanterns, daily good deeds, badges and certificates"),
        ("18b_dua_detail.png", "Duas with their virtue and source", "References from the Quran, Bukhari and Muslim"),
    ]
    for i, (shot, title, sub) in enumerate(en, 1):
        screenshot(os.path.join(OUT, "screenshots", "en", "%02d.png" % i), shot, title, sub)
    screenshot(os.path.join(OUT, "screenshots", "en", "06.png"), "30_story_today.png",
               "Share your day as a story", "Instagram, WhatsApp, or save it to your gallery", card=True)
    more = [
        ("16_alarm_check.png", "A Sehri alarm that really wakes you", "Rings like an alarm clock. Test it before Ramadan."),
        ("07_today_urdu.png", "English and Urdu", "Switch language any time, right to left done right"),
    ]
    for i, (shot, title, sub) in enumerate(more, 7):
        screenshot(os.path.join(OUT, "screenshots", "en", "%02d.png" % i), shot, title, sub)

    ur = [
        ("07_today_urdu.png", "ہر روزے کے لیے اٹھیں", "افطار کا لائیو کاؤنٹ ڈاؤن اور سحری کا الارم"),
        ("64b_iftar_moment_urdu.png", "افطار کا وقت، دعا کے ساتھ", "افطار کی دعا، اور ایک ٹیپ میں روزہ درج"),
        ("09b_prayers_urdu.png", "نماز پڑھی؟ بس ”جی“ دبائیں", "پانچوں نمازیں درج کریں، نوٹیفکیشن سے ہی"),
        ("10b_journey_urdu.png", "ہر روزے پر ایک قندیل روشن", "تیس روزے، روز کے نیک اعمال، بیج اور اسناد"),
        ("18c_dua_detail_urdu.png", "فضیلت اور حوالے کے ساتھ دعائیں", "قرآن، بخاری اور مسلم کے مستند حوالے"),
        ("16b_alarm_check_urdu.png", "سحری کا الارم جو واقعی جگائے", "الارم کلاک کی طرح بجتا ہے، رمضان سے پہلے آزما لیں"),
    ]
    for i, (shot, title, sub) in enumerate(ur, 1):
        screenshot(os.path.join(OUT, "screenshots", "ur", "%02d.png" % i), shot, title, sub, rtl=True)
    print("Wrote", OUT)


if __name__ == "__main__":
    main()
