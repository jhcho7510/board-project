package com.example.board.dto;

import com.example.board.entity.Member;
import com.example.board.security.LoginMember;

/**
 * 회원 정보 응답 DTO (비밀번호는 절대 내보내지 않음)
 */
public record MemberResponse(Long id, String username, String nickname, String role) {

    public static MemberResponse from(Member member) {
        return new MemberResponse(member.getId(), member.getUsername(), member.getNickname(),
                member.getRole().name());
    }

    public static MemberResponse from(LoginMember loginMember) {
        return new MemberResponse(loginMember.getId(), loginMember.getUsername(), loginMember.getNickname(),
                loginMember.getRole().name());
    }
}
