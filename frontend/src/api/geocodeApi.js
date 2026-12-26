/**
 * 장소 검색 · 주소 변환
 *
 *   searchPlaces('경복궁')        → { provider, results: [{ name, address, category?, latitude, longitude }] }
 *   reverseGeocode(37.57, 126.97) → { name, address } | null   (지도 클릭 위치의 주소)
 *
 * 1순위: 네이버
 *   - 장소 검색 : 우리 백엔드 GET /api/places/search → 네이버 지역 검색 API (비밀키는 서버에만)
 *   - 주소 변환 : 네이버 지도 JS 의 geocoder 서브모듈 (브라우저에서 바로)
 * 2순위: OpenStreetMap Nominatim (네이버 키가 없거나 실패했을 때)
 *   - 이용 규칙: 초당 1회 이하, 자동완성 금지 → 검색 버튼/엔터로만, 1.1초 간격 유지
 */
import { request } from './http.js';
import { isNaverMapUsable, naverReverseGeocode } from '../lib/naverMap.js';

// ===== 네이버 =====

/** 백엔드가 네이버 검색을 못 하는 경우(키 없음 503, 다른 백엔드 404) → null 을 돌려 대체 검색으로 */
async function searchNaver(query) {
  try {
    return await request(`/api/places/search?${new URLSearchParams({ query })}`);
  } catch (err) {
    if ([404, 502, 503].includes(err.status)) return null;
    throw err;
  }
}

// ===== OpenStreetMap Nominatim =====

const NOMINATIM = 'https://nominatim.openstreetmap.org';
const MIN_INTERVAL = 1100; // ms

let last = Promise.resolve();
let lastAt = 0;

/** 요청을 한 줄로 세워 1.1초 간격으로 보냄 */
function throttled(url) {
  const run = last.then(async () => {
    const wait = lastAt + MIN_INTERVAL - Date.now();
    if (wait > 0) await new Promise((r) => setTimeout(r, wait));
    lastAt = Date.now();
    const res = await fetch(url, { headers: { 'Accept-Language': 'ko' } });
    if (!res.ok) throw new Error(`장소 검색 실패 (${res.status})`);
    return res.json();
  });
  last = run.catch(() => {}); // 실패해도 다음 요청은 진행
  return run;
}

/** "경복궁, 청와대로, 궁정동, 종로구, 서울특별시, 03042, 대한민국" → 읽기 좋은 주소로 */
function shortAddress(item) {
  const a = item.address ?? {};
  const parts = [
    a.state ?? a.province,
    a.city ?? a.county,
    a.borough ?? a.city_district ?? a.suburb,
    a.road,
    a.house_number,
  ].filter(Boolean);
  return parts.length ? [...new Set(parts)].join(' ') : item.display_name;
}

function toPlace(item) {
  return {
    name: item.name || item.display_name.split(',')[0],
    address: shortAddress(item),
    latitude: Number(Number(item.lat).toFixed(6)),
    longitude: Number(Number(item.lon).toFixed(6)),
  };
}

async function searchOsm(query) {
  const params = new URLSearchParams({ q: query, format: 'jsonv2', addressdetails: 1, limit: 8 });
  const list = await throttled(`${NOMINATIM}/search?${params}`);
  return list.map(toPlace);
}

async function reverseOsm(latitude, longitude) {
  const params = new URLSearchParams({ lat: latitude, lon: longitude, format: 'jsonv2', addressdetails: 1, zoom: 18 });
  const item = await throttled(`${NOMINATIM}/reverse?${params}`);
  if (!item || item.error) return null;
  return { name: item.name || '', address: shortAddress(item) };
}

// ===== 공개 함수 =====

export async function searchPlaces(query) {
  const naver = await searchNaver(query);
  if (naver) return { provider: '네이버', results: naver };
  return { provider: 'OpenStreetMap', results: await searchOsm(query) };
}

export async function reverseGeocode(latitude, longitude) {
  if (isNaverMapUsable()) {
    try {
      return await naverReverseGeocode(latitude, longitude);
    } catch {
      // Reverse Geocoding API 가 선택 안 된 경우 등 → OpenStreetMap 으로
    }
  }
  return reverseOsm(latitude, longitude);
}
