[노인 필수 앱 · 효도폰] Google Play Store 등록용 이미지 모음

모든 이미지는 Play Console 권장 규격에 맞춰 PNG와 JPG 두 가지 포맷으로 준비되어 있습니다.
(모든 파일 용량이 1MB 미만으로 Play Console 업로드 제한을 충족합니다.)

1. 앱 아이콘 (512 × 512 px)
- store-assets/01_app_icon_512x512.png (185 KB, 512×512 PNG — 권장)
- store-assets/01_app_icon_512x512.jpg (19 KB, 512×512 JPG)

2. 그래픽 이미지 / Feature Graphic (1024 × 500 px)
- store-assets/02_feature_graphic_1024x500.png (200 KB)
- store-assets/02_feature_graphic_1024x500.jpg (104 KB)

3. 휴대전화 스크린샷 (1080 × 1920 px, 9:16)
- store-assets/phone/phone_01_home.png (.jpg) — 큰 글씨 홈 & AI 바로 물어보기
- store-assets/phone/phone_02_widget_4x4.png (.jpg) — 4×4 초대형 바탕화면 위젯
- store-assets/phone/phone_03_remote_control.png (.jpg) — 가족 원격지원 & 원격 터치 제어
- store-assets/phone/phone_04_essential_apps.png (.jpg) — 필수 앱 직접 추가 & 순서 변경
- store-assets/phone/phone_05_emergency_magnifier.png (.jpg) — 긴급 119·보이스피싱·카메라 돋보기

4. 폴더블 · 태블릿 스크린샷 (최소 변 1080px 이상, 대화면 규격 충족)
- store-assets/foldable_tablet/foldable_01_home_unfolded.png (.jpg) — 2160 × 1800 px (폴더블 펼친 화면 3열)
- store-assets/foldable_tablet/foldable_02_remote_and_widget.png (.jpg) — 2160 × 1800 px (폴더블 2분할 원격지원·위젯)
- store-assets/foldable_tablet/tablet_01_landscape_home.png (.jpg) — 1920 × 1200 px (10인치 태블릿·폴더블 가로)
- store-assets/foldable_tablet/tablet_02_landscape_apps_safety.png (.jpg) — 1920 × 1200 px (태블릿 가로 필수앱·긴급119)

5. 접근성(AccessibilityService) 명시적 공개 심사 동영상
- store-assets/accessibility_prominent_disclosure_demo.mp4 (약 29.5초, 1080 × 1920 px, 0.64 MB)
  · 앱 실행 → 원격지원 진입 → 접근성 API 사용 목적·방식 및 개인·민감 데이터 미수집 명시적 공개 및 동의 → 설정 허용 → 화면 공유 시작 흐름 전체 수록
  · Play Console '명시적 공개 동영상' 입력란에는 URL 링크만 입력할 수 있으므로, 위 MP4 파일을 YouTube('일부 공개') 또는 Google Drive('링크가 있는 모든 사용자 보기 가능')에 업로드한 뒤 해당 URL을 붙여넣어 주세요.

6. 포그라운드 서비스 미디어 프로젝션(FOREGROUND_SERVICE_MEDIA_PROJECTION) 심사 동영상 & 재심사 가이드
- store-assets/media_projection_fgs_demo.mp4 (참고용 흐름 영상)
- ⚠️ 중요 (Google Play 재심사 통과 핵심):
  Google Play 심사팀은 제출된 동영상과 실제 업로드된 AAB(versionCode 2 / 1.0.1)의 화면이
  일치하는지 직접 대조하므로, 아래 순서대로 **실제 스마트폰 화면 녹화(약 25초)**를 찍어
  YouTube('일부 공개') 또는 Google Drive('링크가 있는 모든 사용자 보기 가능') 링크로 제출하시는 것을 권장합니다.

  [실제 스마트폰 화면 녹화 5단계]
  1) 바탕화면에서 '노인 필수 앱' 아이콘 터치하여 실행
  2) 황금색 [도와주세요] 버튼 눌러 '가족 원격지원' 화면 진입
  3) 무료 안내 확인 후 동의 체크박스 선택 → [동의하고 화면 공유 시작] 터치
  4) 알림 권한 '허용' + Android 시스템 '화면 녹화 또는 전송을 시작할까요?'에서 [지금 시작] 터치
  5) 즉시 상단 알림창을 내려 '원격지원 화면 공유 중' 알림과 [지원 종료] 버튼을 보여준 뒤,
     [지원 종료] 또는 앱 내 빨간 [원격지원 종료하기] 버튼으로 즉시 종료되는 모습 촬영

  [Play Console 포그라운드 서비스 권한 입력 문구 예시]
  · 선택한 작업: 미디어 및 콘텐츠 프로젝션, 스트리밍 (Media projection / Screen sharing)
  · 기능 설명: 고령의 부모님이 '도와주세요 · 가족 원격지원' 화면에서 동의 후 [화면 공유 시작]을
    직접 눌렀을 때에만 MediaProjection을 통해 자녀 웹 뷰어로 스마트폰 화면을 실시간 전송하며,
    공유 중에는 즉시 상단 고정 알림(지원 종료 버튼 포함)을 표시하여 사용자가 언제든 중단할 수 있습니다.

7. 한 번에 내려받기
- store-assets/play-store-assets.zip (위 모든 PNG/JPG + 참고 동영상 2종 + README 포함)



