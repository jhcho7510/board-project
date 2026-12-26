package com.example.board.entity;

import jakarta.persistence.*;

/**
 * 카테고리 엔티티 = DB의 category 테이블
 *
 * 카테고리를 코드에 고정하지 않고 DB에서 관리합니다.
 * 행을 추가/수정하면 서버 재배포 없이 상단 메뉴와 글쓰기 선택지에 바로 반영됩니다.
 *   예) INSERT INTO category (name, sort_order) VALUES ('맛집', 4);
 */
@Entity
@Table(name = "category")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 화면에 표시되는 이름 = API 에서 주고받는 값 (중복 불가) */
    @Column(nullable = false, unique = true, length = 20)
    private String name;

    /** 메뉴 표시 순서 (작을수록 앞) */
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    /**
     * 지도 연동 여부 — true 면 글쓰기가 "지도 글쓰기" 화면(장소 검색·마커)으로 바뀜 (예: 여행)
     * null 허용: 이 칸이 생기기 전부터 있던 행은 null → 서버 시작 시 DataInitializer 가 한 번 채워 줌
     */
    @Column(name = "map_enabled")
    private Boolean mapEnabled;

    protected Category() {
    }

    public Category(String name, int sortOrder) {
        this(name, sortOrder, false);
    }

    public Category(String name, int sortOrder, boolean mapEnabled) {
        this.name = name;
        this.sortOrder = sortOrder;
        this.mapEnabled = mapEnabled;
    }

    /** 이름·순서·지도 연동 변경 (관리자 화면). 변경 감지로 트랜잭션 종료 시 UPDATE */
    public void update(String name, int sortOrder, boolean mapEnabled) {
        this.name = name;
        this.sortOrder = sortOrder;
        this.mapEnabled = mapEnabled;
    }

    public void changeMapEnabled(boolean mapEnabled) {
        this.mapEnabled = mapEnabled;
    }

    public void changeSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public int getSortOrder() { return sortOrder; }
    public boolean isMapEnabled() { return Boolean.TRUE.equals(mapEnabled); }
    /** 아직 한 번도 정해지지 않았는지 (기존 DB 마이그레이션용) */
    public boolean isMapEnabledUnset() { return mapEnabled == null; }
}
