package com.example.board.dto;

import com.example.board.entity.Category;

/**
 * 관리 화면용 카테고리 응답: 순서와 글 수 포함
 * (글이 있는 카테고리는 삭제할 수 없으므로 화면에서 미리 알려 주기 위함)
 */
public record AdminCategoryResponse(Long id, String name, int sortOrder, boolean mapEnabled, long postCount) {

    public static AdminCategoryResponse from(Category category, long postCount) {
        return new AdminCategoryResponse(category.getId(), category.getName(), category.getSortOrder(),
                category.isMapEnabled(), postCount);
    }
}
