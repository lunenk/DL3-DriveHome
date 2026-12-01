**통합 패키지(DL3 Suite 1.1.0 시험판)용 시험판입니다.** 아직 통합 설치 USB(Suite 1.1.0-beta.6, 드라이브 홈 beta.3 포함)에는 들어 있지 않으니 아래 단독 USB로 업데이트하세요. 안정 버전은 [1.0.4](https://github.com/lunenk/DL3-DriveHome/releases/tag/v1.0.4)입니다.

Gen5W 내비게이션(NEMESIS)용 홈 화면 앱 드라이브 홈 **1.1.0-beta.5 시험판**입니다(NEMESIS 패키지 버전 1.0.99.5, 앱 코드 20). **실차에서는 아직 확인하지 않았습니다.**

**beta.4에서 바뀐 것**
- ‘우측 분할 화면’은 NEMESIS **1.17.1 이상에서만** 고를 수 있습니다. 드라이브 홈이 NEMESIS 버전을 먼저 읽어, 1.16 같은 낮은 버전이거나 버전을 읽지 못하면 선택지를 막고 “NEMESIS 매니저 Settings에서 Check for updates로 업데이트하세요”라고 안내합니다. ‘적용’ 직전에도 한 번 더 확인합니다.
- 드라이브 홈 패키지도 이제 NEMESIS 1.17.1 이상에서만 설치됩니다(`depends="usb-handler@>=1.17.1"`, 다른 DL3 패키지와 같은 방식). 1.16에서는 NEMESIS가 설치를 거부합니다.
- 패키지 자체도 NEMESIS 1.17.1 이상을 요구하고(1.16은 설치 거부), 1.16에는 설치 대기열 명령도 없어서 세 겹으로 막힙니다.

**beta.4까지의 변경 (요약)**
- 런처 메뉴 **우측 분할 화면**: DeFlight [Gen5W Split Screen Blocker](https://github.com/DeFlight/gen5w-split-screen-blocker) NEMESIS 전용판(1.3.0, MIT, HMG-API 불필요)을 설치·제거해 오른쪽 분할 화면·탭·팝업을 숨깁니다. 바꾼 뒤 다시 시작해야 적용되고, 제거하면 순정으로 돌아갑니다.
- 런처 메뉴 **시동 안전 안내**: 순정 ‘동의함’ 화면 자동 닫기(기본 끔).

**주의**
- NEMESIS 1.17.1 이상이 필요합니다.
- 원작자가 확인한 차종은 Ioniq 6·Sportage Hybrid·Sonata(미국)입니다. 순정 분할 화면 앱이 너무 다르면 NEMESIS가 설치를 거부하고 아무것도 바꾸지 않습니다.
- 처음 시험할 때는 주차 상태에서 확인하세요.

**파일**
- `DL3-DriveHome-1.0.99.5-USB.zip`: 드라이브 홈만 설치할 때 씁니다. FAT32 USB 최상위에 압축 해제한 뒤, 주차 상태에서 NEMESIS의 USB 패키지 목록에서 드라이브 홈을 업데이트합니다.
- `DL3-DriveHome-1.0.99.5-NEMESIS.zip`: NEMESIS 패키지 본체입니다. 위 USB ZIP 안에 이미 들어 있습니다.

설치 대상은 NEMESIS가 설치된 Gen5W 전체이고, 테스트는 K5 DL3HEV22에서만 했습니다. 설치와 사용 중에 생기는 모든 문제는 설치한 사용자에게 책임이 있습니다.

_Claude 작업분 (2026-12-01)._
