import { loadLeaflet } from '../leaflet.js';
import { FIT_PADDING, KOREA_CENTER, KOREA_ZOOM, PLACE_ZOOM, pinHtml, placeLabel } from './common.js';

/**
 * OpenStreetMap(Leaflet) 지도 어댑터 — 네이버 지도 키가 없거나 인증에 실패했을 때 사용
 * 어댑터 공통 모양: createMap(el, options) → { setPlaces, focus, fit, destroy }
 */
export const label = 'OpenStreetMap';

export async function createMap(el, { editable, onClick, signal }) {
  const L = await loadLeaflet();
  // 불러오는 사이 화면이 바뀌었으면(취소) 같은 div 에 지도를 두 번 만들지 않도록 중단
  signal?.throwIfAborted();
  const map = L.map(el, { scrollWheelZoom: editable }).setView([KOREA_CENTER.lat, KOREA_CENTER.lng], KOREA_ZOOM);
  L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
  }).addTo(map);
  const layer = L.layerGroup().addTo(map);
  if (editable) map.on('click', (e) => onClick(e.latlng.lat, e.latlng.lng));

  return {
    setPlaces(places, { draggable, onMarkerMove }) {
      layer.clearLayers();
      const latlngs = places.map((p) => [p.latitude, p.longitude]);
      if (latlngs.length > 1) {
        L.polyline(latlngs, { color: '#2f6fed', weight: 3, opacity: 0.7, dashArray: '6 8' }).addTo(layer);
      }
      places.forEach((p, i) => {
        const marker = L.marker([p.latitude, p.longitude], {
          draggable,
          title: placeLabel(p, i), // title 은 글자로만 표시됨 (XSS 안전)
          icon: L.divIcon({ className: 'map-pin', html: pinHtml(i + 1), iconSize: [28, 28], iconAnchor: [14, 28] }),
        });
        if (draggable) {
          marker.on('dragend', (e) => {
            const { lat, lng } = e.target.getLatLng();
            onMarkerMove(i, lat, lng);
          });
        }
        marker.addTo(layer);
      });
    },
    focus(lat, lng) {
      map.setView([lat, lng], Math.max(map.getZoom(), PLACE_ZOOM));
    },
    fit(places) {
      if (places.length === 0) return;
      const latlngs = places.map((p) => [p.latitude, p.longitude]);
      if (latlngs.length === 1) map.setView(latlngs[0], 14);
      else map.fitBounds(latlngs, { padding: [FIT_PADDING, FIT_PADDING] });
    },
    destroy() {
      map.remove();
    },
  };
}
