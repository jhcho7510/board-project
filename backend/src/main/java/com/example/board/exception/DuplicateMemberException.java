package com.example.board.exception;

/** 아이디/닉네임 중복 → 409 Conflict */
public class DuplicateMemberException extends RuntimeException {
    public DuplicateMemberException(String message) {
        super(message);
    }
}
