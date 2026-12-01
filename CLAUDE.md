# Gen5W 드라이브 홈 1.0.4

Android 4.4(API 19)용 가로 홈 런처다. 앱 패키지는 `kr.drive.home`, 시작 액티비티는 `.DriveHome`이다. 웹 미리보기와 APK는 1280×456 기준 디자인을 공유한다.

## 변경할 곳

| 작업 | 소스 |
| --- | --- |
| 홈 배치, 아이콘, 서체 | `index.html`, `shared-type.css` |
| 브라우저 미리보기 동작과 모의 상태 | `launcher.js` |
| Android 화면과 생명주기 | `android-launcher/src/kr/drive/home/` 아래 `DriveFace.java`, `FaceLayout.java`, `DriveHome.java` |
| 차량 연동 | 같은 디렉터리의 `CarServices.java`(프로젝션·앱 실행), `PhoneLink.java`·`PhoneState.java`(휴대폰), `WeatherFeed.java`(날씨), `ApStatus.java`(Wi-Fi 상태: 동글 AP 서비스 보고 또는 순정 내장 Wi-Fi) |
| 배경화면 | `horizon.webp`, `assets/wallpapers/`, Android의 `Wallpaper.java`와 `WallpaperMenu.java` |

화면 좌표의 기준은 웹 레이아웃이다. 배치 변경 후 `scripts/render_chrome.py`를 실행하면 Android의 `res/raw/face_layout.json`과 `res/drawable-nodpi/`가 함께 갱신된다. HTML 요소 ID를 바꾸면 내보내기 스크립트의 선택자와 Android 쪽 조회 키도 함께 바꾼다. 오른쪽 위 AP·매니저·기본 홈은 기준 화면에서 각각 폭 72px, 중심 간격 84px이다. AP는 상태 표시이며 누르면 문제 항목만 담은 작은 창을 띄운다(Android만, 핫스팟 1.5.16 이상의 원인 단어 사용). 동글 AP·순정 AP 중 무엇을 볼지는 런처 메뉴 ‘Wi-Fi 표시’가 `home_ui` 설정의 `ap_stock`에 저장한다. 나머지 두 칸은 실행 버튼이다. 배경·시계 설정, 시동 안전 안내 자동 닫기(`StartupNotice.java`, factory82 패키지와 같은 `service call com.hkmc.factory 82`, 기본 끔), 우측 분할 화면 숨기기(`SplitScreen.java`, DeFlight Split Screen Blocker HMG-API판 NEMESIS 패키지를 NEMESIS 대기열로 설치·제거, HMG-API 필요)와 기본 홈 다시 선택(`HomeChooser.java`)은 시계를 길게 눌러 연다. 12·24시간제 선택은 `ClockFormat.java`가 저장하고 날씨 안내는 화면에 표시한다.

## 웹 확인과 Android 리소스 생성

아래 명령은 저장소 최상위에서 실행한다. Python 3, `playwright`, `Pillow`, Chromium이 필요하다. Chromium의 기본 경로는 `/usr/bin/chromium`이며 다른 위치에서는 `CHROMIUM_PATH`를 지정한다.

```sh
python3 tests/web_smoke.py
python3 scripts/render_chrome.py
mkdir -p preview
python3 scripts/export_preview.py
```

마지막 명령은 글꼴·그림·스크립트를 포함한 `preview/gen5w-home.html`을 만든다. 웹에서 연결 상태나 시간을 바꾸려면 시계를 길게 누르고 **런처 메뉴 → 미리보기 설정**을 연다. 키보드로는 시계에 포커스를 두고 Enter를 누른다.

## APK 빌드와 검증

Bash, JDK 17, `zip`, Android SDK Platform 19와 Build Tools 35.0.0이 필요하다. `ANDROID_SDK_ROOT`는 로컬 SDK 경로로 지정한다.

```sh
export PLATFORM_JAR="$ANDROID_SDK_ROOT/platforms/android-19/android.jar"
export BUILD_TOOLS="$ANDROID_SDK_ROOT/build-tools/35.0.0"
DEBUG_KEYSTORE=~/dl3-signing-keys/android/drive-home-release.keystore bash android-launcher/build.sh
```

서명키는 비공개 저장소 lunenk/DL3-signing-keys에 있다(`git clone https://github.com/lunenk/DL3-signing-keys ~/dl3-signing-keys`). 키를 새로 만들지 않는다. 결과 APK의 인증서 SHA-256은 `2851e9bb4e82b5aea7aec30a0c0078efa55d2c67ae88f28e708630cc6c55f018`이어야 한다. 빌드 스크립트는 디버그 서명을 검증하고 `android-launcher/out/DriveHome-debug.apk`를 만든다. 독립 JVM 검사 4종의 실행 명령과 차량별 인터페이스는 [Android README](android-launcher/README.md)에 있다. 대상 에뮬레이터 한 대를 연결한 상태에서 다음 명령으로 APK를 연다.

```sh
adb -e install -r android-launcher/out/DriveHome-debug.apk
adb -e shell am start -n kr.drive.home/.DriveHome
```

0.8은 Android 4.4.2 에뮬레이터의 1280×456·800×480에서 아이콘 간격과 터치 영역을 확인했다. 순정 홈 전환은 시험용 액티비티로, AP 상태는 주입한 값으로 검증했다. 실차에서 확인할 항목은 OEM 홈 복귀, 실제 휴대폰 프로젝션 진입, 순정 날씨 수신과 USB 동글 상태이다.
