# 노인 필수 앱 · 웹 뷰어 애드센스 연동 및 배포 가이드

이 폴더(`web-viewer/`)의 `silver-web-upload.zip`은 **`cronya.pe.kr` 애드센스 실키(`ca-pub-2281115817010682`, 슬롯 `2118625088`)**가 이미 반영된 상태입니다. 추가 키 입력이나 AMP 코드 없이 서버 `/silver/` 경로에 바로 업로드하시면 됩니다.

---

## 1. 더 필요한 키가 있나요? / AMP 코드는 넣어야 하나요?

1. **더 필요한 키는 없습니다.**
   - Google 애드센스 웹 전면 광고는 AdMob과 달리 **전면 광고 전용 슬롯 ID가 따로 없습니다.**
   - 이미 주신 `ca-pub-2281115817010682`와 슬롯 `2118625088`만으로 상단 배너 · 입장 전 안내 카드 · 하단 배너 3곳이 모두 동작합니다.
2. **AMP(`amp-ad`) 코드는 넣지 않아도 됩니다.**
   - `view.html`은 AMP 페이지가 아니라 일반 반응형 HTML5 페이지이므로, 일반 `adsbygoogle.js` 방식만 사용합니다. (`amp-ad` 코드를 넣으면 일반 HTML에서는 작동하지 않습니다.)

---

## 2. 웹 전면 광고(Vignette) 켜는 방법 (애드센스 콘솔에서 1회 설정)

1. [Google 애드센스](https://adsense.google.com) 접속 → 왼쪽 메뉴 **광고** 클릭
2. **사이트 기준** 탭에서 `cronya.pe.kr` 오른쪽 **수정(연필 아이콘)** 클릭
3. **자동 광고** 스위치 **켜기**
4. **오버레이 형식** 메뉴 열기 → **전면 광고(Vignette)** 체크 후 **사이트에 적용** 클릭

> 설정 후에는 자녀가 입장 전 안내 카드에서 **부모님 화면 연결하기 →** 버튼을 눌러 화면이 전환될 때 Google 공식 정책에 맞춰 전면 광고가 자동 노출됩니다.

---

## 3. 서버 업로드 방법 (`https://cronya.pe.kr/silver/`)

`ads.txt`는 이미 서버 도메인 루트에 있으므로 **압축 파일(`silver-web-upload.zip`)의 내용만 그대로 `/silver/` 폴더에 덮어쓰기** 하시면 끝납니다.

| 업로드 파일 | 서버 경로 | 역할 |
| --- | --- | --- |
| `view.html` | `https://cronya.pe.kr/silver/view.html` | 가족 원격지원 웹 뷰어 (입장 전 안내 + 상·하단 배너) |
| `adsense-config.js` | `https://cronya.pe.kr/silver/adsense-config.js` | 애드센스 키 설정 (`ca-pub-2281115817010682` / `2118625088` 반영 완료) |
| `remote_api.php` | `https://cronya.pe.kr/silver/remote_api.php` | 화면 프레임 및 원격 터치 명령 중계 API |
| `privacy.html` | `https://cronya.pe.kr/silver/privacy.html` | 개인정보처리방침 (AdMob·AdSense 광고 쿠키 안내) |
| `README.md` | (참고 문서, 업로드 생략 가능) | 배포 안내 문서 |

---

## 4. 업로드 후 확인 방법

1. 스마트폰 일반 브라우저(광고 차단기 꺼짐 상태)에서 `https://cronya.pe.kr/silver/view.html?code=123456` 접속
2. 상단·하단 배너와 **부모님 원격지원 화면 연결 안내** 카드 내 광고가 정상 표시되는지 확인
3. 5초 후 **부모님 화면 연결하기 →** 클릭 시 실시간 화면 대기 화면으로 전환되는지 확인
