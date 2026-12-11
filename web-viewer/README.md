# `https://cronya.pe.kr/silver/` 웹 뷰어 & 필수앱 설정 업로드 안내

이 폴더(`web-viewer/`)에는 안드로이드 앱의 **가족 원격지원(A방법: 웹 뷰어 연결)**을 실제로 동작시키기 위한 서버 파일이 들어 있습니다.

## 1. 서버에 업로드할 파일 목록 (`https://cronya.pe.kr/silver/`)

| 파일 | 업로드 경로 | 역할 |
| --- | --- | --- |
| `web-viewer/view.html` | `https://cronya.pe.kr/silver/view.html` | 자녀가 링크를 열어 부모님 화면을 실시간으로 보는 웹 뷰어 |
| `web-viewer/remote_api.php` | `https://cronya.pe.kr/silver/remote_api.php` | 부모님 폰이 보낸 화면 프레임을 임시 저장·전달하고 종료 시 삭제하는 API |
| `app/src/main/assets/apps.json` | `https://cronya.pe.kr/silver/apps.json` | 필수 앱 목록·순서·아이콘 URL 설정 파일 |
| 앱 아이콘 PNG들 | `https://cronya.pe.kr/silver/icons/*.png` | `apps.json`에서 참조하는 앱 아이콘 이미지 |

## 2. 동작 흐름
1. 부모님 앱이 6자리 코드(예: `482915`)를 생성하고 **`https://cronya.pe.kr/silver/view.html?code=482915`** 링크를 문자/카톡으로 자녀에게 전달합니다.
2. 부모님이 앱에서 큰 동의 상자를 누르고 바로 **동의하고 화면 공유 바로 시작**을 누르면 `RemoteSupportService`가 화면을 JPEG(약 540px, 0.65초 간격)로 압축해 `POST https://cronya.pe.kr/silver/remote_api.php?action=upload&code=482915`로 전송합니다.
3. 자녀가 브라우저에서 `view.html?code=482915` 링크를 열면 **먼저 5초 안내 광고 화면**이 표시된 뒤(Google AdSense / 카카오 애드핏 코드를 `#webAdSlot`에 삽입 가능), 부모님 스마트폰 실시간 화면으로 입장합니다.
4. 부모님이 **지원 종료**를 누르면 `action=stop` 요청이 전송되어 서버 임시 프레임이 즉시 삭제되고(최대 5분 후 자동 만료), 자녀 뷰어에도 종료 안내가 표시됩니다.

> 참고: 만약 `cronya.pe.kr` 서버가 PHP가 아니라 Node.js(Express) 환경이라면 `remote_api.php` 대신 `/silver/remote_api.php` 경로로 `action=upload`(raw `image/jpeg`), `action=frame`(GET `image/jpeg`), `action=stop`(POST, 상태 410 반환)을 처리하도록 라우팅하시면 동일하게 동작합니다.
