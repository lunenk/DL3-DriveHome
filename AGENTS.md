# 에이전트 작업 규칙 (Claude, ChatGPT/Codex 공통)

- 응답과 문서는 한국어로 씁니다.
- **서명키:** 비공개 저장소 lunenk/DL3-signing-keys의 `android/drive-home-release.keystore`만 씁니다. 키를 새로 만들지 않습니다.
  APK 인증서 SHA-256은 `2851e9bb4e82b5aea7aec30a0c0078efa55d2c67ae88f28e708630cc6c55f018`이어야 합니다. 다르면 배포하지 말고 멈춥니다.
  2026-11-28 사용자 요청으로 새 키로 바꿨습니다(예전 키 8770f943…는 쓰지 않음). NEMESIS는 업데이트 때 예전 APK를 지우고 설치하므로 키가 바뀌어도 업데이트는 됩니다.
  키는 이 공개 저장소, 로그, 이슈, PR에 절대 올리지 않습니다.
- **CI:** `.github/workflows/build.yml`은 Actions secret `DRIVE_HOME_KEYSTORE_B64`(keystore의 base64)로 서명합니다.
- **버전:** `android-launcher/AndroidManifest.xml`의 versionName/versionCode를 올리고, `releases/<버전>/`에 NEMESIS ZIP, 단독 USB ZIP, SHA256SUMS를 둡니다.
  정식 빌드만 올립니다. 시험판은 비공개 저장소 lunenk/DL3HEV-Nemesis-CarPlay-TBT에서 다룹니다.
- **1.0.3 (2026-11-28, Claude):** 사용자 요청으로 NEMESIS.data의 `os`만 `"any"`로 넓힌 패키지 버전입니다(NEMESIS 문서: `any` 또는 빠짐 = 모든 OS). 안의 APK는 1.0.2와 바이트 단위로 같아서 앱 versionName은 1.0.2입니다. 다음에 앱을 고칠 때는 AndroidManifest를 1.0.4 이상으로 올립니다.
- 새 버전은 [DL3-Suite](https://github.com/lunenk/DL3-Suite)의 통합 설치에도 반영합니다.
- 커밋과 PR에는 어느 에이전트가 작업했는지 적습니다. main 머지는 사용자가 합니다.

## 새 버전 배포 절차 (어느 PC, 어느 에이전트든 같음)

1. 소스를 고치고 `android-launcher/AndroidManifest.xml`의 versionName/versionCode를 올린 뒤 `claude/…` 같은 작업 브랜치에 push합니다. CI가 JVM 검사를 하고 APK를 빌드합니다.
2. 서명: Actions secret `DRIVE_HOME_KEYSTORE_B64`가 있으면 커밋 메시지에 `[commit-apk]`를 넣어 CI가 서명 APK를 커밋하게 합니다.
   secret이 없으면 `[commit-apk]` 푸시에서 CI가 임시 키로 빌드한 `android-launcher/out/DriveHome-ci-unsigned.apk`를 커밋합니다. 그 APK나 직접 빌드한 APK를 `python3 ~/dl3-signing-keys/tools/resign_apk.py drive-home in.apk android-launcher/out/DriveHome-debug.apk`로 서명합니다(키 저장소 README 참고).
3. 패키지: `python3 tools/package_release.py <이전 버전> <새 버전> android-launcher/out/DriveHome-debug.apk`로 `releases/<새 버전>/`을 만들고, NEMESIS.data와 README의 설명을 확인합니다.
4. PR을 열고, 사용자가 main에 머지합니다. DL3-Suite의 `releases/drive-home-<버전>/`과 `HOME`/`HOME_SHA`, `Plan.HOME_VER`도 함께 갱신합니다.
5. 릴리스: Actions → GitHub release → Run workflow에 버전을 넣습니다. `releases/<버전>/RELEASE-NOTES.md`가 본문이고 제목은 영어(`Drive Home <버전>`)입니다. 이전 버전을 릴리스 목록에서 내리려면 `remove`에 그 태그를 넣습니다.
