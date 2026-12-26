package com.example.board.mybatis.service;

import com.example.board.dto.MemberResponse;
import com.example.board.dto.SignupRequest;
import com.example.board.entity.Role;
import com.example.board.exception.DuplicateMemberException;
import com.example.board.mybatis.domain.MemberVO;
import com.example.board.mybatis.mapper.MemberMapper;
import com.example.board.security.LoginMember;
import com.example.board.service.MemberService;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 회원 기능 — MyBatis 구현 (mybatis 프로필에서만 동작)
 */
@Service
@Profile("mybatis")
@Transactional(readOnly = true)
public class MyBatisMemberService implements MemberService {

    private final MemberMapper memberMapper;
    private final PasswordEncoder passwordEncoder;

    public MyBatisMemberService(MemberMapper memberMapper, PasswordEncoder passwordEncoder) {
        this.memberMapper = memberMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public MemberResponse signup(SignupRequest request) {
        String username = request.username().trim();
        String nickname = request.nickname().trim();

        if (memberMapper.existsByUsername(username)) {
            throw new DuplicateMemberException("이미 사용 중인 아이디입니다.");
        }
        if (memberMapper.existsByNickname(nickname)) {
            throw new DuplicateMemberException("이미 사용 중인 닉네임입니다.");
        }

        MemberVO member = new MemberVO(username, passwordEncoder.encode(request.password()), nickname, Role.USER);
        member.setCreatedAt(LocalDateTime.now());
        memberMapper.insert(member);
        return member.toResponse();
    }

    @Override
    public Optional<LoginMember> findLoginMember(String username) {
        return memberMapper.findByUsername(username).map(MemberVO::toLoginMember);
    }
}
