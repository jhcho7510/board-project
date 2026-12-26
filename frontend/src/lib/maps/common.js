/** 지도 공통 값 · 도우미 (네이버 / OpenStreetMap 어댑터가 함께 사용) */
export const KOREA_CENTER = { lat: 36.4, lng: 127.8 };
export const KOREA_ZOOM = 7;
export const PLACE_ZOOM = 15; // 장소 하나를 볼 때 확대 수준
export const FIT_PADDING = 40;

/** 번호 핀 HTML (숫자만 들어가므로 XSS 걱정 없음) — 모양은 index.css 의 .map-pin */
export const pinHtml = (no) => `<span><b>${no}</b></span>`;

/** 마커에 마우스를 올렸을 때 보여 줄 글자 (사용자 입력은 HTML 이 아닌 글자로만 다룸) */
export const placeLabel = (place, index) =>
  `${index + 1}. ${place.name || '(이름 없음)'}${place.address ? `\n${place.address}` : ''}`;
