**통합 패키지(DL3 Suite 1.1.0 시험판)용 시험판입니다.** 아직 통합 설치 USB(Suite 1.1.0-beta.6, 드라이브 홈 beta.3 포함)에는 들어 있지 않으니 아래 단독 USB로 업데이트하세요. 안정 버전은 [1.0.4](https://github.com/lunenk/DL3-DriveHome/releases/tag/v1.0.4)입니다.

Gen5W 내비게이션(NEMESIS)용 홈 화면 앱 드라이브 홈 **1.1.0-beta.4 시험판**입니다(NEMESIS 패키지 버전 1.0.99.4, 앱 코드 19). **실차에서는 아직 확인하지 않았습니다.**

**beta.3에서 바뀐 것**
- 시계를 길게 눌러 여는 런처 메뉴에 **우측 분할 화면**을 추가했습니다. 오른쪽 분할 화면, 오른쪽 끝의 슬라이드 탭, 분할 화면 팝업(CarPlay·Android Auto 위에 뜨는 것 포함)을 숨길지 고릅니다. HMG-API가 필요 없습니다.
- 숨기는 일은 DeFlight의 [Gen5W Split Screen Blocker](https://github.com/DeFlight/gen5w-split-screen-blocker) NEMESIS 전용판(1.3.0, MIT)이 합니다. 순정 분할 화면 앱을 NEMESIS LivePatch로 고치는 방식이라 바로 켜고 끌 수 없습니다. 그래서 **분할 화면·탭·팝업 숨기기**를 고르고 ‘적용’을 누르면 드라이브 홈이 그 패키지를 NEMESIS에 설치하고, **순정대로 표시**로 돌리면 제거합니다. 어느 쪽이든 NEMESIS가 작업을 보여 준 뒤 다시 시작을 안내하며, 다시 시작해야 적용됩니다.
- 패키지는 원본 소스를 그대로 묶은 것이며 드라이브 홈 APK 안에 들어 있습니다(약 0.9MB).
- HMG-API판 Split Screen Blocker가 설치되어 있으면 두 판이 함께 깔리지 않도록 고를 수 없게 하고, 먼저 제거하라고 안내합니다.
- 메뉴 항목이 6개가 되어 메뉴 크기를 조금 줄였습니다.

**주의**
- NEMESIS 1.17.1 이상이 필요합니다.
- 원작자가 확인한 차종은 Ioniq 6·Sportage Hybrid·Sonata(미국)입니다. 순정 분할 화면 앱이 너무 다르면 NEMESIS가 설치를 거부하고 아무것도 바꾸지 않습니다.
- 처음 시험할 때는 주차 상태에서 확인하세요.

**파일**
- `DL3-DriveHome-1.0.99.4-USB.zip`: 드라이브 홈만 설치할 때 씁니다. FAT32 USB 최상위에 압축 해제한 뒤, 주차 상태에서 NEMESIS의 USB 패키지 목록에서 드라이브 홈을 업데이트합니다.
- `DL3-DriveHome-1.0.99.4-NEMESIS.zip`: NEMESIS 패키지 본체입니다. 위 USB ZIP 안에 이미 들어 있습니다.

설치 대상은 NEMESIS가 설치된 Gen5W 전체이고, 테스트는 K5 DL3HEV22에서만 했습니다. 설치와 사용 중에 생기는 모든 문제는 설치한 사용자에게 책임이 있습니다.

_Claude 작업분 (2026-12-01)._
