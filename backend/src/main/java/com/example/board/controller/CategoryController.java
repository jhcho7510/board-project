package com.example.board.controller;

import com.example.board.dto.CategoryResponse;
import com.example.board.service.CategoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GET /api/categories   카테고리 목록 (메뉴 순서) — 누구나 조회 가능
 *
 * 프론트엔드는 이 목록으로 상단 메뉴와 글쓰기 선택지를 그립니다.
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<CategoryResponse> list() {
        return categoryService.menu();
    }
}
