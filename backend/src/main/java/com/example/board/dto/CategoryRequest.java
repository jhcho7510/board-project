package com.example.board.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 카테고리 추가/수정 요청 (관리자)
 *  - sortOrder 생략: 추가 시 맨 뒤, 수정 시 기존 순서 유지
 *  - mapEnabled 생략: 추가 시 false(일반 글쓰기), 수정 시 기존 값 유지
 */
public record CategoryRequest(
        @NotBlank(message = "카테고리 이름을 입력하세요.")
        @Size(max = 20, message = "카테고리 이름은 20자 이하로 입력하세요.")
        String name,

        Integer sortOrder,

        Boolean mapEnabled
) {
}
