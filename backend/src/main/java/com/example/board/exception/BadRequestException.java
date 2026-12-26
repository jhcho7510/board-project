package com.example.board.exception;

/** 요청 값이 올바르지 않음 (예: 없는 카테고리) → 400 Bad Request */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
