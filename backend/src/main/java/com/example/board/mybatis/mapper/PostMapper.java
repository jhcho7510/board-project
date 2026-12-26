package com.example.board.mybatis.mapper;

import com.example.board.mybatis.domain.PlaceVO;
import com.example.board.mybatis.domain.PostVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

/**
 * 게시글 SQL — 메서드 이름과 같은 id 의 SQL 이 resources/mapper/PostMapper.xml 에 있습니다.
 * 구현 클래스는 MyBatis 가 실행 중에 자동으로 만들어 줍니다. (@Mapper)
 *
 * 파라미터가 2개 이상이면 @Param 으로 이름을 붙여야 XML 에서 #{이름} 으로 쓸 수 있습니다.
 */
@Mapper
public interface PostMapper {

    /** 목록: 카테고리·검색 조건(동적 SQL) + LIMIT/OFFSET 페이징 */
    List<PostVO> search(@Param("category") String category,
                        @Param("searchType") String searchType,
                        @Param("keyword") String keyword,
                        @Param("limit") int limit,
                        @Param("offset") long offset);

    /** 목록과 같은 조건의 전체 개수 (전체 페이지 수 계산용) */
    long count(@Param("category") String category,
               @Param("searchType") String searchType,
               @Param("keyword") String keyword);

    /** 여러 글의 장소를 IN 쿼리 한 번으로 (목록 화면 N+1 방지) */
    List<PlaceVO> findPlacesByPostIds(@Param("postIds") List<Long> postIds);

    /** 상세: 글 + 카테고리 이름 + 장소 목록을 JOIN 한 번으로 (resultMap 의 collection) */
    Optional<PostVO> findById(Long id);

    long countAll();

    long countByCategoryId(Long categoryId);

    /** 등록 — 실행 후 DB 가 만든 id 가 post.id 에 채워짐 (useGeneratedKeys) */
    int insert(PostVO post);

    int update(PostVO post);

    /** 조회수 +1 을 DB 에서 바로 계산 (동시에 조회해도 숫자가 빠지지 않음) */
    int increaseViewCount(Long id);

    int deleteById(Long id);

    int insertPlaces(@Param("postId") Long postId, @Param("places") List<PlaceVO> places);

    int deletePlacesByPostId(Long postId);
}
