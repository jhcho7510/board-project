import { loadNaverMaps, onNaverAuthFailure } from '../naverMap.js';
import { FIT_PADDING, KOREA_CENTER, KOREA_ZOOM, PLACE_ZOOM, pinHtml, placeLabel } from './common.js';

/**
 * 네이버 지도(NAVER Maps JavaScript API v3) 어댑터
 * 어댑터 공통 모양: createMap(el, options) → { setPlaces, focus, fit, destroy }
 *
 * Leaflet 과 다른 점
 *  - 좌표 객체: new naver.maps.LatLng(lat, lng)  (Leaflet 은 [lat, lng] 배열)
 *  - 이벤트   : naver.maps.Event.addListener(대상, '이벤트', 함수)
 *  - 마커/선  : 만들 때 { map } 을 주면 지도에 표시, setMap(null) 로 제거
 */
export const label = '네이버 지도';

export async function createMap(el, { editable, onClick, onFatal, signal }) {
  const naver = await loadNaverMaps();
  signal?.throwIfAborted(); // 불러오는 사이 취소됐으면 지도를 만들지 않음
  const { maps } = naver;

  const map = new maps.Map(el, {
    center: new maps.LatLng(KOREA_CENTER.lat, KOREA_CENTER.lng),
    zoom: KOREA_ZOOM,
    scrollWheel: editable, // 보기 화면에서는 휠로 페이지가 스크롤되게
    zoomControl: true,
    zoomControlOptions: { position: maps.Position.TOP_LEFT, style: maps.ZoomControlStyle.SMALL },
    mapTypeControl: true,
  });

  const listeners = [];
  if (editable) {
    listeners.push(maps.Event.addListener(map, 'click', (e) => onClick(e.coord.lat(), e.coord.lng())));
  }
  // 키가 틀렸거나 서비스 URL(도메인)이 등록되지 않으면 지도 생성 후 네이버가 알려 줌
  const offAuth = onNaverAuthFailure(() => onFatal?.('네이버 지도 인증에 실패했습니다. Client ID와 서비스 URL 등록을 확인하세요.'));

  let overlays = []; // 지금 그려진 마커·선 (다시 그릴 때 지움)
  const clear = () => {
    overlays.forEach((o) => {
      maps.Event.clearInstanceListeners(o);
      o.setMap(null);
    });
    overlays = [];
  };

  const boundsOf = (places) => {
    const first = new maps.LatLng(places[0].latitude, places[0].longitude);
    const bounds = new maps.LatLngBounds(first, first);
    places.forEach((p) => bounds.extend(new maps.LatLng(p.latitude, p.longitude)));
    return bounds;
  };

  return {
    setPlaces(places, { draggable, onMarkerMove }) {
      clear();
      const path = places.map((p) => new maps.LatLng(p.latitude, p.longitude));
      if (path.length > 1) {
        overlays.push(new maps.Polyline({
          map, path, strokeColor: '#2f6fed', strokeWeight: 3, strokeOpacity: 0.7, strokeStyle: 'shortdash',
        }));
      }
      places.forEach((p, i) => {
        const marker = new maps.Marker({
          map,
          position: path[i],
          draggable,
          title: placeLabel(p, i), // 글자로만 표시됨 (XSS 안전)
          icon: {
            content: `<div class="map-pin">${pinHtml(i + 1)}</div>`,
            size: new maps.Size(28, 28),
            anchor: new maps.Point(14, 28),
          },
        });
        if (draggable) {
          maps.Event.addListener(marker, 'dragend', () => {
            const pos = marker.getPosition();
            onMarkerMove(i, pos.lat(), pos.lng());
          });
        }
        overlays.push(marker);
      });
    },
    focus(lat, lng) {
      map.morph(new maps.LatLng(lat, lng), Math.max(map.getZoom(), PLACE_ZOOM));
    },
    fit(places) {
      if (places.length === 0) return;
      if (places.length === 1) {
        map.setCenter(new maps.LatLng(places[0].latitude, places[0].longitude));
        map.setZoom(14);
      } else {
        map.fitBounds(boundsOf(places), { top: FIT_PADDING, right: FIT_PADDING, bottom: FIT_PADDING, left: FIT_PADDING });
      }
    },
    // 인증 실패 시 네이버가 내부 상태를 먼저 정리해 버려서 정리 함수가 예외를 낼 수 있음 → 하나씩 감싸서 무시
    destroy() {
      offAuth();
      const quiet = (fn) => { try { fn(); } catch { /* 이미 정리됨 */ } };
      quiet(clear);
      if (listeners.length) quiet(() => maps.Event.removeListener(listeners));
      quiet(() => map.destroy());
    },
  };
}
