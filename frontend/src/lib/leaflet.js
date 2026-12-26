/**
 * 지도 라이브러리 Leaflet 1.9.4 를 CDN 에서 한 번만 불러옵니다.
 *   const L = await loadLeaflet();
 *
 * - 지도 타일은 OpenStreetMap 을 사용 → API 키 없이 바로 동작
 * - integrity(SRI): 받은 파일의 해시가 다르면 브라우저가 실행을 거부 → CDN 파일 변조 방지
 * - 지도 글쓰기/상세 화면에 들어갈 때만 불러오므로 목록 화면은 가벼운 그대로입니다.
 *
 * npm 으로 쓰려면: npm install leaflet → import L from 'leaflet'; import 'leaflet/dist/leaflet.css';
 * (현재 frontend/node_modules 가 root 소유라 npm install 이 실패해서 CDN 방식을 사용)
 */
const VERSION = '1.9.4';
const CSS = {
  href: `https://unpkg.com/leaflet@${VERSION}/dist/leaflet.css`,
  integrity: 'sha256-p4NxAoJBhIIN+hmNHrzRCf9tD/miZyoHS5obTRR9BMY=',
};
const JS = {
  src: `https://unpkg.com/leaflet@${VERSION}/dist/leaflet.js`,
  integrity: 'sha256-20nQCchB9co0qIjJZRGuk2/Z9VM+kNiyxNV1lvTlZBo=',
};

let loading = null;

export function loadLeaflet() {
  if (window.L) return Promise.resolve(window.L);
  if (loading) return loading;

  loading = new Promise((resolve, reject) => {
    const link = document.createElement('link');
    link.rel = 'stylesheet';
    link.href = CSS.href;
    link.integrity = CSS.integrity;
    link.crossOrigin = '';
    document.head.appendChild(link);

    const script = document.createElement('script');
    script.src = JS.src;
    script.integrity = JS.integrity;
    script.crossOrigin = '';
    script.onload = () => resolve(window.L);
    script.onerror = () => {
      loading = null; // 다음에 다시 시도
      script.remove();
      reject(new Error('지도를 불러오지 못했습니다. 인터넷 연결을 확인하세요.'));
    };
    document.head.appendChild(script);
  });
  return loading;
}
