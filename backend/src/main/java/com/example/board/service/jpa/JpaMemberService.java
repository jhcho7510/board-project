package com.example.board.service.jpa;

import com.example.board.dto.MemberResponse;
import com.example.board.dto.SignupRequest;
import com.example.board.entity.Member;
import com.example.board.exception.DuplicateMemberException;
import com.example.board.repository.MemberRepository;
import com.example.board.security.LoginMember;
import com.example.board.service.MemberService;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * 회원 기능 — JPA 구현 (기본). mybatis 프로필이면 MyBatisMemberService 가 대신 동작합니다.
 */
@Service
@Profile("!mybatis")
@Transactional(readOnly = true)
public class JpaMemberService implements MemberService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    public JpaMemberService(MemberRepository memberRepository, PasswordEncoder passwordEncoder) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** 회원가입: 중복 검사 → 비밀번호 해시 → 저장 */
    @Override
    @Transactional
    public MemberResponse signup(SignupRequest request) {
        String username = request.username().trim();
        String nickname = request.nickname().trim();

        if (memberRepository.existsByUsername(username)) {
            throw new DuplicateMemberException("이미 사용 중인 아이디입니다.");
        }
        if (memberRepository.existsByNickname(nickname)) {
            throw new DuplicateMemberException("이미 사용 중인 닉네임입니다.");
        }

        Member member = new Member(username, passwordEncoder.encode(request.password()), nickname);
        return MemberResponse.from(memberRepository.save(member));
    }

    @Override
    public Optional<LoginMember> findLoginMember(String username) {
        return memberRepository.findByUsername(username).map(LoginMember::new);
    }
}
