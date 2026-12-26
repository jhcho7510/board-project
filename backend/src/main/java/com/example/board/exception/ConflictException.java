package com.example.board.exception;

/** 현재 상태와 충돌하는 요청 (예: 이름 중복, 글이 있는 카테고리 삭제) → 409 Conflict */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
