import { useCallback, useEffect, useRef, useState } from 'react';
import * as naverAdapter from '../lib/maps/naverAdapter.js';
import * as leafletAdapter from '../lib/maps/leafletAdapter.js';
import { isNaverMapConfigured } from '../lib/naverMap.js';

const ADAPTERS = { naver: naverAdapter, osm: leafletAdapter };

/**
 * 여행 장소 지도 — 네이버 지도 (키가 없거나 인증 실패 시 OpenStreetMap 으로 자동 전환)
 *
 *  <TravelMap places={[{ name, address, latitude, longitude }]} />            보기 전용 (상세 화면)
 *  <TravelMap places={...} editable onMapClick={(lat, lng) => ...}
 *             onMarkerMove={(index, lat, lng) => ...} focus={{ lat, lng, key }} />   글쓰기 화면
 *
 *  - 장소는 순서대로 번호 마커 1, 2, 3 ... + 이동 경로(점선)로 표시
 *  - editable 이면 지도 클릭으로 장소 추가, 마커 드래그로 위치 조정
 *  - focus 가 바뀌면 그 위치로 이동 (검색 결과를 골랐을 때)
 *
 * 지도 종류마다 API 가 달라서, 같은 모양(createMap → setPlaces/focus/fit/destroy)의
 * "어댑터"로 감싸 두었습니다. 이 컴포넌트는 어떤 지도인지 몰라도 됩니다.
 */
export default function TravelMap({ places, editable = false, onMapClick, onMarkerMove, focus, height = 380 }) {
  const containerRef = useRef(null);
  const mapRef = useRef(null);       // 어댑터가 만든 지도 { setPlaces, focus, fit, destroy }
  const fittedRef = useRef(false);
  const [provider, setProvider] = useState(isNaverMapConfigured() ? 'naver' : 'osm');
  const [ready, setReady] = useState(false);
  const [notice, setNotice] = useState('');
  const [error, setError] = useState('');

  // 네이버 지도에서 문제가 생기면(인증 실패·내부 오류) OpenStreetMap 으로 전환
  const providerRef = useRef(provider);
  providerRef.current = provider;
  const fallbackToOsm = useCallback((message) => {
    if (providerRef.current !== 'naver') return;
    setNotice(`${message} 임시로 OpenStreetMap 지도를 표시합니다.`);
    setProvider('osm');
  }, []);

  /** 지도 조작은 외부 라이브러리 호출이라 예외가 나도 화면 전체가 깨지지 않게 감쌈 */
  const safely = useCallback((fn) => {
    try {
      fn();
    } catch (e) {
      if (providerRef.current === 'naver') fallbackToOsm('네이버 지도에서 오류가 발생했습니다.');
      else setError(e.message);
    }
  }, [fallbackToOsm]);

  // 콜백은 매 렌더마다 새로 만들어지므로 ref 로 최신 값을 참조 (지도 이벤트는 한 번만 등록)
  const handlers = useRef({});
  handlers.current = { onMapClick, onMarkerMove };

  // 1) 지도 생성 / 정리 (provider 가 바뀌면 새 지도로 다시 생성)
  useEffect(() => {
    // 개발 모드(StrictMode)는 effect 를 "실행 → 정리 → 실행" 두 번 돌림.
    // 첫 번째 실행의 지도 생성은 abort 로 취소해서 같은 div 에 지도가 두 개 생기지 않게 함
    const controller = new AbortController();
    let cancelled = false;
    let instance = null;
    fittedRef.current = false;

    ADAPTERS[provider]
      .createMap(containerRef.current, {
        editable,
        onClick: (lat, lng) => handlers.current.onMapClick?.(lat, lng),
        onFatal: (message) => !cancelled && fallbackToOsm(message),
        signal: controller.signal,
      })
      .then((map) => {
        if (cancelled) {
          safely(() => map.destroy());
          return;
        }
        instance = map;
        mapRef.current = map;
        setReady(true);
      })
      .catch((e) => {
        if (cancelled) return;
        if (provider === 'naver') fallbackToOsm(e.message);
        else setError(e.message);
      });

    return () => {
      cancelled = true;
      controller.abort();
      setReady(false);
      if (instance) {
        try {
          instance.destroy();
        } catch {
          // 정리 중 오류는 무시 (이미 사라진 지도)
        }
      }
      mapRef.current = null;
    };
  }, [provider, editable, fallbackToOsm, safely]);

  // 2) 장소가 바뀔 때마다 마커·경로 다시 그리기
  useEffect(() => {
    if (!ready || !mapRef.current) return;
    const map = mapRef.current;
    safely(() => {
      map.setPlaces(places, {
        draggable: editable,
        onMarkerMove: (i, lat, lng) => handlers.current.onMarkerMove?.(i, lat, lng),
      });
      // 처음 장소가 생겼을 때 한 번만 전체가 보이게 맞춤 (이후 클릭으로 추가할 때는 화면 유지)
      if (!fittedRef.current && places.length > 0) {
        fittedRef.current = true;
        map.fit(places);
      }
    });
  }, [ready, places, editable, safely]);

  // 3) 특정 위치로 이동
  useEffect(() => {
    if (!ready || !focus || !mapRef.current) return;
    const map = mapRef.current;
    safely(() => map.focus(focus.lat, focus.lng));
  }, [ready, focus, safely]);

  return (
    <div className="travel-map">
      {notice && <p className="map-fallback-notice">{notice}</p>}
      {error && <p className="error">{error}</p>}
      {/* key: 지도 종류가 바뀌면 새 div 로 교체 (이전 지도가 남긴 DOM 과 섞이지 않게) */}
      <div key={provider} ref={containerRef} className="travel-map-canvas" style={{ height }} />
      {places.length > 1 && (
        <button type="button" className="btn btn-light btn-sm travel-map-fit" onClick={() => mapRef.current && safely(() => mapRef.current.fit(places))}>
          전체 보기
        </button>
      )}
    </div>
  );
}
