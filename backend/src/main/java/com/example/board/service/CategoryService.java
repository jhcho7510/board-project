package com.example.board.service;

import com.example.board.dto.AdminCategoryResponse;
import com.example.board.dto.CategoryRequest;
import com.example.board.dto.CategoryResponse;

import java.util.List;

/**
 * 카테고리 기능
 *   - 기본          : service/jpa/JpaCategoryService
 *   - mybatis 프로필 : mybatis/service/MyBatisCategoryService
 * 관리 기능(list~reorder)은 관리자 전용 — SecurityConfig 에서 /api/admin/** 를 ROLE_ADMIN 으로 제한
 */
public interface CategoryService {

    /** 상단 메뉴·글쓰기 선택지용 목록 (누구나) */
    List<CategoryResponse> menu();

    /** 관리 화면: 메뉴 순서대로 + 카테고리별 글 수 */
    List<AdminCategoryResponse> list();

    /** 추가: 이름 중복 불가, 순서를 안 주면 맨 뒤 */
    AdminCategoryResponse create(CategoryRequest request);

    /** 이름·순서·지도 연동 변경 */
    AdminCategoryResponse update(Long id, CategoryRequest request);

    /** 삭제: 글이 남아 있으면 거부 */
    void delete(Long id);

    /** 순서 일괄 변경: ids 순서대로 1, 2, 3 ... (전체 카테고리를 빠짐없이 보내야 함) */
    List<AdminCategoryResponse> reorder(List<Long> ids);
}
