# 노인 필수 앱(효도폰) Google Play 등록 · 이미지 · 웹/TWA 안내 가이드

> 본 문서는 현재 소스 코드를 수정하지 않고, **Google Play Console 앱 등록 시 입력할 항목**, **등록용 이미지 준비 현황**, 그리고 **TWA / `.aab` 파일 위치 및 `https://cronya.pe.kr/silver/` 서버 파일 구성**을 한눈에 볼 수 있도록 정리한 가이드입니다.

---

## 1. 중요 확인: 이 앱은 TWA인가요, 네이티브 앱인가요?

결론부터 말씀드리면 **현재 프로젝트는 TWA(웹앱 래핑)가 아니라 네이티브 안드로이드(Kotlin + Jetpack Compose) 앱**입니다.

- 카메라 돋보기(`CameraX`), 손전등(`CameraManager`), 화면 공유(`MediaProjection`), 음성 읽기(`TextToSpeech`), 로컬 저장소(`Room`, `DataStore`)가 **안드로이드 네이티브 코드**로 구현되어 있습니다.
- `https://cronya.pe.kr/silver/`는 현재 앱 안에서 **필수 앱 목록 JSON(`apps.json`)과 아이콘 이미지를 불러오는 원격 설정 서버**로 연결되어 있습니다.

### 1-1. 구글 플레이에 올릴 앱 파일(`.aab` / `.apk`)은 어디 있나요?
- **현재 워크스페이스 내 디버그 빌드 파일**: `.build-outputs/app-debug.apk`
  - 단, `app-debug.apk`는 테스트용이므로 **Google Play Store 정식 등록에는 사용할 수 없습니다.**
- **Google Play Store 업로드용 파일(`.aab`) 받는 방법**:
  1. AI Studio 상단/설정 메뉴에서 **APK/AAB 생성(Export / Build AAB)** 을 실행합니다.
  2. 생성되는 **릴리즈 서명된 `.aab` (Android App Bundle)** 파일을 다운로드해 Google Play Console → **프로덕션(또는 비공개 테스트) → 새 버전 만들기**에 업로드하시면 됩니다.
- **현재 앱 기본 식별 정보** (`app/build.gradle.kts` 기준):
  - **패키지명 (`applicationId`)**: `kr.pe.cronya.silver`
  - **버전 코드 (`versionCode`)**: `1`
  - **버전 이름 (`versionName`)**: `1.0`
  - **지원 SDK**: 최소 `Android 7.0 (API 24)` / 타겟 `API 36`

### 1-2. 만약 `https://cronya.pe.kr/silver/` PWA 자체를 별도 TWA로 올리고 싶다면?
- 현재 워크스페이스에는 **TWA 프로젝트 파일이 포함되어 있지 않습니다.** (PWA를 TWA로 올리시려면 현재 네이티브 앱과는 별도 프로젝트로 빌드해야 합니다.)
- 참고로 TWA로 별도 빌드하실 경우 필요한 파일과 경로는 다음과 같습니다.
  1. **웹 서버(`https://cronya.pe.kr/silver/`)**:
     - `manifest.json` (앱 이름, `start_url`, `display: "standalone"`, 192×192 및 512×512 아이콘 포함)
     - 서비스 워커 (`sw.js`) 및 HTTPS 적용
  2. **도메인 루트(`https://cronya.pe.kr/.well-known/assetlinks.json`)**:
     - TWA 실행 시 상단 크롬 주소창을 없애기 위해 **앱 서명 키의 SHA-256 지문**과 패키지명을 담은 `assetlinks.json`을 **반드시 도메인 최상위 `/.well-known/` 경로**에 올려야 합니다.
  3. **TWA `.aab` 빌드 위치**:
     - PC에서 `npm i -g @bubblewrap/cli` 설치 후 `bubblewrap init --manifest https://cronya.pe.kr/silver/manifest.json` → `bubblewrap build`를 실행하면 해당 폴더에 **`app-release-bundle.aab`** 파일이 생성되며, 이 파일을 Play Console에 올립니다.
  - **주의**: TWA(웹뷰/크롬 탭 기반)에서는 현재 네이티브 앱에 구현된 **CameraX 돋보기·하드웨어 손전등·MediaProjection 원격 화면 공유** 기능을 동일하게 구현할 수 없으므로, **현 프로젝트의 기능을 그대로 출시하시려면 현재 네이티브 앱의 `.aab`를 업로드**하셔야 합니다.

