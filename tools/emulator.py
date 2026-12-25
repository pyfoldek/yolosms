#!/usr/bin/env python3
"""Installs the APK on a running emulator, walks through the app and saves screenshots.

Fails if the app crashed or an expected screen did not show up.
Usage: emulator.py app.apk output_dir part, where part is chats, privacy or look.
The parts do not depend on each other, so CI runs them in parallel.
"""
import os, re, subprocess, sys, time
import xml.etree.ElementTree as ET

APK, OUT, PART = sys.argv[1:4]
PKG = 'org.pyfold.yolosms'
os.makedirs(OUT, exist_ok=True)
failures = []


def adb(*args, check=False, **kw):
    r = subprocess.run(['adb', *args], capture_output=True, **kw)
    if check and r.returncode:
        raise SystemExit(f'adb {args}: {r.stdout.decode()} {r.stderr.decode()}')
    return r.stdout


def sh(cmd):
    return adb('shell', cmd).decode(errors='replace')


def shot(name):
    with open(f'{OUT}/{name}.png', 'wb') as f:
        f.write(adb('exec-out', 'screencap', '-p'))


def nodes():
    for _ in range(4):
        out = sh('uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; cat /sdcard/ui.xml')
        if '<hierarchy' in out:
            return list(ET.fromstring(out[out.index('<hierarchy'):]).iter('node'))
        time.sleep(1)
    return []


def find(text=None, id=None):
    for n in nodes():
        if (text and (text in n.get('text', '') or text in n.get('content-desc', ''))) or \
                (id and n.get('resource-id', '').endswith('/' + id)):
            x1, y1, x2, y2 = map(int, re.findall(r'-?\d+', n.get('bounds')))
            if x2 <= x1 or y2 <= y1:
                print('empty bounds:', text or id, n.get('bounds'))
                continue
            return (x1 + x2) // 2, (y1 + y2) // 2


def tap(text=None, id=None, long=False, wait=1.5, scroll=0):
    for attempt in range(5 + scroll):
        pos = find(text, id)
        if pos:
            x, y = pos
            print('tap', text or id, pos)
            sh(f'input swipe {x} {y} {x} {y} 900' if long else f'input tap {x} {y}')
            time.sleep(wait)
            return True
        if attempt < scroll:
            sh('input swipe 500 1500 500 800 300')
        time.sleep(1)
    print('NOT FOUND:', text or id)
    failures.append(f'not found: {text or id}')
    shot(f'missing-{len(failures)}')
    return False


def expect(text=None, present=True, id=None):
    for _ in range(6):
        if bool(find(text, id)) == present:
            print('ok:', text or id, '' if present else '(absent)')
            return
        time.sleep(1)
    failures.append(f'expected {"" if present else "no "}{text or id!r}')
    print('FAILED:', failures[-1])


def back(n=1):
    for _ in range(n):
        sh('input keyevent BACK')
        time.sleep(1)


