from playwright.sync_api import sync_playwright
from itertools import product
from base64 import b64encode
import os
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from threading import Thread
root = Path(__file__).resolve().parent.parent
handler = partial(SimpleHTTPRequestHandler, directory=str(root))
server = ThreadingHTTPServer(('127.0.0.1', 0), handler)
Thread(target=server.serve_forever, daemon=True).start()
url = f'http://127.0.0.1:{server.server_port}/index.html'
with sync_playwright() as pw:
    b = pw.chromium.launch(executable_path=os.environ.get('CHROMIUM_PATH', '/usr/bin/chromium'), args=['--no-sandbox'], headless=True)
    page = b.new_page(viewport={'width': 1280, 'height': 480}, timezone_id='Asia/Seoul')
    # January 1 anchors the first greeting in each time-of-day rotation.
    page.clock.set_fixed_time('2026-01-01T09:41:00+09:00')
    errors = []
    page.on('pageerror', lambda e: errors.append(str(e)))
    page.goto(url + '?preview=morning')
    page.evaluate('document.fonts.ready')

    def text_of(id):
        element = page.locator('#' + id)
        if id in ('greeting', 'clock', 'period', 'temperature', 'weather-label', 'narration'):
            assert element.evaluate("""e => {
                const s = getComputedStyle(e);
                return s.color === 'rgb(255, 255, 255)' && s.webkitTextStrokeColor === 'rgb(0, 0, 0)'
                    && s.webkitTextStrokeWidth === '2px' && s.paintOrder === 'stroke';
            }"""), id
        return element.text_content()

    clock_trigger = page.locator('#clock-menu-trigger')
    dialog = page.locator('#launcher-dialog')

    def open_menu():
        clock_trigger.press('Enter')
        assert text_of('demo-title') == '런처 메뉴'

    def open_settings():
        open_menu()
        page.locator('#settings-button').click()

    def cancel_settings():
        page.locator('[data-close]').click()
        assert text_of('demo-title') == '런처 메뉴'
        page.get_by_role('button', name='닫기', exact=True).click()

    def submit():
        page.locator('#demo-settings [type=submit]').click()

    def choose(name, value):
        page.locator('select[name=' + name + ']').select_option(value)

    # Only a stationary single-pointer hold opens the launcher menu.
    clock_trigger.click()
    assert not dialog.is_visible()
    r = clock_trigger.bounding_box()
    x, y = r['x'] + 20, r['y'] + 20
    page.mouse.move(x, y)
    page.mouse.down()
    page.mouse.move(x + 16, y)
    page.wait_for_timeout(650)
    page.mouse.up()
    assert not dialog.is_visible()
    for cancellation in ['pointercancel', 'second-touch']:
        contacts = dict(pointerId=20, pointerType='touch', isPrimary=True, button=0, clientX=x, clientY=y)
        clock_trigger.dispatch_event('pointerdown', contacts)
        if cancellation == 'pointercancel':
            clock_trigger.dispatch_event('pointercancel', contacts)
        else:
            other = {**contacts, 'pointerId': 21, 'isPrimary': False}
            page.locator('body').dispatch_event('pointerdown', other)
            page.locator('body').dispatch_event('pointerup', other)
        page.wait_for_timeout(650)
        clock_trigger.dispatch_event('pointerup', contacts)
        assert not dialog.is_visible()
    page.mouse.move(x, y)
    page.mouse.down()
    dialog.wait_for(state='visible', timeout=1500)
    page.mouse.up()
    assert text_of('demo-title') == '런처 메뉴' and dialog.is_visible()
    page.get_by_role('button', name='배경화면', exact=True).click()
    radios = page.locator('input[name=wallpaper]')
    assert radios.count() == 4 and page.locator('input:checked').input_value() == 'horizon'
    assert page.locator('.wall-image').evaluate_all("""async elements => Promise.all(elements.map(async el => {
        const image = new Image();
        image.src = getComputedStyle(el).backgroundImage.slice(4, -1).replace(/^"|"$/g, '');
        await image.decode();
        return image.naturalWidth === 1920 && image.naturalHeight === 684;
    }))""") == [True] * 4
    def pick_wallpaper(id):
        page.locator(f'label:has(input[value="{id}"])').click()
    pick_wallpaper('bronze-silk')
    assert page.locator('body').get_attribute('data-wallpaper') == 'horizon'
    page.get_by_role('button', name='취소').click()
    assert text_of('demo-title') == '런처 메뉴'
    page.keyboard.press('Escape')
    assert not dialog.is_visible() and clock_trigger.evaluate('(e)=>e===document.activeElement')
    for hotkey in ['Space', 'Shift+F10', 'ContextMenu']:
        clock_trigger.press(hotkey)
        assert text_of('demo-title') == '런처 메뉴'
        page.keyboard.press('Escape')
    for id in ['bronze-silk', 'moonlit-ridge', 'forest-glass', 'horizon']:
        open_menu()
        page.locator('#wallpaper-button').click()
        pick_wallpaper(id)
        page.get_by_role('button', name='적용').click()
        assert not dialog.is_visible()
        page.reload()
        assert page.locator('body').get_attribute('data-wallpaper') == id
        assert id in page.locator('.shell').evaluate('(e)=>getComputedStyle(e).backgroundImage')
    page.evaluate("localStorage.setItem('gen5w.wallpaper','removed-background')")
    page.reload()
    assert page.locator('body').get_attribute('data-wallpaper') == 'horizon'
    open_menu()
    page.locator('#wallpaper-button').click()
    page.keyboard.press('Escape')
    assert text_of('demo-title') == '런처 메뉴'
    page.keyboard.press('Escape')
    print('Clock hold and three keyboard entries, tap/drag/cancel/multitouch, four decoded wallpapers, apply/cancel/back/reload and legacy default passed')
    name_field = page.locator('[name=deviceName]')
    connection_label = page.locator('#connection-mode')
    expected_connection = {
        'carplay': ('iPhone 16 Pro', 'Apple CarPlay'),
        'android': ('Galaxy S24', 'Android Auto'),
        'bluetooth': ('Galaxy S24', 'Bluetooth'),
        'none': ('연결된 기기 없음', ''),
    }
    assert text_of('clock') == '09:41' and text_of('period') == '오전' and (text_of('greeting') == '좋은 아침입니다')
    assert text_of('profile-name') == '민준 님'
    profile = page.locator('#profile-name')
    for raw, expected in [('  지영  ', '지영 님'), ('지영님', '지영 님'),
                          ('지영 님 님', '지영 님'), (' 님 ', ''), ('  ', '')]:
        open_settings()
        page.locator('[name=profileName]').fill(raw)
        submit()
        assert text_of('profile-name') == expected and profile.is_visible() == bool(expected)
    open_settings()
    page.locator('[name=profileName]').fill('미적용')
    cancel_settings()
    assert not profile.is_visible()
    print('Profile: separate line, spacing, repeated honorific, missing identity and cancellation passed')
    for time, expect, period in [('04:59', '편안한 밤 되세요', '오전'), ('05:00', '좋은 아침입니다', '오전'), ('11:59', '좋은 아침입니다', '오전'), ('12:00', '좋은 오후입니다', '오후'), ('17:59', '좋은 오후입니다', '오후'), ('18:00', '좋은 저녁입니다', '오후'), ('21:59', '좋은 저녁입니다', '오후'), ('22:00', '편안한 밤 되세요', '오후'), ('00:00', '편안한 밤 되세요', '오전')]:
        open_settings()
        page.locator('[name=time]').fill(time)
        submit()
        assert text_of('greeting') == expect and text_of('period') == period, (time, text_of('greeting'))
    print('Time greeting/period: 9 boundaries plus 09:41 preview')

    def open_clock_settings():
        open_menu()
        page.get_by_role('button', name='시계 설정', exact=True).click()
        assert text_of('demo-title') == '시계 설정'

    def choose_format(value):
        name = '24시간제' if value == '24' else '12시간제 (오전·오후)'
        page.get_by_role('radio', name=name, exact=True).check()

    def sample_time(value):
        open_settings()
        page.locator('[name=time]').fill(value)
        submit()

    period_label = page.locator('#period')
    assert page.locator('body').get_attribute('data-clock-format') == '12'
    for time, displayed, period in [('00:07', '12:07', '오전'), ('12:07', '12:07', '오후'), ('23:07', '11:07', '오후')]:
        sample_time(time)
        assert text_of('clock') == displayed and text_of('period') == period and period_label.is_visible()
    for action in ['취소', 'Escape']:
        open_clock_settings()
        choose_format('24')
        assert text_of('clock') == '11:07' and period_label.is_visible()
        if action == '취소':
            page.get_by_role('button', name=action).click()
        else:
            page.keyboard.press(action)
        assert text_of('demo-title') == '런처 메뉴'
        assert page.locator('#clock-settings-button').evaluate('(e)=>e === document.activeElement')
        page.keyboard.press('Escape')
        assert page.evaluate("localStorage.getItem('gen5w.clockFormat')") is None
    sample_time('12:07')
    hold_area = clock_trigger.bounding_box()
    period_area = period_label.bounding_box()
    open_clock_settings()
    choose_format('24')
    page.get_by_role('button', name='적용').click()
    assert not dialog.is_visible() and not period_label.is_visible()
    assert clock_trigger.bounding_box() == hold_area
    page.mouse.move(period_area['x'] + 2, period_area['y'] + 2)
    page.mouse.down()
    dialog.wait_for(state='visible', timeout=1500)
    page.mouse.up()
    assert text_of('demo-title') == '런처 메뉴'
    page.keyboard.press('Escape')
    page.reload()
    assert not period_label.is_visible()
    open_clock_settings()
    assert page.get_by_role('radio', name='24시간제', exact=True).is_checked()
    choose_format('12')
    page.get_by_role('button', name='취소').click()
    page.keyboard.press('Escape')
    for time in ['00:07', '12:07', '23:07']:
        sample_time(time)
        assert text_of('clock') == time and not period_label.is_visible()
        assert page.get_by_role('button', name=time, exact=True).count() == 1
    open_clock_settings()
    choose_format('12')
    page.get_by_role('button', name='적용').click()
    assert text_of('clock') == '11:07' and text_of('period') == '오후' and period_label.is_visible()
    page.reload()
    assert page.evaluate("localStorage.getItem('gen5w.clockFormat')") == '12' and period_label.is_visible()
    page.evaluate("localStorage.setItem('gen5w.clockFormat', 'obsolete')")
    page.reload()
    assert page.locator('body').get_attribute('data-clock-format') == '12' and period_label.is_visible()
    print('12/24-hour clock passed midnight, noon, 23:07, apply/reload, cancel/escape, menu focus and long-press target checks.')
    for projection, bt in product(('carplay', 'android', 'none'), ('on', 'off')):
        open_settings()
        choose('projection', projection)
        choose('bluetooth', bt)
        submit()
        connection = 'bluetooth' if projection == 'none' and bt == 'on' else projection
        expected_name, expected_label = expected_connection[connection]
        assert text_of('device-name') == expected_name
        assert text_of('connection-mode') == expected_label
        assert connection_label.is_visible() == bool(expected_label)
        track = page.locator('#now-playing')
        assert track.is_visible() == bool(expected_label)
        if expected_label:
            assert text_of('now-playing').startswith('♪ ')
            track.evaluate("node => node.textContent = node.textContent.repeat(25)")
            assert track.evaluate('''node => {
                const box = node.getBoundingClientRect();
                const connection = document.querySelector('#connection-mode').getBoundingClientRect();
                const button = document.querySelector('#projection-button').getBoundingClientRect();
                return box.top >= connection.bottom && box.bottom <= button.bottom &&
                       node.scrollWidth > node.clientWidth && getComputedStyle(node).textOverflow === 'ellipsis';
            }''')
            track.click()
        else:
            page.locator('#projection-button').click()
        desc = text_of('demo-description')
        title = text_of('demo-title')
        if projection == 'none':
            assert ('블루투스만' if bt == 'on' else '연결된 휴대폰이 없습니다') in desc
        else:
            assert ('Apple CarPlay' if projection == 'carplay' else 'Android Auto') in title
        page.keyboard.press('Escape')
    print('Projection: device, active label and entry paths across six states passed')
    open_settings()
    assert name_field.is_disabled()
    choose('projection', 'android')
    name_field.fill('서준의 갤럭시')
    choose('projection', 'carplay')
    assert name_field.input_value() == 'iPhone 16 Pro'
    name_field.fill('   ')
    choose('projection', 'android')
    assert name_field.input_value() == '서준의 갤럭시'
    submit()
    assert text_of('device-name') == '서준의 갤럭시'
    open_settings()
    choose('projection', 'carplay')
    submit()
    assert text_of('device-name') == '연결된 휴대폰' and text_of('connection-mode') == 'Apple CarPlay'
    open_settings()
    name_field.fill('저장하지 않을 이름')
    cancel_settings()
    assert text_of('device-name') == '연결된 휴대폰'
    print('Per-mode name edits, switching, blank-name fallback and cancellation passed')
    page.locator('#home-button').click()
    assert 'Gen5W' in text_of('demo-title')
    page.locator('[data-close]').click()
    assert page.locator('#home-button').evaluate('(e)=>e===document.activeElement')
    for weather, temp, shown, phrase in [
        ('clear', '0', '맑음', '하늘이 맑아요. 기온은 0도예요.'),
        ('cloudy', '8', '흐림', '하늘이 흐려요. 기온은 8도예요.'),
        ('rain', '20', '비', '지금 비가 내려요. 기온은 20도예요.'),
        ('snow', '-5', '눈', '지금 눈이 내려요. 기온은 영하 5도예요.'),
        ('unknown', '30', '날씨 정보 없음', '지금 기온은 30도로 더워요.'),
        ('unknown', '', '날씨 정보 없음', '날씨 정보를 기다리고 있어요.'),
        ('rain', '', '비', '지금 비가 내려요.'),
        ('clear', '24', '맑음', '하늘이 맑아요. 기온은 24도예요.'),
        ('clear', '30', '맑음', '하늘이 맑아요. 기온은 30도로 더워요.'),
    ]:
        open_settings()
        choose('weather', weather)
        page.locator('[name=temperature]').fill(temp)
        submit()
        assert text_of('temperature') == (temp + '°' if temp else '—') and text_of('weather-label') == shown and (phrase == text_of('narration'))
        assert page.locator('#weather-icon').get_attribute('data-weather') == weather
    open_settings()
    choose('weather', 'rain')
    cancel_settings()
    assert text_of('weather-label') == '맑음'
    print('Weather, temperature and commentary: 9 scenarios; cancel, return and focus restoration passed')
    page.goto(url)
    page.evaluate('document.fonts.ready')
    assert page.evaluate('new Date().getHours() % 12 || 12') == int(text_of('clock').split(':')[0])
    assert page.locator('main button').count() == 3
    assert page.locator('.weather button, .weather [role=button], .weather [tabindex]').count() == 0
    page.locator('#narration').click()
    assert not page.locator('#launcher-dialog').is_visible()
    ap = page.locator('#ap-status')
    assert '확인 안 됨' in ap.get_attribute('aria-label') and ap.get_attribute('data-tone') == 'unknown'
    ap_samples = [
        ('ready', 'healthy', '정상'), ('stale', 'unknown', '확인 안 됨'),
        ('unrecognized', 'error', '인식 안 됨'), ('driver', 'error', '드라이버 문제'),
        ('stopped', 'error', '서비스 멈춤'), ('failed', 'error', '오류'),
        ('replug', 'pending', '다시 꽂기 필요'), ('waiting', 'unknown', '준비 중'),
        ('missing', 'unknown', '확인 안 됨'),
    ]
    colors = {'unknown': 'rgb(159, 171, 187)', 'error': 'rgb(237, 145, 140)',
              'pending': 'rgb(237, 188, 106)', 'healthy': 'rgb(132, 206, 171)'}
    for report, tone, label in ap_samples:
        open_settings()
        choose('apState', report)
        submit()
        assert ap.get_attribute('data-tone') == tone and label in ap.get_attribute('aria-label')
        assert not ap.inner_text().strip() and ap.locator('svg').count() == 1
        assert ap.get_attribute('title') == ap.get_attribute('aria-label')
        assert 'Wi-Fi 상태' in ap.get_attribute('aria-label')
        assert page.locator('#ap-glyph path').first.evaluate('(e)=>getComputedStyle(e).stroke') == colors[tone]
        if report == 'replug':
            assert '뽑았다가 다시 꽂아 주세요' in ap.get_attribute('aria-label')
        ap.click()
        assert not page.locator('#launcher-dialog').is_visible()
    open_settings()
    choose('apState', 'ready')
    cancel_settings()
    assert ap.get_attribute('data-tone') == 'unknown'
    page.get_by_role('button', name='네메시스 매니저 열기').click()
    assert text_of('demo-title') == '네메시스 매니저 미리보기'
    page.locator('[data-close]').click()
    assert page.locator('#nemesis-button').evaluate('(e)=>e===document.activeElement')
    assert page.locator('#nemesis-glyph').evaluate('(img)=>img.tagName === "IMG" && img.complete && img.naturalWidth === 72 && img.naturalHeight === 72 && img.alt === ""')
    shortcut = page.locator('#nemesis-button')
    assert not shortcut.inner_text().strip() and shortcut.get_attribute('title') is None
    icon = page.locator('#nemesis-glyph')
    assert icon.evaluate('''img => {
        const home = document.querySelector('.home .glyph');
        return getComputedStyle(img).opacity === getComputedStyle(home).opacity
            && getComputedStyle(document.querySelector('#nemesis-tone feFlood')).floodColor === getComputedStyle(home).stroke;
    }''')
    # Inspect the rendered mark. Luminance should survive inside the large disc as opacity,
    # while the RGB of every clearly visible pixel should match the Home outline.
    transparent = ':root,body,.shell,.nemesis { background: transparent !important }'
    capture = b64encode(icon.screenshot(omit_background=True, style=transparent)).decode('ascii')
    assert page.evaluate('''async encoded => {
        const image = new Image();
        image.src = 'data:image/png;base64,' + encoded;
        await image.decode();
        const canvas = document.createElement('canvas');
        canvas.width = image.width;
        canvas.height = image.height;
        const context = canvas.getContext('2d');
        context.drawImage(image, 0, 0);
        const pixels = context.getImageData(0, 0, canvas.width, canvas.height).data;
        const interior = [];
        const ink = [212, 225, 239];
        for (let y = 0; y < canvas.height; y++) {
            for (let x = 0; x < canvas.width; x++) {
                const index = (y * canvas.width + x) * 4;
                const alpha = pixels[index + 3];
                if (alpha >= 64 && ink.some((v, k) => Math.abs(pixels[index + k] - v) > 6)) return false;
                if (x >= 8 && x <= 14 && y >= 8 && y <= 14) interior.push(alpha);
            }
        }
        return Math.min(...interior) > 0 && Math.max(...interior) - Math.min(...interior) >= 75;
    }''', capture)
    print('Wi-Fi status: 9 icon-only states with color, accessible text and hover descriptions passed; official Manager artwork loads and shortcut returns focus')
    long_name = '아주 긴 휴대폰 이름 ' * 20 + '<b>test</b>'
    open_settings()
    name_field.fill(long_name)
    choose('apState', 'driver')
    page.locator('[name=profileName]').fill('아주 긴 프로필 이름 ' * 12)
    submit()
    assert text_of('device-name') == long_name
    assert page.locator('#device-name b').count() == 0
    def check_toolbar_spacing(expected):
        glyphs = [page.locator(s).bounding_box() for s in ['#ap-glyph', '#nemesis-glyph', '#home-button .glyph']]
        xs = [r['x'] + r['width'] / 2 for r in glyphs]
        ys = [r['y'] + r['height'] / 2 for r in glyphs]
        assert max(ys) - min(ys) <= 1
        assert abs(xs[1] - xs[0] - expected) <= .1 and abs(xs[2] - xs[1] - expected) <= .1, xs
        gaps = [glyphs[i + 1]['x'] - glyphs[i]['x'] - glyphs[i]['width'] for i in [0, 1]]
        assert abs(gaps[0] - gaps[1]) <= 1, gaps
        return xs, ys

    for w, h in [(1280, 456), (1280, 480), (1920, 720), (800, 480), (390, 844), (320, 568)]:
        page.set_viewport_size(dict(width=w, height=h))
        xs, ys = check_toolbar_spacing(84 if w > h else 78)
        assert page.evaluate('document.documentElement.scrollWidth <= innerWidth'), (w, h)
        assert profile.evaluate('''node => {
            const greeting = document.querySelector('#greeting').getBoundingClientRect();
            const name = node.getBoundingClientRect();
            const date = document.querySelector('#date').getBoundingClientRect();
            return node.scrollWidth > node.clientWidth && getComputedStyle(node).textOverflow === 'ellipsis'
                && greeting.bottom <= name.top && name.bottom <= date.top;
        }'''), (w, h)
        assert page.locator('#device-name').evaluate('''node => {
            const tile = node.closest('button').getBoundingClientRect();
            const name = node.getBoundingClientRect();
            const mode = document.querySelector('#connection-mode').getBoundingClientRect();
            const title = document.querySelector('.projection .title').getBoundingClientRect();
            return getComputedStyle(node).textOverflow === 'ellipsis' && node.scrollWidth > node.clientWidth
                && title.bottom <= name.top && Math.abs(title.left - name.left) < 1
                && name.right <= tile.right && name.bottom <= mode.top && mode.bottom <= tile.bottom;
        }'''), (w, h)
        projection = page.locator('#projection-button').bounding_box()
        home = page.locator('#home-button').bounding_box()
        weather = page.locator('.weather').bounding_box()
        clock = page.locator('#clock').bounding_box()
        greeting = page.locator('#greeting').bounding_box()
        glyph = page.locator('#home-button .glyph').bounding_box()
        assert clock['x'] < w * .1 and clock['y'] < h * .22, (w, h)
        assert clock['y'] + clock['height'] < projection['y'], (w, h)
        assert clock['y'] + clock['height'] < weather['y'], (w, h)
        assert not page.get_by_role('button', name='배경화면', exact=True).is_visible()
        assert not page.get_by_role('button', name='미리보기 설정').is_visible()
        assert home['y'] < projection['y'] and home['x'] + home['width'] >= w * .95, (w, h)
        ap_box = ap.bounding_box()
        nemesis = page.locator('#nemesis-button').bounding_box()
        manager_glyph = page.locator('#nemesis-glyph').bounding_box()
        assert ap_box['x'] + ap_box['width'] <= nemesis['x'] and nemesis['x'] + nemesis['width'] <= home['x']
        assert ap_box['width'] == home['width'] == nemesis['width'] == 72
        assert nemesis['width'] == home['width'] >= 72 and nemesis['height'] == home['height'] >= 44
        assert manager_glyph['width'] == manager_glyph['height'] == glyph['width'] == glyph['height'] == 22
        assert manager_glyph['y'] == glyph['y']
        assert all(page.locator(selector).evaluate('(e)=>e.scrollWidth <= e.clientWidth')
                   for selector in ['#ap-status', '#utility-strip', '#nemesis-button'])
        if w < h:
            assert home['y'] + home['height'] <= clock['y']
        else:
            assert greeting['x'] + greeting['width'] <= ap_box['x']
        assert glyph['width'] <= 24 and glyph['height'] <= 24
        assert page.get_by_role('button', name='기본 홈 돌아가기', exact=True).count() == 1
        assert not text_of('home-button').strip()
        if w > h:
            assert clock['x'] + clock['width'] < greeting['x']
            assert home['width'] >= 72 and home['height'] >= 72
            projection_end = projection['x'] + projection['width']
            assert projection_end <= weather['x'] - w * .04
            assert abs(weather['y'] - projection['y']) < 1
            assert page.evaluate('''([x, y]) => !document.elementFromPoint(x, y).closest('button,a,[tabindex]')''',
                                 [(weather['x'] + projection_end) / 2, projection['y'] + projection['height'] / 2])
            assert page.evaluate('''([x, y]) => !document.elementFromPoint(x, y).closest('button,a,[tabindex]')''',
                                 [home['x'] - 8, home['y'] + home['height'] / 2])
        else:
            assert clock['y'] + clock['height'] <= greeting['y']
            assert projection['y'] + projection['height'] <= weather['y'] + 1
        if w == 1280 and h == 456:
            assert page.evaluate('document.documentElement.scrollHeight === innerHeight')
            assert all(abs(x - target) <= .5 for x, target in zip(xs, [1027.375, 1111.375, 1195.375]))
            assert all(abs(y - 50) <= .5 for y in ys)
            capture = b64encode(page.locator('#utility-strip').screenshot(
                omit_background=True, style=':root,body,.shell,.action { background: transparent !important }')).decode('ascii')
            assert page.evaluate('''async encoded => {
                const image = new Image();
                image.src = 'data:image/png;base64,' + encoded;
                await image.decode();
                const canvas = document.createElement('canvas');
                canvas.width = image.width;
                canvas.height = image.height;
                const context = canvas.getContext('2d');
                context.drawImage(image, 0, 0);
                const centers = [0, 84, 168].map(left => {
                    const pixels = context.getImageData(left, 0, 72, canvas.height).data;
                    const xs = [], ys = [];
                    for (let i = 3; i < pixels.length; i += 4) {
                        if (pixels[i] < 16) continue;
                        xs.push(left + ((i >> 2) % 72));
                        ys.push(Math.floor((i >> 2) / 72));
                    }
                    return [(Math.min(...xs) + Math.max(...xs)) / 2, (Math.min(...ys) + Math.max(...ys)) / 2];
                });
                return centers.every((v, i) => i === 0 ||
                    (Math.abs(v[0] - centers[i - 1][0] - 84) <= 1 && Math.abs(v[1] - centers[0][1]) <= 1));
            }''', capture)
            assert home['width'] == home['height'] == 72
            assert projection['width'] >= 400 and projection['height'] >= 128
            page.mouse.click(home['x'] + 4, home['y'] + 4)
            assert 'Gen5W' in text_of('demo-title')
            page.keyboard.press('Escape')
        open_settings()
        assert page.locator('#launcher-dialog').evaluate('(d)=>d.getBoundingClientRect().height<=innerHeight && d.scrollWidth<=d.clientWidth'), (w, h)
        page.keyboard.press('Escape')
        assert text_of('demo-title') == '런처 메뉴'
        page.keyboard.press('Escape')
    for w, h in [(568, 320), (280, 388)]:
        page.set_viewport_size(dict(width=w, height=h))
        check_toolbar_spacing(78)
        assert page.evaluate('document.documentElement.scrollWidth <= innerWidth')
    print('Layout passed across six viewports; all toolbar centers at 84px or compact 78px spacing including narrow portrait and landscape. Reference raster centers verified within one pixel.')
    mobile = b.new_page(is_mobile=True, has_touch=True)
    mobile.goto(url)
    emulation = mobile.context.new_cdp_session(mobile)
    for width, height, difference in [(390, 844, 70), (844, 390, 32)]:
        mobile.set_viewport_size({'width': width, 'height': height})
        emulation.send('Emulation.setSmallViewportHeightDifferenceOverride', {'difference': difference})
        assert mobile.locator('.shell').evaluate('''element => {
            const box = element.getBoundingClientRect();
            return box.top === 0 && box.bottom >= innerHeight;
        }'''), (width, height, difference)
    mobile.close()
    print('Wallpaper reaches both viewport edges after mobile browser controls retract in portrait and landscape.')
    assert not errors, errors
    print('Uncaught page errors: 0')
    b.close()
server.shutdown()
