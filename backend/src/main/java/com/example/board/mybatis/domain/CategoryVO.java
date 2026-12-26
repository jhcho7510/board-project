package com.example.board.mybatis.domain;

import com.example.board.dto.AdminCategoryResponse;
import com.example.board.dto.CategoryResponse;

/**
 * category 테이블 한 행 (MyBatis 용 VO)
 *
 * JPA 엔티티(entity/Category)와 달리 어노테이션이 없고, 테이블과의 연결은 mapper/CategoryMapper.xml 의 SQL 이 담당합니다.
 * MyBatis 가 기본 생성자로 만든 뒤 setter 로 값을 채웁니다. (컬럼 sort_order → 필드 sortOrder 자동 변환:
 * application.yml 의 mybatis.configuration.map-underscore-to-camel-case)
 */
public class CategoryVO {

    private Long id;
    private String name;
    private int sortOrder;
    private Boolean mapEnabled;   // null 가능 (칸이 생기기 전부터 있던 행)
    private long postCount;       // 관리 화면용: 이 카테고리의 글 수 (findAllWithPostCount 에서만 채움)

    public CategoryVO() {
    }

    public CategoryVO(String name, int sortOrder, boolean mapEnabled) {
        this.name = name;
        this.sortOrder = sortOrder;
        this.mapEnabled = mapEnabled;
    }

    /** null 이면 false (getMapEnabled 와 이름이 겹치지 않게: MyBatis 는 같은 속성의 getter 가 둘이면 오류) */
    public boolean usesMap() { return Boolean.TRUE.equals(mapEnabled); }

    public CategoryResponse toResponse() {
        return new CategoryResponse(id, name, usesMap());
    }

    public AdminCategoryResponse toAdminResponse() {
        return new AdminCategoryResponse(id, name, sortOrder, usesMap(), postCount);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public Boolean getMapEnabled() { return mapEnabled; }
    public void setMapEnabled(Boolean mapEnabled) { this.mapEnabled = mapEnabled; }
    public long getPostCount() { return postCount; }
    public void setPostCount(long postCount) { this.postCount = postCount; }
}