---

## 2. Google Play Console 등록 시 입력할 항목 (복사용)

### 2-1. 기본 스토어 등록정보
| 항목 | 권장 입력값 | 비고 |
| --- | --- | --- |
| **앱 이름** | `노인 필수 앱 - 돋보기 큰글씨 전화` | 20자 (Google Play **30자 제한** 준수, 이모지·과장 문구 금지) |
| **간단한 설명** | `부모님 스마트폰을 더 쉽고 편하게! 큰 글씨, 돋보기, 가족 전화, 긴급 119, 원격지원까지 한곳에 모았습니다.` | 62자 (80자 제한 준수) |
| **카테고리** | `도구` (또는 `생산성`) | — |
| **기본 언어** | `한국어 (대한민국) - ko-KR` | — |
| **개발자 이메일** | `haram100925@gmail.com` | 고객 문의 수신 가능한 이메일 입력 |
| **웹사이트** | `https://cronya.pe.kr/silver/` | 선택 또는 보유 홈페이지 |
| **개인정보처리방침 URL** | `https://cronya.pe.kr/silver/privacy.html` *(별도 작성 후 업로드 필요)* | **필수 제출 항목** (카메라·전화·대략 위치·화면공유 안내 포함) |

### 2-2. 자세한 설명 (4,000자 이내 예시)
```text
부모님과 어르신에게 꼭 필요한 스마트폰 기능을 하나로 모았습니다.
큰 글씨, 카메라 돋보기, 가족 원터치 전화, 긴급전화 119, 필수 앱 모음, 가족 원격지원까지 한 화면에서 쉽고 편하게 이용하세요.

[주요 기능]
1. 어르신 맞춤 큰 글씨와 쉬운 홈 화면
- 처음 실행할 때부터 가장 읽기 편한 '아주 크게' 글자 크기가 적용됩니다.
- 필요한 기능만 큼직한 카드 버튼으로 배치해 오터치를 줄였습니다.
- 설정에서 고대비 화면 모드와 음성 안내(TTS) 속도를 조절할 수 있습니다.

2. 카메라 돋보기 & 손전등
- 약봉투, 설명서, 영수증의 작은 글씨를 카메라로 크게 확대해 보세요.
- 어두운 곳에서는 조명을 켜고, 손이 떨릴 때는 '화면 정지'와 '흑백 반전'으로 선명하게 읽을 수 있습니다.

3. 가족 전화 & 긴급전화 119 · 보이스피싱 예방
- 자주 연락하는 자녀·배우자 연락처를 등록해 버튼 한 번으로 전화하고 도움 문자를 보낼 수 있습니다.
- 119 구급·소방, 112 경찰, 1332 보이스피싱 신고 버튼과 현재 대략 위치가 담긴 긴급 문자 전송을 지원합니다.
- 보이스피싱 예방 수칙을 화면과 음성(소리로 듣기)으로 안내합니다.

4. 어르신 필수 앱 모음
- 카카오톡, 네이버, 유튜브, 카카오맵, 카카오 T, The건강보험 등 자주 쓰는 앱을 한곳에서 바로 열거나 스토어 설치 페이지로 안내합니다.

5. 자녀와 함께하는 가족 원격지원
- 스마트폰 사용이 막막할 때 '도와주세요'를 눌러 6자리 연결 코드를 자녀에게 전달하세요.
- 부모님의 직접 동의 후 화면 공유를 시작하며, 원격지원 중에는 상단 알림과 빨간 '지원 종료' 버튼으로 언제든 중단할 수 있습니다.
```

---

## 3. 앱 콘텐츠 · 권한 · 결제 심사 체크리스트

Google Play Console 좌측 하단 **앱 콘텐츠(App content)** 메뉴에서 아래 항목을 제출해야 합니다.

