#!/usr/bin/env python3
"""The paints of src/Palette.kt for apps without Compose. paints.scheme('#6750A4', dark) gives roles as '#RRGGBB'."""
import math
INK, WHITE = '#141414', '#FFFFFF'
HUES, TONES, STRENGTH = (38, 72, 118, 148, 232, 295, 330), (74, 82, 88, 90, 80, 75, 82), (.18, .15, .17, .12, .13, .15, .15)

def _dec(v): return v / 12.92 if v <= .04045 else ((v + .055) / 1.055) ** 2.4
def _enc(v):
    v = min(1, max(0, v))
    return 12.92 * v if v <= .0031308 else 1.055 * v ** (1 / 2.4) - .055

def oklch(h):
    r, g, b = (_dec(int(h[i:i + 2], 16) / 255) for i in (1, 3, 5))
    l = (.4122214708 * r + .5363325363 * g + .0514459929 * b) ** (1 / 3)
    m = (.2119034982 * r + .6806995451 * g + .1073969566 * b) ** (1 / 3)
    s = (.0883024619 * r + .2817188376 * g + .6299787005 * b) ** (1 / 3)
    x, y = 1.9779984951 * l - 2.4285922050 * m + .4505937099 * s, .0259040371 * l + .7827717662 * m - .8086757660 * s
    return math.degrees(math.atan2(y, x)) % 360, math.hypot(x, y)

def tone(hue, chroma, t):
    y = ((t + 16) / 116) ** 3 if t > 8 else t / 903.3
    l, c, h = y ** (1 / 3), chroma, math.radians(hue)
    while True:
        a, b = c * math.cos(h), c * math.sin(h)
        x = (l + .3963377774 * a + .2158037573 * b) ** 3
        v = (l - .1055613458 * a - .0638541728 * b) ** 3
        z = (l - .0894841775 * a - 1.2914855480 * b) ** 3
        rgb = (4.0767416621 * x - 3.3077115913 * v + .2309699292 * z, -1.2684380046 * x + 2.6097574011 * v - .3413193965 * z,
               -.0041960863 * x - .7034186147 * v + 1.7076147010 * z)
        if c < .002 or all(-.0005 <= q <= 1.0005 for q in rgb):
            return '#' + ''.join('%02X' % round(255 * _enc(q)) for q in rgb)
        c -= .002

PAINTS = [tone(h, s, t) for h, s, t in zip(HUES, STRENGTH, TONES)]
def away(hue): return [PAINTS[i] for i in sorted(range(7), key=lambda i: -abs((HUES[i] - hue + 540) % 360 - 180))]

def scheme(seed, dark, amoled=False):
    hue, chroma = oklch(seed)
    grey = chroma < .02
    main = lambda t: tone(hue, 0 if grey else min(.20, max(.13, chroma)), t)
    soft = lambda t: tone(hue, 0 if grey else .035, t)
    neutral = lambda t: tone(hue, 0 if grey else .008, t)
    first, second, third = away(hue)[:3]
    s = dict(primaryContainer=first, secondaryContainer=second, tertiaryContainer=third, onContainer=INK, errorContainer=tone(33, .17, 74))
    if dark:
        d = (0, 8, 11, 16, 21) if amoled else (6, 13, 16, 22, 27)
        s.update(primary=main(80), onPrimary=INK, background='#000000' if amoled else neutral(9), onSurface=neutral(96), onSurfaceVariant=soft(80),
                 outline=soft(64), outlineVariant=soft(34), error=tone(29, .17, 80), onError=INK, line='#EDEDED', inverse=neutral(96), onInverse=INK,
                 lowest=neutral(d[0]), low=neutral(d[1]), card=neutral(d[2]), high=neutral(d[3]), highest=neutral(d[4]))
    else:
        s.update(primary=main(33), onPrimary=WHITE, background='#F1ECE0' if grey else tone(hue, .10 if 155 <= hue <= 260 else .15, 80), onSurface=INK,
                 onSurfaceVariant=soft(28), outline=soft(40), outlineVariant=soft(70), error=tone(29, .17, 36), onError=WHITE, line=INK,
                 inverse='#1C1C1C', onInverse=WHITE, lowest=WHITE, low=soft(95), card=neutral(99), high=soft(95), highest=soft(90))
    return s

def contrast(a, b):
    def lum(h): return sum(k * _dec(int(h[i:i + 2], 16) / 255) for k, i in ((.2126, 1), (.7152, 3), (.0722, 5)))
    x, y = sorted((lum(a), lum(b)), reverse=True)
    return (x + .05) / (y + .05)

if __name__ == '__main__':
    import sys
    for d in (False, True): print(scheme(sys.argv[1] if len(sys.argv) > 1 else '#6750A4', d))
