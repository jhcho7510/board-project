package com.example.board.mybatis.mapper;

import com.example.board.mybatis.domain.CategoryVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

/**
 * 카테고리 SQL — resources/mapper/CategoryMapper.xml
 */
@Mapper
public interface CategoryMapper {

    /** 메뉴 순서대로 (정렬 순서가 같으면 먼저 만든 것부터) */
    List<CategoryVO> findAllOrdered();

    /** 메뉴 순서대로 + 카테고리별 글 수 (LEFT JOIN + GROUP BY 한 번) */
    List<CategoryVO> findAllWithPostCount();

    Optional<CategoryVO> findById(Long id);

    Optional<CategoryVO> findByName(String name);

    long count();

    int maxSortOrder();

    int insert(CategoryVO category);

    int update(CategoryVO category);

    int updateSortOrder(@Param("id") Long id, @Param("sortOrder") int sortOrder);

    int deleteById(Long id);

    /** map_enabled 가 비어 있는 행만 채움: travelName 이면 true, 아니면 false */
    int fillMapEnabled(String travelName);
}
