package com.example.board.controller;

import com.example.board.dto.AdminCategoryResponse;
import com.example.board.dto.CategoryOrderRequest;
import com.example.board.dto.CategoryRequest;
import com.example.board.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 카테고리 관리 API — 관리자 전용 (/api/admin/** 는 SecurityConfig 에서 ROLE_ADMIN 만 허용)
 *
 * GET    /api/admin/categories          목록 (순서·글 수 포함)
 * POST   /api/admin/categories          추가   { name, sortOrder? }
 * PUT    /api/admin/categories/{id}     수정   { name, sortOrder? }
 * DELETE /api/admin/categories/{id}     삭제   (글이 있으면 409)
 * PUT    /api/admin/categories/order    순서 일괄 변경 { ids: [...] }
 */
@RestController
@RequestMapping("/api/admin/categories")
public class AdminCategoryController {

    private final CategoryService categoryService;

    public AdminCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<AdminCategoryResponse> list() {
        return categoryService.list();
    }

    @PostMapping
    public ResponseEntity<AdminCategoryResponse> create(@Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.create(request));
    }

    // "/order" 는 "/{id}" 보다 구체적인 경로라 먼저 매칭됩니다.
    @PutMapping("/order")
    public List<AdminCategoryResponse> reorder(@Valid @RequestBody CategoryOrderRequest request) {
        return categoryService.reorder(request.ids());
    }

    @PutMapping("/{id}")
    public AdminCategoryResponse update(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return categoryService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
