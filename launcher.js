(() => {
  'use strict';

  const byId = id => document.getElementById(id);
  const weatherNames = { clear: '맑음', cloudy: '흐림', rain: '비', snow: '눈', unknown: '날씨 정보 없음' };
  const connectionLabels = { carplay: 'Apple CarPlay', android: 'Android Auto', bluetooth: 'Bluetooth' };
  const wallpapers = {
    horizon: '블루 호라이즌',
    'bronze-silk': '브론즈 실크',
    'moonlit-ridge': '달빛 산맥',
    'forest-glass': '포레스트 글라스',
  };
  const wallpaperKey = 'gen5w.wallpaper';
  const clockFormatKey = 'gen5w.clockFormat';
  const apStates = {
    ready: ['healthy', '정상', 'Wi-Fi가 켜져 있습니다'],
    replug: ['pending', '다시 꽂기 필요', '무선랜카드를 뽑았다가 다시 꽂아 주세요'],
    unrecognized: ['error', '인식 안 됨', '무선랜카드가 인식되지 않았습니다'],
    driver: ['error', '드라이버 문제', '무선랜카드 드라이버를 불러오지 못했습니다'],
    stopped: ['error', '서비스 멈춤', 'Wi-Fi 서비스가 멈췄습니다'],
    failed: ['error', '오류', 'Wi-Fi를 켜지 못했습니다'],
    waiting: ['unknown', '준비 중', 'Wi-Fi를 켜는 중입니다'],
    stale: ['unknown', '확인 안 됨', 'Wi-Fi 상태 정보가 늦어지고 있습니다'],
    missing: ['unknown', '확인 안 됨', 'Wi-Fi 상태 정보가 없습니다'],
  };
  const settings = {
    time: new URLSearchParams(location.search).get('preview') === 'morning' ? '09:41' : '',
    profileName: '민준',
    weather: 'clear',
    temperature: 18,
    projection: 'carplay',
    bluetooth: true,
    apState: 'missing',
    deviceNames: { carplay: 'iPhone 16 Pro', android: 'Galaxy S24', bluetooth: 'Galaxy S24' },
  };

  const greetings = [
    ['night', '편안한 밤 되세요', '반가워요, 깊은 밤이네요', '편안한 밤길 되세요', '오늘도 수고하셨어요'],
    ['morning', '좋은 아침입니다', '기분 좋은 출발 되세요', '반가워요, 좋은 아침이에요', '가뿐하게 하루를 열어요'],
    ['afternoon', '좋은 오후입니다', '오늘도 반가워요', '기분 좋은 드라이브 되세요', '여유로운 오후 보내세요'],
    ['evening', '좋은 저녁입니다', '편안한 저녁 드라이브 되세요', '오늘 하루 어땠나요?', '여유로운 저녁 보내세요'],
  ];
  function greeting(now) {
    const hour = now.getHours();
    const row = greetings[hour < 5 || hour >= 22 ? 0 : hour < 12 ? 1 : hour < 18 ? 2 : 3];
    const dayIndex = (Date.UTC(now.getFullYear(), now.getMonth(), now.getDate()) - Date.UTC(now.getFullYear(), 0, 1)) / 86400000;
    return [row[0], row[1 + dayIndex % (row.length - 1)]];
  }

  function weatherMessage(weather, temperature) {
    const sky = { clear: '하늘이 맑아요.', cloudy: '하늘이 흐려요.', rain: '지금 비가 내려요.', snow: '지금 눈이 내려요.' }[weather] || '';
    if (!Number.isFinite(temperature)) return sky || '날씨 정보를 기다리고 있어요.';
    const degrees = Math.round(temperature);
    const value = degrees < 0 ? '영하 ' + Math.abs(degrees) : String(degrees);
    const ending = degrees <= -10 ? '도로 많이 추워요.' : degrees >= 30 ? '도로 더워요.' : '도예요.';
    return (sky ? sky + ' 기온은 ' : '지금 기온은 ') + value + ending;
  }

  function setText(id, value) {
    const node = byId(id);
    if (node && node.textContent !== value) node.textContent = value;
  }

  function renderClock() {
    const now = new Date();
    if (settings.time) {
      const [hours, minutes] = settings.time.split(':').map(Number);
      now.setHours(hours, minutes, 0, 0);
    }
    const hours = now.getHours();
    const [daypart, message] = greeting(now);
    const displayHours = document.body.dataset.clockFormat === '24' ? hours : hours % 12 || 12;
    setText('clock', String(displayHours).padStart(2, '0') + ':' + String(now.getMinutes()).padStart(2, '0'));
    setText('period', hours < 12 ? '오전' : '오후');
    setText('date', (now.getMonth() + 1) + '월 ' + now.getDate() + '일 ' + '일월화수목금토'[now.getDay()] + '요일');
    setText('greeting', message);
    document.body.dataset.daypart = daypart;
  }

  function activeConnection(projection, bluetooth) {
    if (projection !== 'none') return projection;
    return bluetooth ? 'bluetooth' : '';
  }

  function render() {
    renderClock();
    const baseName = settings.profileName.trim().replace(/(?:\s*님)+$/, '').trimEnd();
    const displayName = baseName ? baseName + ' 님' : '';
    setText('profile-name', displayName);
    byId('profile-name').title = displayName;
    byId('profile-name').hidden = !displayName;
    const [tone, apLabel, reason] = apStates[settings.apState] || apStates.missing;
    const apStatus = byId('ap-status');
    apStatus.dataset.tone = tone;
    apStatus.setAttribute('aria-label', 'Wi-Fi 상태 ' + apLabel + '. ' + reason);
    apStatus.title = apStatus.getAttribute('aria-label');
    const { weather, temperature, projection, bluetooth } = settings;
    document.body.dataset.weather = weather;
    document.body.dataset.projection = projection;
    document.body.dataset.bluetooth = String(bluetooth);
    if (byId('weather-icon')) byId('weather-icon').dataset.weather = weather;
    setText('weather-label', weatherNames[weather]);
    setText('temperature', temperature === null ? '—' : temperature + '°');
    setText('narration', weatherMessage(weather, temperature));
    const connection = activeConnection(projection, bluetooth);
    const deviceName = connection ? settings.deviceNames[connection] || '연결된 휴대폰' : '연결된 기기 없음';
    setText('device-name', deviceName);
    byId('device-name').title = deviceName;
    const label = connectionLabels[connection] || '';
    setText('connection-mode', label);
    byId('connection-mode').hidden = !label;
    // Sample metadata for the browser preview.
    setText('now-playing', connection ? '♪ 밤편지 · 아이유' : '');
    byId('now-playing').hidden = !connection;
  }

  function initialize() {
    function applyClockFormat(format) {
      const selected = format === '24' ? '24' : '12';
      document.body.dataset.clockFormat = selected;
      byId('clock-menu-trigger').setAttribute('aria-labelledby', selected === '24' ? 'clock' : 'clock period');
    }
    function applyWallpaper(id) {
      const selected = Object.prototype.hasOwnProperty.call(wallpapers, id) ? id : 'horizon';
      document.body.dataset.wallpaper = selected;
      document.body.style.setProperty('--active-wallpaper', 'var(--wall-' + selected + ')');
    }
    let savedWallpaper = null;
    let savedClockFormat = null;
    try {
      savedWallpaper = localStorage.getItem(wallpaperKey);
      savedClockFormat = localStorage.getItem(clockFormatKey);
    } catch { /* Storage can be unavailable for local files. */ }
    applyWallpaper(savedWallpaper);
    applyClockFormat(savedClockFormat);
    render();
    setInterval(renderClock, 1000);
    document.addEventListener('visibilitychange', () => {
      if (!document.hidden) renderClock();
    });

    const style = document.createElement('style');
    style.textContent = `
#launcher-dialog,#launcher-status{font-family:inherit;color:#f1f6f8}
#launcher-dialog{box-sizing:border-box;margin:auto;width:min(440px,calc(100vw - 24px));max-height:calc(100dvh - 24px);overflow:auto;border:1px solid #46616e;border-radius:18px;background:#10222b;color-scheme:dark;box-shadow:0 24px 90px #0009;padding:clamp(18px,3.2vh,30px);font-size:15px;text-align:left}
#launcher-dialog::backdrop{background:#02090dd9}
#launcher-dialog *{box-sizing:border-box}
#launcher-dialog h2{margin:2px 0 12px;font-weight:650;font-size:24px;letter-spacing:-.05em;color:#fff}
#launcher-dialog p{margin:0 0 18px;color:#b9cbd3;line-height:1.55;word-break:keep-all}
#launcher-dialog button,#launcher-dialog select,#launcher-dialog input{font:inherit;letter-spacing:normal;color:#f2f7fa;text-align:left;background:#1b333e;border:1px solid #49616e;border-radius:8px;min-height:42px;padding:8px 12px;min-width:0;max-width:100%}
#launcher-dialog button{cursor:pointer;text-align:center;font-weight:600}
#launcher-dialog button.demo-primary{background:#a7e1e2;color:#08272a;border-color:transparent}
#launcher-dialog button:focus-visible,#launcher-dialog select:focus-visible,#launcher-dialog input:focus-visible{outline:3px solid #a7e1e2;outline-offset:2px}
#launcher-dialog .demo-controls{display:grid;grid-template-columns:1fr 1fr;gap:12px 14px}
#launcher-dialog .device-field{grid-column:1 / -1}
#launcher-dialog label{display:grid;gap:5px;color:#c3d3d9;font-size:13px;line-height:1.35}
#launcher-dialog label input,#launcher-dialog label select{width:100%;font-size:15px}
#launcher-dialog :disabled{opacity:.45}
#launcher-dialog footer{display:flex;justify-content:flex-end;flex-wrap:wrap;gap:8px;margin-top:20px}
#launcher-dialog .demo-actions{margin-top:18px}
#launcher-dialog .menu-items{display:grid;gap:6px}
#launcher-dialog .menu-items button{text-align:left;padding:12px 14px}
#launcher-dialog .clock-options{display:grid;gap:8px;margin:0;padding:0;border:0}
#launcher-dialog .clock-options label{display:flex;align-items:center;gap:12px;min-height:46px;padding:8px 14px;border:1px solid #49616e;border-radius:8px;background:#1b333e;color:#edf3f6;font-size:16px;cursor:pointer}
#launcher-dialog .clock-options input{width:18px;height:18px;min-height:0;margin:0;padding:0;accent-color:#9adad1}
#launcher-dialog .wall-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px;margin:0;padding:0;border:0}
#launcher-dialog .wall-choice{position:relative;display:block;cursor:pointer}
#launcher-dialog .wall-choice input{position:absolute;opacity:0;width:1px;height:1px;min-height:0;padding:0}
#launcher-dialog .wall-card{display:block;border:2px solid #435461;border-radius:8px;overflow:hidden;background:#111d28}
#launcher-dialog .wall-image{display:block;aspect-ratio:2.82;background-position:center;background-size:cover}
#launcher-dialog .wall-caption{display:flex;align-items:center;justify-content:space-between;min-height:33px;padding:6px 9px;color:#ecf1f6;font-size:14px}
#launcher-dialog .wall-choice input:checked + .wall-card{border-color:#9adad1}
#launcher-dialog .wall-choice input:checked + .wall-card .wall-caption::after{content:'✓';color:#9adad1;font-weight:600}
#launcher-dialog .wall-choice input:focus-visible + .wall-card{outline:2px solid white;outline-offset:2px}
#launcher-status{position:fixed;left:50%;bottom:4%;transform:translateX(-50%);background:#0a1b22f5;border:1px solid #61848e;color:#fff;padding:11px 18px;border-radius:12px;text-align:center;font-size:15px;line-height:1.5;max-width:92vw;width:max-content;z-index:20;pointer-events:none}
#launcher-status:empty{display:none}
@media(max-height:480px){#launcher-dialog{padding:16px 20px}#launcher-dialog h2{font-size:21px}#launcher-dialog h2,#launcher-dialog p{margin-bottom:8px}#launcher-dialog .demo-controls{gap:6px 12px}#launcher-dialog footer{margin-top:12px}}
@media(max-width:350px){#launcher-dialog .demo-controls{grid-template-columns:1fr}}`;
    document.head.append(style);

    const dialog = document.createElement('dialog');
    dialog.id = 'launcher-dialog';
    dialog.setAttribute('aria-labelledby', 'demo-title');
    document.body.append(dialog);
    let status = byId('launcher-status');
    if (!status) {
      status = document.createElement('div');
      status.id = 'launcher-status';
      document.body.append(status);
    }
    status.setAttribute('role', 'status');
    status.setAttribute('aria-live', 'polite');
    let noticeTimer;
    function notify(message) {
      clearTimeout(noticeTimer);
      status.textContent = message;
      noticeTimer = setTimeout(() => { status.textContent = ''; }, 4800);
    }

    function openDialog(content, view = '') {
      status.textContent = '';
      dialog.dataset.view = view;
      dialog.innerHTML = content;
      if (!dialog.open) dialog.showModal();
      else dialog.querySelector('input,select,button')?.focus();
    }
    dialog.addEventListener('click', event => {
      if (event.target !== dialog) return;
      const bounds = dialog.getBoundingClientRect();
      if (event.clientX < bounds.left || event.clientX > bounds.right || event.clientY < bounds.top || event.clientY > bounds.bottom) dismissDialog();
    });

    const clockTrigger = byId('clock-menu-trigger');
    function showMenu(focusId = 'wallpaper-button') {
      if (!dialog.open) clockTrigger.focus({ preventScroll: true });
      openDialog(`<h2 id="demo-title">런처 메뉴</h2>
        <div class="menu-items">
          <button type="button" id="wallpaper-button">배경화면</button>
          <button type="button" id="clock-settings-button">시계 설정</button>
          <button type="button" id="settings-button">미리보기 설정</button>
        </div><footer><button type="button" data-close>닫기</button></footer>`, 'menu');
      byId('wallpaper-button').onclick = showWallpapers;
      byId('clock-settings-button').onclick = showClockSettings;
      byId('settings-button').onclick = showSettings;
      dialog.querySelector('[data-close]').onclick = () => dialog.close();
      byId(focusId).focus();
    }
    function dismissDialog() {
      if (dialog.dataset.view === 'wallpaper') showMenu('wallpaper-button');
      else if (dialog.dataset.view === 'clock-settings') showMenu('clock-settings-button');
      else if (dialog.dataset.view === 'menu-settings') showMenu('settings-button');
      else dialog.close();
    }
    dialog.addEventListener('cancel', event => { event.preventDefault(); dismissDialog(); });
    function showClockSettings() {
      openDialog(`<h2 id="demo-title">시계 설정</h2><form id="clock-settings-form">
        <fieldset class="clock-options" aria-label="시간 표시 형식">
          <label><input type="radio" name="clockFormat" value="12">12시간제 (오전·오후)</label>
          <label><input type="radio" name="clockFormat" value="24">24시간제</label>
        </fieldset>
        <footer><button type="button" data-close>취소</button><button type="submit" class="demo-primary">적용</button></footer>
        </form>`, 'clock-settings');
      const form = byId('clock-settings-form');
      form.elements.clockFormat.value = document.body.dataset.clockFormat;
      form.querySelector('input:checked').focus();
      form.querySelector('[data-close]').onclick = dismissDialog;
      form.onsubmit = event => {
        event.preventDefault();
        const format = form.elements.clockFormat.value;
        applyClockFormat(format);
        renderClock();
        dialog.close();
        try {
          localStorage.setItem(clockFormatKey, format);
        } catch {
          notify('시계 설정을 적용했습니다. 이 환경에서는 선택을 저장할 수 없습니다.');
        }
      };
    }
    function showWallpapers() {
      const cards = Object.entries(wallpapers).map(([id, name]) =>
        `<label class="wall-choice"><input type="radio" name="wallpaper" value="${id}">
          <span class="wall-card"><span aria-hidden="true" class="wall-image" style="background-image:var(--wall-${id})"></span>
          <span class="wall-caption">${name}</span></span></label>`).join('');
      openDialog(`<h2 id="demo-title">배경화면</h2><form id="wallpaper-form">
        <fieldset class="wall-grid" aria-label="배경화면 선택">${cards}</fieldset>
        <footer><button type="button" data-close>취소</button><button type="submit" class="demo-primary">적용</button></footer>
        </form>`, 'wallpaper');
      const form = byId('wallpaper-form');
      form.elements.wallpaper.value = document.body.dataset.wallpaper;
      form.querySelector('input:checked').focus();
      form.querySelector('[data-close]').onclick = dismissDialog;
      form.onsubmit = event => {
        event.preventDefault();
        const id = form.elements.wallpaper.value;
        applyWallpaper(id);
        dialog.close();
        try {
          localStorage.setItem(wallpaperKey, id);
          notify(wallpapers[id] + ' 배경화면을 적용했습니다.');
        } catch {
          notify('배경화면을 적용했습니다. 이 환경에서는 선택을 저장할 수 없습니다.');
        }
      };
    }

    const pointers = new Set();
    let hold;
    let suppressHoldClick = false;
    function cancelHold() {
      if (!hold) return;
      clearTimeout(hold.timer);
      hold = null;
    }
    window.addEventListener('pointerdown', event => {
      if (!pointers.size) suppressHoldClick = false;
      pointers.add(event.pointerId);
      if (pointers.size > 1) cancelHold();
    }, true);
    clockTrigger.addEventListener('pointerdown', event => {
      if (event.button !== 0 || !event.isPrimary || pointers.size !== 1 || dialog.open) return;
      cancelHold();
      hold = { id: event.pointerId, x: event.clientX, y: event.clientY };
      hold.timer = setTimeout(() => {
        hold = null;
        suppressHoldClick = true;
        showMenu();
      }, 550);
    });
    window.addEventListener('pointermove', event => {
      if (hold && hold.id === event.pointerId && Math.hypot(event.clientX - hold.x, event.clientY - hold.y) > 8) cancelHold();
    }, true);
    function releasePointer(event) {
      pointers.delete(event.pointerId);
      if (hold && hold.id === event.pointerId) cancelHold();
    }
    window.addEventListener('pointerup', releasePointer, true);
    window.addEventListener('pointercancel', releasePointer, true);
    window.addEventListener('blur', () => { cancelHold(); pointers.clear(); });
    document.addEventListener('visibilitychange', () => {
      if (document.hidden) { cancelHold(); pointers.clear(); }
    });
    document.addEventListener('click', event => {
      if (!suppressHoldClick || event.detail === 0) return;
      suppressHoldClick = false;
      event.preventDefault();
      event.stopImmediatePropagation();
    }, true);
    clockTrigger.addEventListener('contextmenu', event => event.preventDefault());
    clockTrigger.addEventListener('keydown', event => {
      if (!['Enter', ' ', 'ContextMenu'].includes(event.key) && !(event.shiftKey && event.key === 'F10')) return;
      event.preventDefault();
      if (!event.repeat && !dialog.open) showMenu();
    });
    clockTrigger.addEventListener('click', event => {
      if (event.detail === 0 && !dialog.open) showMenu();
    });

    function showSettings() {
      const view = dialog.dataset.view === 'menu' ? 'menu-settings' : 'settings';
      openDialog(`
        <h2 id="demo-title">미리보기 설정</h2>
        <p>시안에 표시할 시각, 날씨와 연결 상태를 선택하세요.</p>
        <form id="demo-settings">
          <div class="demo-controls">
            <label>시계<select name="clockMode"><option value="live">현재 시각</option><option value="fixed">고정 시각</option></select></label>
            <label>고정 시각<input name="time" type="time" required></label>
            <label class="device-field">운전자 프로필 이름<input name="profileName" type="text" autocomplete="off" placeholder="프로필 없음"></label>
            <label>날씨<select name="weather"><option value="clear">맑음</option><option value="cloudy">흐림</option><option value="rain">비</option><option value="snow">눈</option><option value="unknown">정보 없음</option></select></label>
            <label>기온 (°C)<input name="temperature" type="number" inputmode="numeric" min="-60" max="65" step="1" placeholder="정보 없음"></label>
            <label>폰 프로젝션<select name="projection"><option value="carplay">Apple CarPlay</option><option value="android">Android Auto</option><option value="none">연결 안 됨</option></select></label>
            <label>블루투스<select name="bluetooth"><option value="on">연결됨</option><option value="off">연결 안 됨</option></select></label>
            <label class="device-field">표시할 기기 이름<input name="deviceName" type="text" autocomplete="off" placeholder="이름 정보 없음"></label>
            <label class="device-field">Wi-Fi 상태
              <select name="apState">
                <option value="missing">확인 안 됨 (정보 없음)</option><option value="stale">확인 안 됨 (정보 늦음)</option>
                <option value="waiting">준비 중</option><option value="unrecognized">무선랜카드 인식 안 됨</option>
                <option value="driver">드라이버 문제</option><option value="stopped">서비스 멈춤</option>
                <option value="failed">오류</option><option value="replug">다시 꽂기 필요</option>
                <option value="ready">정상</option>
              </select>
            </label>
          </div>
          <footer><button type="button" data-close>취소</button><button type="submit" class="demo-primary">적용</button></footer>
        </form>`, view);
      const form = byId('demo-settings');
      const fields = form.elements;
      fields.clockMode.value = settings.time ? 'fixed' : 'live';
      fields.profileName.value = settings.profileName;
      const now = new Date();
      fields.time.value = settings.time || String(now.getHours()).padStart(2, '0') + ':' + String(now.getMinutes()).padStart(2, '0');
      fields.time.disabled = !settings.time;
      fields.clockMode.onchange = () => { fields.time.disabled = fields.clockMode.value !== 'fixed'; };
      fields.weather.value = settings.weather;
      fields.temperature.value = settings.temperature === null ? '' : settings.temperature;
      fields.projection.value = settings.projection;
      fields.bluetooth.value = settings.bluetooth ? 'on' : 'off';
      fields.apState.value = settings.apState;
      const draftNames = { ...settings.deviceNames };
      let connection;
      function syncDeviceField() {
        connection = activeConnection(fields.projection.value, fields.bluetooth.value === 'on');
        fields.deviceName.disabled = !connection;
        fields.deviceName.value = connection ? draftNames[connection] : '';
        fields.deviceName.placeholder = connection ? '이름 정보 없음' : '연결된 기기 없음';
      }
      fields.deviceName.oninput = () => { if (connection) draftNames[connection] = fields.deviceName.value; };
      fields.projection.onchange = fields.bluetooth.onchange = syncDeviceField;
      syncDeviceField();
      dialog.querySelector('[data-close]').onclick = dismissDialog;
      form.onsubmit = event => {
        event.preventDefault();
        settings.time = fields.clockMode.value === 'fixed' ? fields.time.value : '';
        settings.profileName = fields.profileName.value.trim();
        settings.weather = fields.weather.value;
        settings.temperature = fields.temperature.value === '' ? null : fields.temperature.valueAsNumber;
        settings.projection = fields.projection.value;
        settings.bluetooth = fields.bluetooth.value === 'on';
        settings.apState = fields.apState.value;
        for (const key of Object.keys(draftNames)) settings.deviceNames[key] = draftNames[key].trim();
        render();
        dialog.close();
        notify('미리보기 설정을 적용했습니다.');
      };
    }
    function showDestination(title, description, offerSettings = false) {
      openDialog('<h2 id="demo-title"></h2><p id="demo-description"></p><footer class="demo-actions">' +
        (offerSettings ? '<button type="button" data-settings>연결 설정</button>' : '') +
        '<button type="button" class="demo-primary" data-close>런처로 돌아가기</button></footer>');
      setText('demo-title', title);
      setText('demo-description', description);
      dialog.querySelector('[data-settings]')?.addEventListener('click', showSettings);
      dialog.querySelector('[data-close]').onclick = () => dialog.close();
    }
    byId('projection-button')?.addEventListener('click', () => {
      if (settings.projection === 'none') {
        const detail = settings.bluetooth ? '블루투스만 연결되어 있습니다.' : '연결된 휴대폰이 없습니다.';
        showDestination('폰 프로젝션 연결 대기', detail + ' 미리보기 설정에서 CarPlay 또는 Android Auto를 선택하세요.', true);
        return;
      }
      showDestination(connectionLabels[settings.projection] + ' 진입 미리보기', '시안에서 프로젝션 진입을 선택했습니다. 차량의 프로젝션 화면 호출은 실기 연동 후 확인할 수 있습니다.');
    });
    byId('home-button')?.addEventListener('click', () => {
      showDestination('Gen5W 기본 홈 미리보기', '시안에서 기본 홈 복귀를 선택했습니다. 순정 런처 실행은 실기 연동 후 확인할 수 있습니다.');
    });
    byId('nemesis-button')?.addEventListener('click', () => {
      showDestination('네메시스 매니저 미리보기', '네메시스 매니저 바로가기를 선택했습니다. 차량에서는 설치된 매니저 앱을 엽니다.');
    });
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', initialize, { once: true });
  else initialize();
})();
