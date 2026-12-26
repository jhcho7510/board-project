package com.example.board.entity;

import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import org.hibernate.annotations.BatchSize;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 게시글 엔티티 = DB의 post 테이블과 1:1 매핑
 */
@Entity
@Table(name = "post")
@EntityListeners(AuditingEntityListener.class)
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // auto increment
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Lob
    @Column(nullable = false)
    private String content;

    /** 카테고리 (N:1) — category 테이블의 행을 FK(category_id)로 참조 */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    /** 작성자 닉네임 (목록 표시·작성자 검색용으로 그대로 보관) */
    @Column(nullable = false, length = 50)
    private String writer;

    /** 작성 회원 (N:1) — 수정·삭제 권한 확인에 사용 */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member author;

    @Column(nullable = false)
    private int viewCount = 0;

    /**
     * 여행 글의 장소 목록 (1:N) — 지도 연동 카테고리의 글에서만 채워짐
     *  - cascade ALL     : 글을 저장/삭제하면 장소도 함께 저장/삭제
     *  - orphanRemoval   : 목록에서 빠진 장소는 DB 에서도 삭제
     *  - @BatchSize      : 목록 화면에서 글 10개의 장소를 IN 쿼리 한 번으로 조회 (N+1 방지)
     */
    @OneToMany(mappedBy = "post", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("seq ASC")
    @BatchSize(size = 100)
    private List<PostPlace> places = new ArrayList<>();

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    // JPA는 기본 생성자가 필요합니다 (외부에서 함부로 못 쓰게 protected)
    protected Post() {
    }

    public Post(String title, String content, Category category, Member author) {
        this.title = title;
        this.content = content;
        this.category = category;
        this.author = author;
        this.writer = author.getNickname();
    }

    // ===== 비즈니스 메서드 (setter 대신 의미 있는 메서드 사용) =====

    /** 수정: 변경 감지(dirty checking)로 트랜잭션 종료 시 자동 UPDATE */
    public void update(String title, String content, Category category) {
        this.title = title;
        this.content = content;
        this.category = category;
    }

    /** 장소 목록 통째로 교체 (주어진 순서 = 방문 순서) */
    public void replacePlaces(List<Place> newPlaces) {
        places.clear();
        int seq = 1;
        for (Place p : newPlaces) {
            places.add(new PostPlace(this, seq++, p.name(), p.address(), p.latitude(), p.longitude()));
        }
    }

    /** 장소 입력값 (DTO 에 의존하지 않도록 엔티티 쪽에 둔 간단한 값 객체) */
    public record Place(String name, String address, double latitude, double longitude) {
    }

    public void increaseViewCount() {
        this.viewCount++;
    }

    /** 작성자 본인인지 확인 */
    public boolean isWrittenBy(Long memberId) {
        return author.getId().equals(memberId);
    }

    // ===== getter =====
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public Category getCategory() { return category; }
    public String getWriter() { return writer; }
    public Member getAuthor() { return author; }
    public int getViewCount() { return viewCount; }
    public List<PostPlace> getPlaces() { return places; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
