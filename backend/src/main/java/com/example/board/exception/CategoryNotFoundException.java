package com.example.board.exception;

/** 없는 카테고리 → 404 */
public class CategoryNotFoundException extends RuntimeException {
    public CategoryNotFoundException(Long id) {
        super("카테고리를 찾을 수 없습니다. id=" + id);
    }
}
