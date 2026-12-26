package com.example.board.service;

import com.example.board.dto.PageResponse;
import com.example.board.dto.PostRequest;
import com.example.board.dto.PostResponse;

import java.util.List;

/**
 * 게시글 기능 — 컨트롤러는 이 인터페이스만 알고, 실제 구현은 프로필에 따라 바뀝니다.
 *   - 기본          : service/jpa/JpaPostService        (JPA, 엔티티 + 변경 감지)
 *   - mybatis 프로필 : mybatis/service/MyBatisPostService (MyBatis, SQL 을 XML 에 직접 작성)
 */
public interface PostService {

    /** 검색 종류 (그 외 값은 all 로 처리) */
    List<String> SEARCH_TYPES = List.of("all", "title", "content", "writer");

    /** 글쓰기에서 카테고리를 고르지 않았을 때 쓸 카테고리 이름 (DB 에 없으면 메뉴 첫 번째) */
    String DEFAULT_CATEGORY = "일상";

    /**
     * 목록 조회 + 카테고리 + 검색 + 페이징
     *
     * @param page       0부터 시작
     * @param size       한 페이지 글 수
     * @param category   카테고리 이름 (비어 있으면 전체. DB 에 없는 이름이면 결과 0건)
     * @param searchType title | content | writer | all
     * @param keyword    검색어 (비어 있으면 검색 안 함)
     */
    PageResponse<PostResponse> getPosts(int page, int size, String category, String searchType, String keyword);

    /** 상세 조회 (조회수 1 증가) */
    PostResponse getPost(Long id);

    /** 등록: 작성자 = 로그인한 회원 */
    PostResponse create(PostRequest request, Long memberId);

    /** 수정 - 작성자 본인 또는 관리자 */
    PostResponse update(Long id, PostRequest request, Long memberId, boolean admin);

    /** 삭제 - 작성자 본인 또는 관리자 */
    void delete(Long id, Long memberId, boolean admin);

    // ===== 두 구현이 같이 쓰는 입력값 정리 =====

    /** 빈 값 → null (쿼리에서 "조건 없음") */
    static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    /** 허용되지 않은 검색 종류 → all (List.of 는 contains(null) 에서 NPE 가 나므로 null 먼저 확인) */
    static String normalizeSearchType(String searchType) {
        return (searchType != null && SEARCH_TYPES.contains(searchType)) ? searchType : "all";
    }
}
