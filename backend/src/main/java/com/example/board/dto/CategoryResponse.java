package com.example.board.dto;

import com.example.board.entity.Category;

/**
 * 카테고리 응답 DTO (mapEnabled = 지도 글쓰기 사용 여부)
 */
public record CategoryResponse(Long id, String name, boolean mapEnabled) {

    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.isMapEnabled());
    }
}
