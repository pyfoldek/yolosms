"""The Material 3 palettes YoloSMS had before the outlines.

Tone is CIE L*, exactly as in Material 3. Hue and chroma are taken in CIELAB, and chroma is lowered
until the colour fits sRGB.
"""
import math

W = (0.95047, 1.0, 1.08883)

def lin(c): return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4
def gam(c): return 12.92 * c if c <= 0.0031308 else 1.055 * c ** (1 / 2.4) - 0.055
def f(t): return t ** (1 / 3) if t > 216 / 24389 else (24389 / 27 * t + 16) / 116
def fi(t): return t ** 3 if t ** 3 > 216 / 24389 else (116 * t - 16) * 27 / 24389

def lch(h):
    r, g, b = (lin(int(h[i:i + 2], 16) / 255) for i in (1, 3, 5))
    x, y, z = (0.4124564 * r + 0.3575761 * g + 0.1804375 * b, 0.2126729 * r + 0.7151522 * g + 0.0721750 * b,
               0.0193339 * r + 0.1191920 * g + 0.9503041 * b)
    fx, fy, fz = f(x / W[0]), f(y / W[1]), f(z / W[2])
    a, bb = 500 * (fx - fy), 200 * (fy - fz)
    return math.hypot(a, bb), math.atan2(bb, a)

def tone(chroma, hue, t):
    while True:
        fy = (t + 16) / 116
        fx, fz = fy + chroma * math.cos(hue) / 500, fy - chroma * math.sin(hue) / 200
        x, y, z = W[0] * fi(fx), fi(fy), W[2] * fi(fz)
        rgb = (3.2404542 * x - 1.5371385 * y - 0.4985314 * z, -0.9692660 * x + 1.8760108 * y + 0.0415560 * z,
               0.0556434 * x - 0.2040259 * y + 1.0572252 * z)
        if chroma <= 0.5 or all(-0.002 <= c <= 1.002 for c in rgb):
            return '#' + ''.join('%02X' % round(255 * gam(min(1, max(0, c)))) for c in rgb)
        chroma -= 0.5

# role: (tonal family, light tone, dark tone)
ROLES = {
    'yoloSurface': ('n', 95, 7), 'yoloCard': ('n', 99, 13), 'yoloCardHigh': ('n', 91, 18),
    'yoloCardHighest': ('n', 87, 23), 'yoloOnSurface': ('n', 10, 91), 'yoloOnSurfaceVariant': ('v', 34, 78),
    'yoloOutline': ('v', 52, 58), 'yoloDivider': ('v', 85, 24),
    'yoloPrimary': ('p', 42, 80), 'yoloOnPrimary': ('c', 100, 20),
    'yoloPrimaryContainer': ('c', 88, 31), 'yoloOnPrimaryContainer': ('c', 14, 92),
}
SYSTEM = {
    'yoloSurface': ('neutral1_50', 'neutral1_900'), 'yoloCard': ('neutral1_10', 'neutral1_800'),
    'yoloCardHigh': ('neutral2_100', 'neutral2_700'), 'yoloCardHighest': ('neutral2_200', 'neutral2_600'),
    'yoloOnSurface': ('neutral1_900', 'neutral1_100'), 'yoloOnSurfaceVariant': ('neutral2_700', 'neutral2_200'),
    'yoloOutline': ('neutral2_500', 'neutral2_400'), 'yoloDivider': ('neutral2_200', 'neutral2_700'),
    'yoloPrimary': ('accent1_600', 'accent1_200'), 'yoloOnPrimary': ('accent1_0', 'accent1_800'),
    'yoloPrimaryContainer': ('accent1_100', 'accent1_700'), 'yoloOnPrimaryContainer': ('accent1_900', 'accent1_100'),
}

def colours(seed, dark):
    c, h = lch(seed)
    grey = c < 4
    fam = {'p': 0 if grey else max(c, 48), 'n': 0 if grey else 6, 'v': 0 if grey else 10,
           'c': 0 if grey else (42 if dark else 30)}
    return {r: tone(fam[k], h, d if dark else l) for r, (k, l, d) in ROLES.items()}