def seed():
    """Fills the system SMS storage and contacts before the first launch."""
    now = int(time.time() * 1000)
    minute = 60_000
    lines = []
    people = [('+79161234501', 'Аня Смирнова'), ('+79161234502', 'Максим'), ('+79161234503', 'Мама')]
    for i, (number, name) in enumerate(people, 1):
        lines += [
            'content insert --uri content://com.android.contacts/raw_contacts --bind account_type:n: --bind account_name:n:',
            f'content insert --uri content://com.android.contacts/data --bind raw_contact_id:i:{i} --bind mimetype:s:vnd.android.cursor.item/name --bind data1:s:"{name}"',
            f'content insert --uri content://com.android.contacts/data --bind raw_contact_id:i:{i} --bind mimetype:s:vnd.android.cursor.item/phone_v2 --bind data1:s:{number}',
        ]
    messages = [  # address, 1 in / 2 out, minutes ago, read, text
        ('+79161234501', 1, 190, 1, 'Привет! Во сколько сегодня встречаемся?'),
        ('+79161234501', 2, 186, 1, 'Давай в семь у метро'),
        ('+79161234501', 2, 185, 1, 'Я возьму билеты'),
        ('+79161234501', 1, 180, 1, 'Отлично, тогда до вечера 🙂'),
        ('+79161234501', 1, 12, 0, 'Я уже выхожу, буду минут через двадцать'),
        ('+79161234502', 1, 300, 1, 'Скинь адрес сервиса'),
        ('+79161234502', 2, 290, 1, 'https://example.com/map?id=5&utm_source=sms&fbclid=abc'),
        ('+79161234503', 1, 1500, 1, 'Купи по дороге хлеб и молоко'),
        ('+79161234503', 2, 1490, 1, 'Хорошо'),
        ('900', 1, 30, 0, 'Код подтверждения: 482913. Никому его не сообщайте.'),
        ('Post', 1, 2000, 1, 'Посылка ждёт вас в отделении до пятницы'),
        ('Taxi', 1, 4000, 1, 'Скидка 20% на поездки до конца недели: https://bit.ly/3abc'),
    ]
    for address, kind, ago, read, text in messages:
        lines.append(f'content insert --uri content://sms --bind address:s:"{address}" --bind type:i:{kind} '
                     f'--bind date:l:{now - ago * minute} --bind read:i:{read} --bind body:s:"{text}"')
    sh('appops set com.android.shell WRITE_SMS allow')
    for line in lines:
        out = sh(line + ' 2>&1').strip()
        if out: print('SEED', line[:150], '->', out[:160].replace('\n', ' '), '...', out[-160:].replace('\n', ' '))
    print('messages in the system:', sh('content query --uri content://sms --projection address 2>&1').count('Row:'))


adb('root'); time.sleep(3); adb('wait-for-device')
for setting in ('window_animation_scale', 'transition_animation_scale', 'animator_duration_scale'):
    sh(f'settings put global {setting} 0')
seed()
print(adb('install', '-r', '-g', APK, check=True).decode())
sh(f'cmd locale set-app-locales {PKG} --user 0 --locales ru-RU')
print(sh(f'cmd role add-role-holder --user 0 android.app.role.SMS {PKG} 2>&1'))
adb('logcat', '-c')

print(sh(f'am start -W -n {PKG}/dev.octoshrimpy.quik.feature.main.MainActivity 2>&1'))
time.sleep(12)
if not find('Аня Смирнова'):
    # the system storage took nothing, let the messages arrive over the air
    print('sending the messages through the emulator')
    for number, text in (('+79161234502', 'Скинь адрес сервиса'), ('+79161234503', 'Купи по дороге хлеб и молоко'),
                         ('900', 'Код подтверждения: 482913. Никому его не сообщайте.'), ('+79161234501', 'Давай в семь у метро')):
        adb('emu', 'sms', 'send', number, text); time.sleep(3)
shot('01-chats')
expect('Аня Смирнова'); expect(id='inbox')

start = f'am start -n {PKG}/dev.octoshrimpy.quik.feature.main.MainActivity'


def chats():
    tap(text='Коды'); shot('02-codes'); expect('482913'); expect('Мама', False)
    tap(text='Люди'); expect('Мама'); expect('482913', False)
    tap(text='Все')

    # a message arriving while the app is open, and its notification
    adb('emu', 'sms', 'send', '+79161234502', 'Your login code is 739154')
    time.sleep(5)
    expect('739154')
    sh('cmd statusbar expand-notifications'); time.sleep(2); shot('03-notification')
    if not find('Скопировать код') and not find('СКОПИРОВАТЬ КОД'):
        # the four chats come as one closed group
        for _ in range(2):  # the group, then its newest chat
            if not find('Скопировать код') and find('Expand'): tap(text='Expand')
        shot('03-group')
    expect('Скопировать код'.upper() if find('СКОПИРОВАТЬ КОД') else 'Скопировать код')
    sh('cmd statusbar collapse'); time.sleep(1)

    tap(text='Аня Смирнова', wait=3); shot('04-chat'); expect('Давай в семь у метро')
    tap(id='message'); sh('input text "Hello"'); time.sleep(1); shot('05-typing')
    back(2)
    if not find(id='inbox'): back()
    tap(text='900', wait=3); shot('06-code'); expect('482913'); tap(id='copyCode'); back()

    tap(id='toolbarSearch'); sh('input text "login"'); time.sleep(3); shot('07-search'); expect('login')
    back(3)
    if not find(id='inbox'):
        sh(f'am start -n {PKG}/dev.octoshrimpy.quik.feature.main.MainActivity'); time.sleep(3)


