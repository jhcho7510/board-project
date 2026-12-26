package com.example.board.exception;

import org.springframework.http.HttpStatus;

/**
 * 외부 API(네이버 검색 등) 문제
 *  - 503 Service Unavailable : 키가 설정되지 않음 → 프론트는 다른 검색(OpenStreetMap)으로 대체
 *  - 502 Bad Gateway         : 외부 API 호출 실패 (키 오류, 한도 초과, 네트워크)
 */
public class ExternalServiceException extends RuntimeException {

    private final HttpStatus status;

    public ExternalServiceException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
