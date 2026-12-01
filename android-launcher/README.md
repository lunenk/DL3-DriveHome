# 드라이브 홈 1.0.2 · Gen5W

Android 4.4(API 19)용 가로 홈 앱입니다. 앱 목록에서 드라이브 홈을 열 수 있습니다. HOME 인텐트도 지원하므로 기본 앱 선택은 기기의 기존 선택 화면을 따릅니다. 설치나 실행 단계에서 기본 앱 설정을 쓰지 않습니다.

## 화면과 동작

- 활성 차량 프로필의 표시 이름을 읽어 인사말 바로 아래에 ‘이름 님’으로 표시합니다. 이름이 비어 있는 프로필에서는 이 줄을 접습니다. 프로필이 바뀌면 화면도 갱신됩니다. [차량 프로필 참조 구현](https://github.com/JacobPantuso/ccnc-gen5w/blob/main/ccnc-common/java/dev/ccnc/common/Profiles.java)
- 왼쪽 위 시계는 차량의 현지 시각을 표시합니다. 기본은 12시간제입니다. 시계를 길게 누른 뒤 ‘시계 설정’에서 ‘12시간제 (오전·오후)’ 또는 ‘24시간제’를 선택하고 ‘적용’을 누르면 바로 변경되며, 다음 실행에도 유지됩니다. 24시간제에서는 자정이 00:00으로 표시됩니다. 05시, 12시, 18시, 22시에 아침, 오후, 저녁, 밤 인사가 바뀝니다.
- 시계 또는 오전·오후 표시를 길게 누르면 ‘런처 메뉴’가 열립니다. ‘배경화면’에서 네 장의 미리보기 중 하나를 고르고 ‘적용’을 누르면 선택이 저장되고 홈으로 돌아갑니다. ‘취소’와 뒤로 가기는 런처 메뉴로 돌아갑니다. 처음에는 블루 호라이즌을 표시합니다. 시계에 키보드 포커스를 둔 뒤 Enter·Space 또는 방향키 중앙 버튼으로도 메뉴를 열 수 있습니다.
- 네 배경화면은 원래 비율을 유지하면서 런처 창의 네 가장자리까지 채웁니다. 화면 비율이 다르면 가운데를 기준으로 사진의 일부가 잘립니다. 시계, 글자와 버튼은 1280×456 기준 비율로 가운데 배치합니다.
- 런처 메뉴의 ‘시동 안전 안내’에서 **자동으로 닫기**를 고르면 순정 안전 안내 화면(‘동의함’)을 닫습니다(기본은 순정대로 직접 누르기). NEMESIS 스토어 패키지 `local.hkmc.factory82`와 같은 방법으로, NEMESIS root 채널(`/system/xbin/nemesis root -c`)에서 `com.hkmc.factory` 서비스가 등록되고 `sys.boot_completed=1`이 된 뒤 2초 기다렸다가 `service call com.hkmc.factory 82`를 한 번 보냅니다. 응답이 부팅 완료 전 예외이면 부팅 완료 뒤 한 번만 다시 보냅니다. 시작 감지는 `StartupNotice.Watch` 서비스가 합니다: 새 커널 부팅(`/proc/sys/kernel/random/boot_id` 변경), `BOOT_COMPLETED`, 화면 켜짐(`ACTION_SCREEN_ON`), QuickBoot 대기 복귀(`elapsedRealtime − uptimeMillis`가 45초 이상 늘어남). 15초 안의 중복 신호와 진행 중인 호출은 한 번으로 셉니다. 켜는 순간에는 보내지 않습니다. `/data/nemesis/apps/local.hkmc.factory82`가 있으면(패키지 설치됨) 보내지 않습니다. 트랜잭션 82는 공개 문서가 없고 되돌리는 호출도 알려져 있지 않습니다. 설정은 `home_ui`의 `auto_dismiss_safety`. (Claude, 2026-12-01, 실차 미확인)
  - 1.1.0-beta.7부터는 더 빨리 닫습니다(사용자: "잠깐 동의함이 뜨는데"). 기다림을 셸에서 앱으로 옮겨, `com.hkmc.factory` 등록(`ServiceManager.checkService`)과 `sys.boot_completed`를 1초 대신 0.2초 간격으로 확인하고, 부팅 완료 직후 2초 유예 없이 바로 82를 보냅니다. 부팅 완료 전 예외 응답이면 부팅 완료를 다시 확인하자마자 보냅니다. 첫 호출이 화면이 뜨기 전이었을 경우에 대비해 2초 뒤(beta.6까지의 호출 시점) 한 번 더 보냅니다. 서비스는 부팅 완료 전에는 방송을 거부하므로(`Cannot broadcast before boot completed`) 그보다 일찍 닫을 수는 없습니다. (Claude, 2026-12-01, 실차 미확인)
- 런처 메뉴의 ‘우측 분할 화면’은 오른쪽 분할 화면, 오른쪽 끝의 슬라이드 탭, 분할 화면 팝업(CarPlay·Android Auto 위 포함)을 숨길지 고릅니다. 숨기는 일은 DeFlight의 [Gen5W Split Screen Blocker](https://github.com/DeFlight/gen5w-split-screen-blocker) NEMESIS 전용판(`deflight.split-screen-blocker` 1.3.0, MIT, HMG-API 불필요)이 합니다. 순정 분할 화면 앱(`com.mobis.splitscreen.right`)을 NEMESIS LivePatch로 고치는 방식이라 실행 중에 켜고 끌 수 없어서, 드라이브 홈은 그 패키지를 NEMESIS 대기열에 설치(`nemesis queue add`)하거나 제거(`nemesis queue uninstall`)합니다. 끝나면 NEMESIS가 다시 시작을 안내하고, 다시 시작한 뒤 적용됩니다. 패키지는 원본 저장소 7d102e6을 그 build.sh와 같은 방법으로 묶은 것을 바꾸지 않고 `assets/split-screen-blocker/`에 넣었습니다(SOURCE.txt, 라이선스 포함). 현재 상태는 `/data/nemesis/apps/deflight.split-screen-blocker`로 읽고, HMG-API판(`/data/nemesis/apps/hmgapi.gen5w-split-screen-blocker` 또는 `/data/hmgapi/mods/gen5w-split-screen-blocker`)이 있으면 둘이 함께 설치되지 않도록 고를 수 없게 합니다. NEMESIS 1.17.1 이상이 필요합니다. beta.5부터는 `nemesis version`을 먼저 읽어 1.17.1 미만이거나 읽지 못하면 옵션을 고를 수 없게 하고 업데이트를 안내하며, 대기열에 넣기 직전에도 다시 확인합니다(사용자 요청: 1.16에서는 절대 설치되면 안 됨). 패키지 자체도 `depends=usb-handler@>=1.17.1`이라 1.16의 NEMESIS는 설치를 거부하고, 1.16에는 `nemesis queue` 명령도 없습니다. (Claude, 2026-12-01, 실차 미확인)
  - 1.1.0-beta.6부터는 NEMESIS 전용판 대신 HMG-API판을 설치합니다. NEMESIS 전용판은 원작자의 지문 팩(미국 260507 빌드 기준)이 DL3 빌드에 맞지 않아 NEMESIS가 `RightScreenHome: porting failed`(대기열 rc=26)로 설치를 취소했고, HMG-API판은 각 차의 분할 화면 앱에서 훅 지점을 로그 문자열로 찾기 때문에 DL3에서도 동작했습니다(사용자 확인, NEMESIS 스토어판). `assets/split-screen-blocker/`의 패키지는 원작자가 서명한 모드 zip(`gen5w-split-screen-blocker-v1.3.0.zip`)을 그대로 넣고 HMG-API 1.1.0의 `tools/mknemesismod.sh`로 스토어와 같은 id `hmgapi.gen5w-split-screen-blocker`로 묶은 것이며, depends만 `usb-handler@>=1.17.1,hmgapi@>=1.0.99.10`(NEMESIS 1.17.1, HMG-API 1.1.0 이상)으로 바꿨습니다. 같은 원작자 키라 스토어판 위에도 업데이트로 설치됩니다. 상태는 `/data/nemesis/apps/hmgapi.gen5w-split-screen-blocker`로 읽고, HMG-API 앱에서만 설치된 경우(`/data/hmgapi/mods/gen5w-split-screen-blocker`만 있음)는 HMG-API 앱에서 켜고 끄도록, NEMESIS 전용판이 있으면 먼저 제거하도록, HMG-API(`/system/bin/hmgapid`와 `/data/hmgapi/uninstall.sh`)가 없거나 `/data/hmgapi/installed.txt`의 버전(없으면 `/data/nemesis/apps/hmgapi/NEMESIS.data`의 package-version)이 1.1.0 미만이면 이유와 함께 켤 수 없다고 안내합니다(사용자 요청: 드라이브 홈 설치는 HMG-API 없이 가능, 이 기능만 HMG-API 1.1.0 확인). 버전 비교는 HMG-API의 NEMESIS package-version 규칙(`tools/nemesis-version.py`)과 같고, 기준은 1.0.99.10입니다. beta.6·7은 이 값을 `sed`·`head`로 읽었는데 Gen5W(Android 4.4 toolbox)에는 둘 다 없어 HMG-API 1.1.0 차에서도 빈 값이 나왔습니다(사용자 실차 보고). beta.8부터는 셸 내장 `read`·`case`만 씁니다. (Claude, 2026-12-01, 실차 미확인)
- 왼쪽 아래 폰 프로젝션 영역은 현재 Bluetooth로 연결된 휴대폰이 하나이고 이름을 읽을 수 있으면 그 이름을 표시합니다. 바로 아래에는 현재 확인한 Apple CarPlay, Android Auto 또는 Bluetooth 중 한 가지가 나옵니다. 이름을 알 수 없거나 휴대폰이 여러 대면 ‘연결된 휴대폰’으로 표시합니다. 유선 프로젝션이 작동해도 Bluetooth 기기 이름을 받지 못할 수 있습니다.
- 폰 프로젝션 타일은 연결 방식 아래에 순정 오디오 위젯이 보낸 현재 곡명과 가수를 표시합니다.
- 휴대폰 이름은 Broadcom HFP, Android 연결 프로필 및 실제 연결 상태에서 얻습니다. 폰 프로젝션 종류는 OEM 패키지 상태 방송과 사용 가능한 모드에서 독립적으로 얻습니다. 접근성 문구가 이름의 출처를 알려 줍니다. USB와 Bluetooth에 서로 다른 폰을 연결한 경우 표시된 이름은 Bluetooth 폰의 이름입니다. 둘 다 지원되고 현재 프로토콜을 확인할 수 없으면 ‘연결 방식 선택’을 표시하고 탭으로 선택합니다. 둘 다 꺼졌으면 OEM 연결 설정을 엽니다.
- 오른쪽 위에는 Wi-Fi 상태(AP), 네메시스 매니저, 기본 홈 아이콘을 같은 중심 간격으로 배치했습니다. 런처 메뉴의 ‘Wi-Fi 표시’에서 **동글 AP**를 고르면 NEMESIS USB 핫스팟 서비스가 마지막으로 보고한 상태를, **순정 AP**를 고르면 내장 Wi-Fi 칩(`/sys/bus/sdio/devices` 또는 HMG-API의 `/data/hmgapi/public/wifi-chip`)과 `WifiManager.isWifiApEnabled()`(리플렉션, 실패하면 ‘확인 안 됨’)를 직접 읽은 결과를 색으로 표시합니다. 아직 고르지 않았으면 내장 칩이 보일 때 순정 AP, 아니면 동글 AP입니다. 순정 AP는 칩이 보이는데 시동 후 180초가 지나도 핫스팟이 꺼져 있으면 빨강, 칩이 끝내 보이지 않으면 ‘인식 안 됨’입니다. 초록은 정상, 노랑은 다시 꽂기 필요, 빨강은 인식 안 됨·드라이버 문제·서비스 멈춤·오류, 회색은 준비 중·확인 안 됨입니다. 화면 읽기 기능으로 구체적인 상태와 원인을 들을 수 있습니다. AP 아이콘 칸(72×72)을 누르면 홈 화면 안의 작은 창(제목 ‘무선랜카드 Wi-Fi 상태’ 또는 ‘내장 Wi-Fi 상태’)에 정상이 아닌 항목만 할 일을 담은 쉬운 문장으로 보여 줍니다. 모두 정상이면 ‘… Wi-Fi가 켜져 있습니다. 문제가 없습니다.’ 한 줄이며, 문제가 있을 때는 ‘네메시스’ 버튼으로 매니저를 열 수 있습니다. 차량과 다른 쪽을 고르면 창이 반대쪽으로 바꾸라고 안내합니다. (Claude, 2026-11-28, 순정 AP 2026-11-29)
- 오른쪽 위 집 아이콘 왼쪽에는 설치된 NEMESIS Manager의 로고가 표시됩니다. 원본 로고의 명암을 살린 단색 아이콘에 집 아이콘과 같은 색과 불투명도를 적용합니다. 1280×456 화면에서 72×72 영역을 누르면 매니저가 열리고, 화면 읽기 기능은 ‘네메시스 매니저 열기’로 안내합니다. 자체 아이콘이 없는 패키지는 공구 그림을 사용합니다. 매니저가 설치되지 않았으면 누를 때 안내가 나옵니다. [공식 NEMESIS Manager 매니페스트](https://github.com/xwtk/hmg_nemesis/blob/main/NEMESIS%20Source/manager/AndroidManifest.xml)
- 오른쪽 위 집 아이콘은 1280×456 화면 기준 72×72 터치 영역을 가지며, 접근성 이름은 ‘기본 홈 돌아가기’입니다. 누르면 시스템에서 `com.android.launcher3` 패키지의 HOME 액티비티를 찾아 실행합니다. 버튼을 눌러도 기본 홈 앱 지정은 바뀌지 않습니다.
- 프로젝션 오른쪽의 날씨 영역은 수신한 현재 기온을 섭씨로 표시합니다. 자료가 없으면 수신 대기를 표시하며 예시 기온을 넣지 않습니다. 날씨 상태와 기온에 맞춰 한국어 안내 문장을 화면에 표시합니다.

## 기기별 연결 지점

| 기능 | 구현에서 사용하는 인터페이스 |
| --- | --- |
| 프로젝션 상태 | 차량 모드 서비스의 사용 가능 모드 목록과 K8 PhoneProjection_PackageName 방송. CarPlay는 0x73, Android Auto는 0x74 |
| 프로젝션 진입 | 연결된 CarPlay 액티비티 또는 Android Auto 모드 전환 요청. 두 프로젝션이 모두 꺼졌으면 OEM 연결 설정 액티비티 |
| Bluetooth | Broadcom 핸즈프리와 Android 프로필, ACL로 연결된 휴대폰. 이전에 페어링되었더라도 실제 연결이 확인된 폰만 표시 |
| AP 상태 | 동글 AP: NEMESIS USB 핫스팟 서비스가 발행하는 sys.kp.dl3_ap_state 속성 읽기. 순정 AP: SDIO 칩·HMG-API 표시 파일과 WifiManager 핫스팟 상태(ACCESS_WIFI_STATE) |
| 네메시스 실행 | PackageManager로 앱 아이콘을 조회하고 Android MAIN 인텐트로 com.nemesis.manager/.MainActivity 열기 |
| 현재 날씨 | 텔레매틱스 일반 날씨와 한국 K8 내비게이션 경로 두 곳에 갱신을 요청. 유효한 기온과 조건을 합쳐 표시하며 오래된 수신값은 대기 상태로 전환 |

캐나다 IONIQ 6 Gen5W 구현에 공개된 통합 지점을 사용했습니다. 한국 펌웨어의 패키지명, HOME 액티비티, 사용 가능한 모드와 날씨 응답 형식이 같은지는 대상 차량에서 확인해야 합니다. 날씨 서비스 가용성은 기종과 텔레매틱스 상태에 따라 달라집니다. [참조한 소스 버전](https://github.com/JacobPantuso/ccnc-gen5w/tree/1e3938cfda65296c93b258d5f3e96390d86079c3)

한국 K8 경로는 내비게이션 날씨 요청과 응답 브로드캐스트의 성공 여부와 기온을 읽습니다. 날씨 유형이 식별 가능한 문자이면 브리핑에 사용합니다. 숫자 유형의 대응표는 차량별로 확인이 필요하여, 해당 경우 기온과 함께 별도로 수신한 텔레매틱스 조건이 있을 때 이를 사용합니다. [K8 StockWeather.java](https://github.com/dlatnqls0815-spec/k8-ccnc-home-theme/blob/main/src/io/github/k8home/StockWeather.java)

## NEMESIS AP 상태 연동

**DL3 2.0 이후(HMG-API 1.1.0, 시험판 때는 rc10)에서는 핫스팟 1.5.16 이상(DL3 Wireless LAN AP 1.0.1 포함)을 사용합니다.** 1.5.15까지는 이 속성을 쓰지 않아 아이콘이 늘 회색입니다. 1.5.16은 `dl3-rc10/build_dl3.py`의 `HOME_STATE`가 서비스에 넣으며, 값은 `<부팅 후 초> <상태> <원인>`입니다(예: `812 driver held`). 원인은 서비스의 상태 줄(Launch 화면이 읽는 것과 같은 줄)에서 정한 고정 영문 단어이고 SSID·암호·경로는 담지 않습니다. 서비스는 실행 중 15~60초마다 다시 쓰고, 종료할 때 `stopped <원인>`을 남깁니다. 런처는 `stopped`를 시간이 지나도 그대로 보여 주고, 다른 값은 90초 동안 갱신이 없으면 ‘서비스 응답 없음’으로 봅니다. 누를 때 `/proc/net/tcp`의 TCP 7000 연결 수로 CarPlay 무선 연결 여부를 더합니다. 아래 1.5.12.1(원인 단어 없는 두 칸 형식)도 계속 읽습니다. 서비스 쪽 검사는 `dl3-rc10/tests/hotspot-home.sh`입니다.

배포 폴더의 `dl3.carplay.hotspot-1.5.12.1.zip`은 우리가 빌드한 `dl3ap0`을 관리하는 NEMESIS 서비스 모듈의 상태 보고 추가판입니다. 서비스 단독 업데이트와 런처 APK를 함께 사용합니다. 모듈 메타데이터의 대상은 `dl3hev22_kr`, 펌웨어 `DL3HEV22.KOR.0000.V039.001.260902`입니다. 서비스가 아예 보고하지 못한 경우에는 원인을 특정할 수 없어 회색으로 표시합니다.

원본 단독 모듈 ZIP이 있으면 다음 명령으로 업데이트를 재현할 수 있습니다. 입력 파일의 해시를 검사하고 서비스 테스트를 실행한 뒤, 각 페이로드의 체크섬을 검증합니다.

```sh
python3 integration/package-status-module.py /path/to/dl3.carplay.hotspot.zip dl3.carplay.hotspot-1.5.12.1.zip
```

원본 DL3 NEMESIS 핫스팟 모듈 1.5.12는 외부 런처가 읽을 수 있는 상태 속성을 발행하지 않습니다. APK만 설치한 구성은 AP 아이콘이 회색으로 표시됩니다. 같은 소스 묶음에 제공한 패치는 서비스가 자체적으로 관측한 상태와 부팅 후 경과 초를 sys.kp.dl3_ap_state에 기록하도록 추가합니다. 런처는 전경에서 3초마다 이 속성을 읽고, 90초를 넘겼거나 형식이 다른 값은 확인 대기로 처리합니다. 폰 프로젝션, Bluetooth, 일반 Wi-Fi 연결 상태를 AP 판정에 사용하지 않습니다. [1.5.12용 서비스 패치](integration/dl3-hotspot-1.5.12-telemetry.patch) · [대상 서비스 소스](https://github.com/lunenk/DL3HEV-Nemesis-CarPlay-TBT/blob/4ba694881353516e12154742046391cde18072e4/k5-rc8/1.5/hotspot.sh)

## 빌드와 확인

Android SDK Platform 19의 android.jar, Build Tools 35.0.0, JDK 17, zip이 필요합니다. ECJ 3.32.0과 Java 21 조합도 지원합니다.

```sh
export PLATFORM_JAR="$ANDROID_SDK_ROOT/platforms/android-19/android.jar"
export BUILD_TOOLS="$ANDROID_SDK_ROOT/build-tools/35.0.0"
./build.sh
```

JDK 대신 ECJ 컴파일러를 사용할 때는 ECJ_JAR에 ecj-3.32.0.jar 경로를 지정하세요. 스크립트는 디버그 키와 API 19 호환 v1 서명을 사용하며 out/DriveHome-debug.apk를 생성합니다. 디버그 키 파일은 사용자 캐시에 저장됩니다. 검증용 기기나 에뮬레이터의 일반 Android 앱 설치 경로가 이미 준비된 경우 아래처럼 앱을 열 수 있습니다.

```sh
adb install -r out/DriveHome-debug.apk
adb shell am start -n kr.drive.home/.DriveHome
```

시간대·날씨 32개, 휴대폰 연결 15개, AP 상태 수신·표시 64개와 시계 형식 6개, 안전 안내 응답·시작 감지 15개, 우측 분할 화면 설치 상태·NEMESIS 버전 23개 사례를 검사할 수 있습니다. PLATFORM_JAR에는 위에서 지정한 API 19 android.jar를 사용합니다.

```sh
mkdir -p /tmp/drive-home-checks
javac -encoding UTF-8 -cp "$PLATFORM_JAR" -d /tmp/drive-home-checks src/kr/drive/home/{ApStatus,ClockFormat,Briefing,PhoneState,StartupNotice,SplitScreen}.java checks/*.java
for check in ApStatusCheck ClockFormatCheck BriefingCheck PhoneStateCheck StartupNoticeCheck SplitScreenCheck; do
    java -cp "/tmp/drive-home-checks:$PLATFORM_JAR" "kr.drive.home.$check"
done
```

WeatherFeed의 일반 날씨 처리 일부는 MIT 라이선스 소스로부터 수정했습니다. 라이선스 문구는 소스와 APK assets에 함께 들어 있습니다. [원본 WeatherFeed.java](https://github.com/JacobPantuso/ccnc-gen5w/blob/1e3938cfda65296c93b258d5f3e96390d86079c3/ccnc-common/java/dev/ccnc/common/WeatherFeed.java)

한국어 본문과 제목은 Pretendard Regular / SemiBold, 시계와 기온은 Barlow Light를 사용합니다. 배포 조건은 assets/Pretendard-OFL.txt 및 assets/Barlow-OFL.txt에 있습니다.

웹과 Android 앱은 1280×456 기준 풍경과 아이콘을 공유합니다. scripts/render_chrome.py를 실행하면 브라우저 디자인에서 투명한 조작부 오버레이와 네 배경의 본 화면·썸네일 리소스, 글자·버튼 위치를 함께 내보냅니다. Android는 생성된 res/raw/face_layout.json과 res/drawable-nodpi 리소스를 읽어 현재 시각, 운전자·기기 이름, 날씨, 터치 영역을 그립니다. 애플리케이션에서 브라우저 서버를 실행할 필요가 없습니다. [폰 프로젝션 상태 방송 참조](https://github.com/dlatnqls0815-spec/k8-ccnc-home-theme/blob/main/src/io/github/k8home/PopupGuardService.java) · [차량 Bluetooth 이름 조회 참조](https://github.com/dlatnqls0815-spec/k8-ccnc-home-theme/blob/main/src/io/github/k8home/StockPhone.java)
