package com.example.board.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * 페이징 응답 DTO
 * Spring의 Page 객체를 그대로 내보내면 JSON 구조가 복잡하므로 필요한 것만 담습니다.
 *
 * page: 0부터 시작하는 현재 페이지 번호
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
    /** MyBatis: 조회한 목록 + 전체 개수(COUNT 쿼리)로 직접 계산 */
    public static <T> PageResponse<T> of(List<T> content, int page, int size, long totalElements) {
        int totalPages = size == 0 ? 1 : (int) Math.ceil((double) totalElements / size);
        return new PageResponse<>(content, page, size, totalElements, totalPages,
                page == 0, page + 1 >= totalPages);
    }

    /** JPA: Spring Data 의 Page 객체에서 변환 */
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }
}
