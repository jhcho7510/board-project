package com.example.board.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * 카테고리 순서 일괄 변경 요청 (관리자)
 * 예) { "ids": [3, 1, 2] } → id 3 이 1번, id 1 이 2번, id 2 가 3번
 */
public record CategoryOrderRequest(
        @NotEmpty(message = "순서를 지정할 카테고리 목록이 비어 있습니다.")
        List<Long> ids
) {
}
