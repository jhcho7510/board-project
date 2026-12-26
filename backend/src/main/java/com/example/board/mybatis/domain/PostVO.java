package com.example.board.mybatis.domain;

import com.example.board.dto.PostResponse;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * post 테이블 한 행 + JOIN 으로 함께 읽는 값 (MyBatis 용 VO)
 *
 * JPA 는 post.getCategory().getName() 처럼 연관 객체를 따라가지만,
 * MyBatis 는 SQL 에서 category 테이블을 JOIN 해 categoryName 칸으로 바로 받습니다.
 * places 는 PostMapper.xml 의 resultMap(<collection>) 또는 별도 IN 쿼리로 채웁니다.
 */
public class PostVO {

    private Long id;
    private String title;
    private String content;
    private Long categoryId;
    private String categoryName;   // JOIN category
    private String writer;         // 작성자 닉네임 (글에 복사해 둔 값)
    private Long memberId;         // 작성 회원 id (권한 확인)
    private int viewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<PlaceVO> places = new ArrayList<>();

    public PostVO() {
    }

    public boolean isWrittenBy(Long memberId) {
        return this.memberId != null && this.memberId.equals(memberId);
    }

    public PostResponse toResponse() {
        return new PostResponse(id, title, content, categoryName, writer, memberId, viewCount,
                createdAt, updatedAt, places.stream().map(PlaceVO::toResponse).toList());
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public String getWriter() { return writer; }
    public void setWriter(String writer) { this.writer = writer; }
    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public int getViewCount() { return viewCount; }
    public void setViewCount(int viewCount) { this.viewCount = viewCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public List<PlaceVO> getPlaces() { return places; }
    public void setPlaces(List<PlaceVO> places) { this.places = places; }
}