### 3-1. 기본 설문 항목
- **앱 액세스 권한**: `로그인이나 별도 인증 없이 모든 기능 사용 가능`
- **광고**: 무료 버전에 하단 배너 및 원격지원 전 광고 대기 화면이 포함되므로 **`예, 앱에 광고가 포함되어 있습니다`** 선택 (실제 광고 SDK 연동 시 AdMob ID 등록 필요)
- **콘텐츠 등급(IARC)**: 설문 완료 후 등급 발급 (단, 타겟 연령층은 **18세 이상(성인)** 또는 **13세 이상**으로 지정해 '어린이 대상 앱' 심사 강화에 걸리지 않도록 권장)
- **뉴스 앱 / 정부 앱 여부**: 모두 `아니요` (The건강보험은 외부 공식 앱 스토어 링크 연결만 제공)

### 3-2. 선언된 Android 권한 및 심사 소명 사유 (`AndroidManifest.xml` 기준)
| 권한 | 사용 목적 (Play 심사 설명용) | 비고 |
| --- | --- | --- |
| `CAMERA` | 카메라 돋보기 실시간 확대 및 조명 제어 | 사용자 버튼 클릭 시 런타임 요청 |
| `CALL_PHONE` | 가족 단축 전화 및 119·112 긴급전화 연결 | 미허용 시 기본 전화 다이얼(`ACTION_DIAL`)로 대체 |
| `ACCESS_COARSE_LOCATION` | 긴급 문자 발송 시 현재 대략 위치 링크 첨부 | 백그라운드 위치(`ACCESS_BACKGROUND_LOCATION`) 미사용 |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PROJECTION` | 부모님 동의 후 원격지원 화면 공유 실행 중 상태 알림 표시 | **심사 시 화면 공유 동의 → 알림 표시 → 지원 종료 과정을 담은 짧은 시연 영상 제출 요청 가능** |
| `POST_NOTIFICATIONS` | 원격지원 화면 공유 실행 중 알림 표시 (Android 13+) | 런타임 요청 |
| `INTERNET` / `ACCESS_NETWORK_STATE` | `https://cronya.pe.kr/silver/apps.json` 및 아이콘 로딩 | 설치 시 자동 허용 권한 |

> 참고: 저장소 권한(`READ_EXTERNAL_STORAGE`, `READ_MEDIA_*`), 문자 직접 발송(`SEND_SMS`), 전체 패키지 조회(`QUERY_ALL_PACKAGES`) 등 고위험 제한 권한은 사용하지 않았습니다.

### 3-3. 데이터 보안 (Data Safety)
- 현재 구현 기준으로 가족 연락처(Room), 원격지원 이력(Room), 글자 크기·설치 앱 목록(DataStore)은 **모두 사용자 기기 내부에만 저장**되며 외부 서버로 전송하지 않습니다.
- 추후 **Google AdMob(광고 SDK)** 또는 **Google Play Billing(구독 결제 SDK)** 을 실제로 추가하신 뒤에는 해당 SDK가 수집하는 광고 ID/결제 식별자 항목을 데이터 보안 설문에 체크해 주셔야 합니다.

### 3-4. 월 5,000원 프리미엄 구독 출시 전 필수 작업
- 현재 앱의 프리미엄 화면은 **무료/유료 UI 전환 프리뷰** 상태로 구현되어 있습니다.
- 실제 스토어에서 월 5,000원 정기결제를 받으려면 출시 전 다음 두 가지가 필요합니다.
  1. **Google Play Billing Library (`com.android.billingclient:billing-ktx`)** 코드 연동
  2. Play Console → **수익 창출 → 제품 → 정기 결제**에서 월 5,000원(부가세 포함) 구독 상품 ID 생성 (한국 대체 결제를 별도 신청하지 않는 한 외부 웹 결제 링크 사용 불가)

---

## 4. Play Console 등록용 이미지: 현재 있는 파일 vs 새로 준비할 파일

> 질문하신 **"등록할 이미지 다 있지?"**에 대한 정확한 답은 **앱 내부용 일러스트와 아이콘 원본은 있지만, Play Console 스토어 제출 규격에 맞춘 그래픽/스크린샷 파일은 별도로 준비하셔야 합니다.**

