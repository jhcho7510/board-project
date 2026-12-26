/**
 * 네이버 지도 JavaScript API v3 를 한 번만 불러옵니다.
 *
 * 키 설정: frontend/.env.local 에
 *   VITE_NAVER_MAP_KEY_ID=발급받은_Client_ID
 * 를 넣고 dev 서버를 다시 시작하세요. (네이버 클라우드 플랫폼 > Maps > Application 등록,
 *  "Web 서비스 URL" 에 http://localhost:5173, http://localhost:5174 등록 필수)
 *
 * 키가 없으면 isNaverMapConfigured() 가 false → OpenStreetMap 지도를 사용합니다.
 * submodules=geocoder : 지도 클릭 위치 → 주소 변환(reverseGeocode) 기능
 */
export const NAVER_MAP_KEY_ID = (import.meta.env.VITE_NAVER_MAP_KEY_ID ?? '').trim();

export const isNaverMapConfigured = () => NAVER_MAP_KEY_ID !== '';

let loading = null;
let authFailed = false;
const authListeners = new Set();

// 네이버 지도는 인증에 실패하면 전역 함수 window.navermap_authFailure 를 호출합니다.
window.navermap_authFailure = () => {
  authFailed = true;
  authListeners.forEach((fn) => fn());
};

/** 인증 실패 알림 등록 → 해제 함수 반환 */
export function onNaverAuthFailure(fn) {
  if (authFailed) {
    setTimeout(fn, 0);
    return () => {};
  }
  authListeners.add(fn);
  return () => authListeners.delete(fn);
}

/** 네이버 지도를 지금 쓸 수 있는지 (키 있음 + 로드됨 + 인증 실패 아님) */
export const isNaverMapUsable = () => isNaverMapConfigured() && !authFailed && Boolean(window.naver?.maps);

export function loadNaverMaps() {
  if (!isNaverMapConfigured()) return Promise.reject(new Error('네이버 지도 키가 없습니다.'));
  if (authFailed) return Promise.reject(new Error('네이버 지도 인증에 실패했습니다.'));
  if (window.naver?.maps?.Map) return Promise.resolve(window.naver);
  if (loading) return loading;

  loading = new Promise((resolve, reject) => {
    const script = document.createElement('script');
    const params = new URLSearchParams({ ncpKeyId: NAVER_MAP_KEY_ID, submodules: 'geocoder' });
    script.src = `https://oapi.map.naver.com/openapi/v3/maps.js?${params}`;
    script.onload = () => {
      // geocoder 같은 서브모듈은 본체보다 늦게 준비될 수 있어 onJSContentLoaded 를 기다림
      const naver = window.naver;
      if (!naver?.maps) {
        reject(new Error('네이버 지도를 불러오지 못했습니다.'));
      } else if (naver.maps.jsContentLoaded) {
        resolve(naver);
      } else {
        naver.maps.onJSContentLoaded = () => resolve(naver);
      }
    };
    script.onerror = () => {
      loading = null;
      script.remove();
      reject(new Error('네이버 지도를 불러오지 못했습니다. 인터넷 연결을 확인하세요.'));
    };
    document.head.appendChild(script);
  });
  return loading;
}

/**
 * 좌표 → 주소 (네이버 Reverse Geocoding)
 *   → { name: 건물명 또는 '', address: 도로명/지번 주소 } | null
 * NCP 콘솔에서 이 Application 에 "Reverse Geocoding" API 도 선택해야 동작합니다.
 */
export function naverReverseGeocode(lat, lng) {
  const { maps } = window.naver;
  return new Promise((resolve, reject) => {
    maps.Service.reverseGeocode(
      {
        coords: new maps.LatLng(lat, lng),
        orders: [maps.Service.OrderType.ROAD_ADDR, maps.Service.OrderType.ADDR].join(','),
      },
      (status, response) => {
        if (status !== maps.Service.Status.OK) {
          reject(new Error('네이버 주소 변환 실패'));
          return;
        }
        const v2 = response.v2 ?? {};
        const address = v2.address?.roadAddress || v2.address?.jibunAddress || '';
        const road = (v2.results ?? []).find((r) => r.name === 'roadaddr');
        const building = road?.land?.addition0?.value ?? '';
        resolve(address || building ? { name: building, address } : null);
      }
    );
  });
}
