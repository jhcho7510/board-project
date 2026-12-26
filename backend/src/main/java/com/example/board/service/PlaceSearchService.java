package com.example.board.service;

import com.example.board.dto.PlaceSearchResult;
import com.example.board.exception.ExternalServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.HtmlUtils;

import java.util.List;
import java.util.Objects;

/**
 * 네이버 지역 검색 API 로 장소 검색 (예: "경복궁" → 이름·주소·좌표)
 *   https://developers.naver.com/docs/serviceapi/search/local/local.md
 *
 * 왜 서버를 거치나?
 *  - 이 API 는 Client Secret 이 필요 → 브라우저 코드에 넣으면 누구나 볼 수 있음
 *  - 브라우저에서 openapi.naver.com 을 직접 부르면 CORS 로 막힘
 *
 * 키 설정 (application.yml 의 naver.search.* 또는 환경변수)
 *   NAVER_SEARCH_CLIENT_ID=...  NAVER_SEARCH_CLIENT_SECRET=...
 * 키가 없으면 503 → 프론트가 OpenStreetMap 검색으로 대신합니다.
 */
@Service
public class PlaceSearchService {

    private static final Logger log = LoggerFactory.getLogger(PlaceSearchService.class);
    private static final int DISPLAY = 5; // 네이버 지역 검색은 한 번에 최대 5건

    private final RestClient client;
    private final String clientId;
    private final String clientSecret;

    public PlaceSearchService(RestClient.Builder builder,
                              @Value("${naver.search.client-id:}") String clientId,
                              @Value("${naver.search.client-secret:}") String clientSecret) {
        this.client = builder.baseUrl("https://openapi.naver.com").build();
        this.clientId = clientId.trim();
        this.clientSecret = clientSecret.trim();
    }

    public boolean isConfigured() {
        return !clientId.isEmpty() && !clientSecret.isEmpty();
    }

    public List<PlaceSearchResult> search(String query) {
        if (!isConfigured()) {
            throw new ExternalServiceException(HttpStatus.SERVICE_UNAVAILABLE,
                    "네이버 장소 검색 API 키가 설정되지 않았습니다.");
        }
        try {
            NaverLocalResponse response = client.get()
                    // {query} 템플릿 변수로 넘기면 한글·특수문자(&, # 등)가 안전하게 인코딩됨
                    .uri("/v1/search/local.json?query={query}&display={display}", query, DISPLAY)
                    .header("X-Naver-Client-Id", clientId)
                    .header("X-Naver-Client-Secret", clientSecret)
                    .retrieve()
                    .body(NaverLocalResponse.class);
            if (response == null || response.items() == null) return List.of();
            return response.items().stream()
                    .map(PlaceSearchService::toResult)
                    .filter(Objects::nonNull)
                    .toList();
        } catch (RestClientResponseException e) {
            // 401: 키 오류, 429: 호출 한도 초과 등 — 응답 본문에 원인이 있음 (서버 로그에만 남김)
            log.warn("네이버 장소 검색 실패 {}: {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new ExternalServiceException(HttpStatus.BAD_GATEWAY,
                    "네이버 장소 검색에 실패했습니다. (" + e.getStatusCode().value() + ")");
        } catch (RestClientException e) {
            log.warn("네이버 장소 검색 실패: {}", e.getMessage());
            throw new ExternalServiceException(HttpStatus.BAD_GATEWAY, "네이버 장소 검색에 연결하지 못했습니다.");
        }
    }

    /**
     * 네이버 응답 항목 → 검색 결과
     *  - title 에는 검색어 강조용 <b> 태그와 &amp; 같은 HTML 엔티티가 섞여 있음 → 제거
     *  - mapx / mapy 는 경도·위도(WGS84) × 10,000,000 정수 문자열 (예: "1269767818" → 126.9767818)
     */
    static PlaceSearchResult toResult(NaverLocalItem item) {
        try {
            double longitude = Long.parseLong(item.mapx()) / 1e7;
            double latitude = Long.parseLong(item.mapy()) / 1e7;
            if (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) return null;
            String name = HtmlUtils.htmlUnescape(item.title().replaceAll("<[^>]*>", "")).trim();
            String address = (item.roadAddress() != null && !item.roadAddress().isBlank())
                    ? item.roadAddress() : item.address();
            return new PlaceSearchResult(name, address, item.category(),
                    Math.round(latitude * 1e6) / 1e6, Math.round(longitude * 1e6) / 1e6);
        } catch (RuntimeException e) {
            return null; // 좌표가 없거나 형식이 다른 항목은 건너뜀
        }
    }

    /** 네이버 응답 JSON 중 필요한 필드만 (나머지는 무시) */
    record NaverLocalResponse(List<NaverLocalItem> items) {
    }

    record NaverLocalItem(String title, String category, String address, String roadAddress,
                          String mapx, String mapy) {
    }
}
