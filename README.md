# 들어볼까 (Watchear)

청력이 약해진 분과의 대화를 돕는 **오프라인 실시간 자막 앱**입니다.
상대방의 말을 휴대폰(나중에는 스마트 안경) 화면에 큰 글씨로 띄우고, 여러 사람이 함께 이야기할 때는 **목소리로 화자를 구분해** 사람마다 다른 아이콘·색·글씨로 보여 주는 것을 목표로 합니다.

- 모든 처리는 기기 안에서 합니다. 인터넷이 필요 없고, 녹음은 저장하지 않습니다.
- 시험 기기: 갤럭시 S10 공기계 (Android 12)

## 현재 상태

| 버전 | 내용 | 상태 |
| --- | --- | --- |
| v0.01 | 계획서·화면 설계도 | 완료 |
| v0.10 | 1단계 실시간 자막 (S1 기본형) | 시험 중 |
| v0.20 | 2단계 화자 구분 ('?' 표시) | 예정 |
| v0.30 | 3단계 캐릭터 등록·저장·삭제 | 예정 |
| v0.40 | 4단계 시험 도구·기준 조정 | 예정 |
| v1.00 | 스마트 안경 연동 | 예정 |

자세한 내용: [개발 계획서](docs/plan.md) · [변경 내역](CHANGELOG.md)

## 설치 방법

**최신 버전 받기:** [Releases 최신 페이지](https://github.com/zpischun-eng/Watchear/releases/latest) · [APK 바로 받기](https://github.com/zpischun-eng/Watchear/releases/latest/download/Watchear.apk)

휴대폰 카메라로 아래 QR 코드를 찍으면 최신 APK를 바로 받습니다.

![최신 APK 받기 QR](docs/qr_latest_apk.png)

### 방법 1: 폰에서 직접 설치 (PC 필요 없음)

1. 위 링크(또는 QR)로 `Watchear.apk`를 내려받습니다.
2. 다운로드 완료 알림을 누르면 '출처를 알 수 없는 앱' 설치를 허용하라는 안내가 나옵니다. 안내를 따라 사용 중인 브라우저를 허용합니다.
   (설정 → 애플리케이션 → 특별한 접근 → 출처를 알 수 없는 앱 설치)
3. '설치'를 누릅니다. Play 프로텍트 경고가 나오면 세부정보를 열고 '무시하고 설치'를 누릅니다. (스토어 앱이 아니라서 나오는 경고입니다.)
4. 처음 실행할 때 마이크 권한을 '앱 사용 중에만 허용'으로 줍니다.
5. 설치가 끝나면 Wi-Fi를 끄거나 비행기 모드로 두어도 됩니다.

### 방법 2: PC에서 USB로 설치 (여러 대에 반복 설치할 때)

1. 폰에서 개발자 옵션 켜기: 설정 → 휴대전화 정보 → 소프트웨어 정보 → '빌드번호'를 7번 누릅니다.
2. 설정 → 개발자 옵션 → 'USB 디버깅'을 켭니다.
3. USB로 PC에 연결하고 폰에 뜨는 'USB 디버깅 허용'을 누릅니다.
4. PC에서 설치합니다 (adb는 Android SDK platform-tools에 들어 있습니다).

```
adb devices
adb install -r Watchear_v0.10.apk
adb -s <기기번호> install -r Watchear_v0.10.apk   # 여러 대 중 하나를 고를 때
```

메뉴 이름과 위치는 One UI 버전에 따라 조금 다를 수 있습니다. 설정 화면 위쪽 검색에서 '알 수 없는 앱', '빌드번호'로 찾으면 빠릅니다.

새 버전은 같은 방법으로 덮어 설치합니다. 앱을 지우면 앱 안의 정보도 함께 지워집니다.

## 개발 환경에서 빌드하기

- Android Studio(JDK 17), Java
- 저장소를 받아 Android Studio로 엽니다. 처음 빌드할 때 아래 두 가지를 자동으로 내려받습니다(인터넷 필요).
  - sherpa-onnx Android 라이브러리 2.0.4 (`app/libs/`, 약 58MB)
  - 한국어 스트리밍 음성 인식 모델 (`app/src/main/assets/`, 압축 파일 약 420MB 중 필요한 파일만)
- 명령줄: `./gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk`
- `main`에 올리면 GitHub Actions가 APK를 빌드하고, Releases에 새 버전(예: v0.10)을 게시하면 그 버전의 APK를 빌드해 릴리스에 붙입니다.

### 서명 키 안내

v0.x 시제품은 저장소에 들어 있는 **시험용 서명 키**(`signing/watchear-test.jks`)로 서명합니다. 누구나 같은 키로 서명할 수 있으므로, 실제 사용자에게 나눠 주는 v1.00부터는 저장소 밖에 보관하는 비공개 키로 바꿉니다. 키가 바뀌면 기존 앱 위에 덮어 설치할 수 없어 한 번 지웠다가 다시 설치해야 합니다.

## 사용한 오픈소스

- [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) (Apache-2.0) — 기기 안 음성 인식 엔진
- 한국어 스트리밍 Zipformer 모델 `sherpa-onnx-streaming-zipformer-korean-2024-06-16` — 모델 라이선스는 sherpa-onnx 모델 배포처를 확인해 주세요.

## 라이선스

이 저장소의 코드와 문서는 [MIT 라이선스](LICENSE)를 따릅니다.
