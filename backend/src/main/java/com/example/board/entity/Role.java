package com.example.board.entity;

/**
 * 회원 권한
 *  - USER  : 일반 회원 (본인 글만 수정·삭제)
 *  - ADMIN : 관리자 (카테고리 관리 + 모든 글의 owner 로서 수정·삭제 가능)
 *
 * Spring Security 에서는 "ROLE_" 을 붙여 ROLE_USER / ROLE_ADMIN 으로 사용합니다.
 */
public enum Role {
    USER,
    ADMIN
}
