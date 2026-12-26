package com.example.board.service;

import com.example.board.dto.MemberResponse;
import com.example.board.dto.SignupRequest;
import com.example.board.security.LoginMember;

import java.util.Optional;

/**
 * 회원 기능
 *   - 기본          : service/jpa/JpaMemberService
 *   - mybatis 프로필 : mybatis/service/MyBatisMemberService
 */
public interface MemberService {

    /** 회원가입: 중복 검사 → 비밀번호 해시 → 저장 */
    MemberResponse signup(SignupRequest request);

    /** 로그인할 때 Spring Security(MemberDetailsService)가 아이디로 회원을 찾는 데 사용 */
    Optional<LoginMember> findLoginMember(String username);
}
