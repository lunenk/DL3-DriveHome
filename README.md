# DL3 드라이브 홈

K5 DL3(Gen5W, NEMESIS) 내비게이션용 홈 화면 앱입니다. 시계와 날씨를 보여 주고, 폰 프로젝션 연결 방식 아래에 지금 재생 중인 곡과 가수를 표시합니다.
오른쪽 위 안테나 아이콘은 DL3 Wireless LAN AP 패키지가 보고하는 USB 핫스팟 상태를 보여 주고, 누르면 ‘핫스팟 상태’ 창에 문제 항목만 띄웁니다.
이 상태는 DL3 Wireless LAN AP 패키지가 올리는 값(`sys.kp.dl3_ap_state`)만 읽습니다. 다른 무선 모듈이나 핫스팟 패키지를 쓰면 ‘확인 대기’로 남습니다.

## 설치

- **통합 설치를 쓰는 경우:** [DL3-Suite](https://github.com/lunenk/DL3-Suite)의 통합 설치 USB에 최신 드라이브 홈이 들어 있습니다.
- **드라이브 홈만 설치:** [`releases/1.0.2/DL3-DriveHome-1.0.2-USB.zip`](releases/1.0.2/)을 FAT32 USB 최상위에 풀고, 주차 상태에서 NEMESIS Package Store의 USB 목록에서 ‘드라이브 홈’을 설치합니다.

검증 대상: K5 DL3 KOR 260902 (DL3, DL322, DL3HEV, DL3HEV22). 설치나 사용 중 발생하는 문제는 사용자 본인의 책임입니다.

## 버전

| 버전 | 내용 |
| --- | --- |
| 1.0.2 | 안테나 팝업 제목을 ‘핫스팟 상태’로 변경 |

## 개발

소스 구조와 빌드 방법은 [CLAUDE.md](CLAUDE.md)와 [android-launcher/README.md](android-launcher/README.md)에 있습니다. 에이전트 작업 규칙은 [AGENTS.md](AGENTS.md)를 보세요.

이 저장소는 lunenk/DL3HEV-Nemesis-CarPlay-TBT(비공개, 테스트 이력)의 `gen5w-launcher/`에서 정식 빌드만 옮겨 온 것입니다. ChatGPT(Codex)가 0.x~1.0.1을 만들었고, Claude가 1.0.2와 이 저장소 정리를 맡았습니다.
