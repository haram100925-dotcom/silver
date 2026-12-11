/**
 * 노인 필수 앱(효도폰) 가족 원격지원 웹 뷰어 - Google 애드센스 설정 파일
 *
 * 현재 cronya.pe.kr 계정의 실제 애드센스 ID와 슬롯 ID가 적용되어 있습니다.
 * 그대로 https://cronya.pe.kr/silver/adsense-config.js 경로에 업로드하시면 됩니다.
 *
 * ※ 참고:
 *  - 웹 전면 광고(Vignette)는 별도 슬롯 ID가 없으며,
 *    Google 애드센스 콘솔 > 광고 > 사이트 기준 > 자동 광고 > [오버레이 형식] > [전면 광고] 토글로 켜집니다.
 */
window.SILVER_ADSENSE_CONFIG = {
  // 광고 사용 여부 (true: 사용, false: 전체 숨김)
  enabled: true,

  // Google 애드센스 게시자 ID
  publisherId: "ca-pub-2281115817010682",

  // 디스플레이 광고 단위 슬롯 ID (상단·입장안내·하단 모두 적용)
  slots: {
    topBanner: "2118625088",
    entryCard: "2118625088",
    bottomBanner: "2118625088"
  },

  // 입장 전 안내 카드 대기 시간(초) - 0~10초 권장 (기본 5초)
  entryDelaySeconds: 5
};
