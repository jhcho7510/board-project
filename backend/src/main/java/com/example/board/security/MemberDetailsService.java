package com.example.board.security;

import com.example.board.service.MemberService;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * 로그인 시 Spring Security 가 호출: 아이디로 회원을 찾아 UserDetails 로 돌려줍니다.
 * 비밀번호 비교는 Security 가 PasswordEncoder 로 알아서 합니다.
 * 회원 조회는 MemberService(JPA 또는 MyBatis 구현)에 맡깁니다.
 */
@Service
public class MemberDetailsService implements UserDetailsService {

    private final MemberService memberService;

    public MemberDetailsService(MemberService memberService) {
        this.memberService = memberService;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return memberService.findLoginMember(username)
                .orElseThrow(() -> new UsernameNotFoundException(username));
    }
}
