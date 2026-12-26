package com.example.board.exception;

/** 로그인은 했지만 권한이 없는 요청 (예: 남의 글 수정) → 403 Forbidden */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
