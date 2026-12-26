package com.example.board.repository;

import com.example.board.entity.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * JpaRepository 를 상속하면 save, findById, findAll, delete 등이 자동 제공됩니다.
 * 메서드 이름 규칙(쿼리 메서드)만으로 검색 쿼리도 만들 수 있습니다.
 */
public interface PostRepository extends JpaRepository<Post, Long> {

    /** 카테고리에 속한 글 수 (category.id 기준) — 카테고리 삭제 가능 여부 확인용 */
    long countByCategory_Id(Long categoryId);

    /** 카테고리별 글 수 한 번에: [카테고리 id, 글 수] 목록 — 관리 화면 표시용 */
    @Query("SELECT p.category.id, COUNT(p) FROM Post p GROUP BY p.category.id")
    List<Object[]> countGroupByCategory();

    /**
     * 카테고리 필터 + 검색 + 페이징을 한 번에 처리하는 JPQL
     *
     * 조건을 "값이 없으면(NULL) 통과" 형태로 써서, 파라미터 조합마다 메서드를 따로 만들지 않아도 됩니다.
     *  - category   : 카테고리 이름. null 이면 전체, 아니면 해당 카테고리만 (p.category.name → category 테이블 JOIN)
     *  - keyword    : null 이면 검색 안 함
     *  - searchType : all | title | content | writer (all 이면 세 필드 중 하나라도 포함)
     */
    @Query("""
            SELECT p FROM Post p
            WHERE (:category IS NULL OR p.category.name = :category)
              AND (:keyword IS NULL
                   OR (:searchType IN ('all', 'title')   AND p.title   LIKE CONCAT('%', :keyword, '%'))
                   OR (:searchType IN ('all', 'content') AND p.content LIKE CONCAT('%', :keyword, '%'))
                   OR (:searchType IN ('all', 'writer')  AND p.writer  LIKE CONCAT('%', :keyword, '%')))
            """)
    Page<Post> search(@Param("category") String category,
                      @Param("searchType") String searchType,
                      @Param("keyword") String keyword,
                      Pageable pageable);
}