### 4-1. 현재 프로젝트에 이미 들어 있는 이미지 파일
| 용도 | 파일 경로 | 현재 상태 / 활용 방법 |
| --- | --- | --- |
| **런처 아이콘 원본** | `app/src/main/res/drawable/ic_launcher_art.jpg` | 커스텀 아이콘 아트워크 (정사각 1:1). **512×512 PNG로 리사이징/변환하면 Play 스토어 아이콘으로 활용 가능** |
| **앱 내 런처 PNG** | `app/src/main/res/mipmap-xxxhdpi/ic_launcher.png` | 안드로이드 기기 홈 화면용 `192×192 px` (스토어 제출 규격인 512px보다 작으므로 스토어에는 원본 사용 권장) |
| **상단/원격지원 일러스트** | `app/src/main/res/drawable/img_family_support_hero.jpg` | 16:9 비율 일러스트. Play 스토어 그래픽 이미지(1024×500) 제작 시 배경 소스로 활용 가능 |
| **보이스피싱 방패 이미지** | `app/src/main/res/drawable/img_phishing_shield.jpg` | 4:3 비율 일러스트 (앱 내 긴급·안전 화면용) |

### 4-2. Play Console 등록 시 추가로 만들어 올리셔야 하는 필수 이미지
| 스토어 등록 항목 | 필수 여부 | 요구 규격 | 준비 방법 |
| --- | --- | --- | --- |
| **앱 아이콘** | **필수** | `512 × 512 px`, 32비트 PNG (최대 1MB) | `ic_launcher_art.jpg`를 `512×512 PNG`로 변환 |
| **그래픽 이미지 (Feature Graphic)** | **필수** | `1024 × 500 px`, JPEG 또는 24비트 PNG (알파 투명도 없음) | `img_family_support_hero.jpg` 등을 활용해 앱명·핵심 문구를 넣은 1024×500 배너 제작 |
| **휴대전화 스크린샷** | **필수 (최소 2장, 권장 5~6장)** | 가로세로 `16:9` 또는 `9:16`, 한 변 `320 ~ 3,840 px`, PNG/JPEG | 에뮬레이터/실기기에서 **① 홈 화면 ② 카메라 돋보기 ③ 가족 전화 ④ 필수 앱 모음 ⑤ 원격지원 ⑥ 긴급전화 119** 캡처 |
| **7인치 · 10인치 태블릿 스크린샷** | 권장 (선택) | `320 ~ 3,840 px`, PNG/JPEG | 태블릿 에뮬레이터에서 3열 적응형 홈 화면 등 1~2장 캡처 |

---

## 5. `https://cronya.pe.kr/silver/` 서버에 올릴 파일 정리

현재 앱의 **필수 앱 모음** 화면이 참조하는 웹 서버 구성입니다.

1. **`https://cronya.pe.kr/silver/apps.json`**
   - 앱은 실행 시 위 주소를 호출해 `order` 순서대로 앱을 정렬하고 `iconUrl` 이미지를 불러옵니다.
   - 기준 양식은 프로젝트 내 `app/src/main/assets/apps.json`과 동일합니다.
   ```json
   {
     "version": 1,
     "updatedAt": "2026-11-24",
     "baseIconUrl": "https://cronya.pe.kr/silver/icons/",
     "apps": [
       {
         "id": "kakaotalk",
         "order": 1,
         "name": "카카오톡",
         "packageName": "com.kakao.talk",
         "category": "대화 · 영상통화",
         "description": "가족과 사진, 안부 문자, 무료 영상통화를 주고받아요.",
         "installGuideTip": "스토어에서 '설치' 버튼을 누른 뒤 본인 휴대폰 번호로 간단히 인증할 수 있습니다.",
         "iconUrl": "https://cronya.pe.kr/silver/icons/kakaotalk.png",
         "accentColor": "#FEE500",
         "enabled": true
       }
     ]
   }
   ```
2. **`https://cronya.pe.kr/silver/icons/` 폴더 내 아이콘 이미지**
   - 예: `kakaotalk.png`, `naver.png`, `youtube.png`, `kakaomap.png`, `kakaot.png`, `nhis.png` (권장 크기 `192×192` 또는 `256×256` PNG)
   - 서버에 파일이 아직 없어도 앱에서는 기기 설치 아이콘 또는 색상 배지로 자동 대체됩니다.
3. **`https://cronya.pe.kr/silver/privacy.html`** *(권장)*
   - Play Console에 입력할 개인정보처리방침 웹페이지도 같은 경로에 함께 호스팅하시면 관리가 편리합니다.
