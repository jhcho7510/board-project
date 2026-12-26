package com.example.board.dto;

import com.example.board.entity.Post;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 게시글 응답 DTO (서버 → 클라이언트)
 */
public record PostResponse(
        Long id,
        String title,
        String content,
        String category,    // 카테고리 이름 (예: "여행")
        String writer,
        Long authorId,      // 프론트에서 "내 글인지" 판단해 수정/삭제 버튼 표시
        int viewCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<PlaceResponse> places   // 여행 글의 장소 (없으면 빈 배열)
) {
    public static PostResponse from(Post post) {
        return new PostResponse(
                post.getId(),
                post.getTitle(),
                post.getContent(),
                post.getCategory().getName(),   // 같은 트랜잭션 안에서 같은 카테고리는 한 번만 조회됨
                post.getWriter(),
                post.getAuthor().getId(),   // LAZY 프록시라도 id 조회는 추가 쿼리 없음
                post.getViewCount(),
                post.getCreatedAt(),
                post.getUpdatedAt(),
                post.getPlaces().stream().map(PlaceResponse::from).toList()   // @BatchSize 로 목록도 쿼리 1번
        );
    }
}
