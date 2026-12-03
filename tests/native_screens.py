"""Capture the committed APK's real API19 views on an emulator, without OEM services."""
from pathlib import Path
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

out = Path(sys.argv[1]); out.mkdir(parents=True, exist_ok=True)
def adb(*args):
    return subprocess.check_output(['adb', *args], text=True, encoding='utf-8').replace('\r', '').strip()
assert adb('shell', 'getprop', 'ro.kernel.qemu') == '1', 'Emulator required; never run fixtures on a vehicle'
adb('root'); adb('wait-for-device')
adb('install', '-r', 'android-launcher/out/DriveHome-debug.apk')
def nodes():
    adb('shell', 'uiautomator', 'dump', '/data/local/tmp/home-ui.xml')
    return list(ET.fromstring(adb('shell', 'cat', '/data/local/tmp/home-ui.xml')).iter('node'))
def find(label):
    for _ in range(12):
        for node in nodes():
            if node.get('text') == label or node.get('content-desc') in (label, label + ', 선택됨'):
                return node
        time.sleep(0.5)
    raise AssertionError('Visible control missing: ' + label)
def tap(label):
    node = find(label)
    x1, y1, x2, y2 = map(int, re.findall(r'\d+', node.get('bounds')))
    adb('shell', 'input', 'tap', str((x1+x2)//2), str((y1+y2)//2))
def capture(name):
    time.sleep(0.4)
    adb('shell', 'uiautomator', 'dump', '/data/local/tmp/home-ui.xml')
    adb('pull', '/data/local/tmp/home-ui.xml', str(out / (name + '.xml')))
    adb('shell', 'screencap', '-p', '/data/local/tmp/home-shot.png')
    adb('pull', '/data/local/tmp/home-shot.png', str(out / (name + '.png')))

try:
    for size in ['1280x456', '800x480']:
        width, height = map(int, size.split('x'))
        adb('shell', 'wm', 'size', size); adb('shell', 'wm', 'density', '160')
        adb('shell', 'am', 'force-stop', 'kr.drive.home')
        adb('shell', 'am', 'start', '-n', 'kr.drive.home/.DriveHome')
        find('폰 프로젝션')
        capture(size + '-01-home')
        # Clock menu is at the same normalized design location in both display sizes.
        scale = min(width / 1280, height / 456)
        x = int((width - 1280*scale)/2 + 170*scale)
        y = int((height - 456*scale)/2 + 120*scale)
        adb('shell', 'input', 'swipe', str(x), str(y), str(x), str(y), '900')
        find('배경화면 변경'); capture(size + '-02-launcher-menu')
        tap('배경화면 변경'); find('내 차량'); capture(size + '-03-wallpaper-root')
        tap('기본 배경화면'); find('블루 호라이즌'); capture(size + '-04-default-wallpapers')
        adb('shell', 'input', 'keyevent', '4')
        tap('내 차량'); capture(size + '-05-my-vehicle')
        adb('shell', 'input', 'keyevent', '4')
        find('내 차량')
        adb('shell', 'input', 'keyevent', '4')
        find('배경화면 변경')
        adb('shell', 'input', 'keyevent', '4')
        find('폰 프로젝션')
    print('PASS: native APK startup, clock hold, wallpaper folders and back navigation at two resolutions. OEM connections not tested.')
finally:
    (out / 'logcat.txt').write_text(adb('logcat', '-d'), encoding='utf-8')
    adb('shell', 'wm', 'size', 'reset'); adb('shell', 'wm', 'density', 'reset')
