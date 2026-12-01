**통합 패키지(DL3 Suite 1.1.0 시험판)용 시험판입니다.** 아직 통합 설치 USB에는 들어 있지 않으니 아래 단독 USB로 업데이트하세요. 안정 버전은 [1.0.4](https://github.com/lunenk/DL3-DriveHome/releases/tag/v1.0.4)입니다.

Gen5W 내비게이션(NEMESIS)용 홈 화면 앱 드라이브 홈 **1.1.0-beta.6 시험판**입니다(NEMESIS 패키지 버전 1.0.99.6, 앱 코드 21). **실차에서는 아직 확인하지 않았습니다.**

**beta.5에서 바뀐 것**
- ‘우측 분할 화면’이 이제 DeFlight [Gen5W Split Screen Blocker](https://github.com/DeFlight/gen5w-split-screen-blocker)의 **HMG-API판**을 설치합니다(NEMESIS 스토어와 같은 `hmgapi.gen5w-split-screen-blocker`). beta.4·5가 설치하던 NEMESIS 전용판은 DL3에서 `RightScreenHome: porting failed`(rc=26)로 설치되지 않았고, HMG-API판은 DL3에서 동작했습니다.
- 안에 든 모드는 원작자가 서명한 릴리스 파일(`gen5w-split-screen-blocker-v1.3.0.zip`) 그대로이고, HMG-API 1.1.0의 `mknemesismod.sh`로 묶은 뒤 패키지 의존성에 NEMESIS 1.17.1 이상과 HMG-API 1.1.0 이상을 넣었습니다. 원작자 키가 같아서 스토어판 위에도 업데이트로 설치됩니다.
- 드라이브 홈 자체는 HMG-API 없이도 설치됩니다. ‘우측 분할 화면’을 켤 때만 HMG-API 1.1.0 이상이 설치되어 있는지 확인하고, 없거나 낮으면 이유와 함께 켤 수 없다고 안내합니다.
- HMG-API 앱에서 직접 설치한 경우는 HMG-API 앱의 Mods에서 켜고 끄라고, NEMESIS 전용판이 남아 있으면 먼저 제거하라고 안내합니다.
- NEMESIS 전용판을 설치하던 1.1.0-beta.4 릴리스는 내렸습니다.

**beta.5까지의 변경 (요약)**
- ‘우측 분할 화면’과 드라이브 홈 패키지 모두 NEMESIS **1.17.1 이상**에서만 설치됩니다.
- 런처 메뉴 **시동 안전 안내**: 순정 ‘동의함’ 화면 자동 닫기(기본 끔).

**주의**
- ‘우측 분할 화면’은 **HMG-API 1.1.0 이상**과 NEMESIS 1.17.1 이상이 필요합니다.
- 바꾼 뒤 다시 시작해야 적용되고, ‘순정대로 표시’로 돌리면 제거 후 다시 시작해 돌아옵니다.
- 처음 시험할 때는 주차 상태에서 확인하세요.

**파일**
- `DL3-DriveHome-1.0.99.6-USB.zip`: 드라이브 홈만 설치할 때 씁니다. FAT32 USB 최상위에 압축 해제한 뒤, 주차 상태에서 NEMESIS의 USB 패키지 목록에서 드라이브 홈을 업데이트합니다.
- `DL3-DriveHome-1.0.99.6-NEMESIS.zip`: NEMESIS 패키지 본체입니다. 위 USB ZIP 안에 이미 들어 있습니다.

설치 대상은 NEMESIS가 설치된 Gen5W 전체이고, 테스트는 K5 DL3HEV22에서만 했습니다. 설치와 사용 중에 생기는 모든 문제는 설치한 사용자에게 책임이 있습니다.

_Claude 작업분 (2026-12-01)._