def privacy():
    # hidden chats need a screen lock
    sh('locksettings set-pin 1234'); time.sleep(2)
    tap(text='Мама', long=True); shot('08-selection')
    if find('Скрыть чат'): tap(text='Скрыть чат')
    else:
        tap(text='Ещё'); tap(text='Скрыть чат')
    time.sleep(1); expect('Мама', False)
    tap(id='hidden', wait=3); shot('09-pin')
    sh('input text 1234'); sh('input keyevent ENTER'); time.sleep(3)
    expect('Мама'); shot('10-hidden')
    tap(id='inbox'); expect('Мама', False)


    # app lock: after leaving the app its content must be covered
    tap(id='settings', wait=3)
    tap(text='Блокировка приложения', scroll=5, wait=2)
    sh('input keyevent HOME'); time.sleep(3)
    sh(f'am start -n {PKG}/dev.octoshrimpy.quik.feature.main.MainActivity'); time.sleep(4)
    expect('Блокировка приложения', False); expect('Аня Смирнова', False)
    sh('input text 1234'); sh('input keyevent ENTER'); time.sleep(3)
    expect('Аня Смирнова' if find('Аня Смирнова') else 'Блокировка приложения')


def look():
    tap(id='settings', wait=3); shot('11-settings'); expect('Скругления')
    sh('input swipe 500 1700 500 500 300'); time.sleep(1); shot('12-settings')
    sh('input swipe 500 1700 500 500 300'); time.sleep(1); shot('13-settings')
    for _ in range(5): sh('input swipe 500 1700 500 400 200')
    time.sleep(1); shot('14-settings')
    tap(text='О YoloSMS'); shot('15-about'); back()
    back()

    # dark theme and another palette
    sh('cmd uimode night yes'); time.sleep(3)
    sh(f'am start -n {PKG}/dev.octoshrimpy.quik.feature.main.MainActivity'); time.sleep(3)
    shot('16-dark')
    tap(text='Аня Смирнова', wait=3); shot('17-dark-chat'); back()
    tap(id='settings', wait=3); shot('18-dark-settings')
    tap(text='Бирюзовая', wait=3); shot('19-teal'); back(); shot('20-teal-chats')
    # the previous Material look
    tap(id='settings', wait=3); tap(id='material', wait=4); shot('21-material-settings'); back(); shot('22-material-chats')
    tap(text='Аня Смирнова', wait=3); shot('23-material-chat'); back()
    sh('cmd uimode night no'); time.sleep(3)
    sh(start); time.sleep(3); shot('24-material-light')


{'chats': chats, 'privacy': privacy, 'look': look}[PART]()

log = adb('logcat', '-d').decode(errors='replace')
with open(f'{OUT}/logcat.txt', 'w') as f:
    f.write(log)
crashes = re.findall(r'FATAL EXCEPTION.*(?:\n.*AndroidRuntime.*){1,25}', log)
for c in crashes:
    print(c)
if crashes: failures.append(f'{len(crashes)} crash(es)')
print('PASSED' if not failures else 'FAILURES:\n' + '\n'.join(failures))
sys.exit(1 if failures else 0)
