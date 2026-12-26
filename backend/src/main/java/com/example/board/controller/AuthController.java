package com.example.board.controller;

import com.example.board.dto.LoginRequest;
import com.example.board.dto.MemberResponse;
import com.example.board.dto.SignupRequest;
import com.example.board.security.LoginMember;
import com.example.board.service.MemberService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

/**
 * 인증 API
 *
 * POST /api/auth/signup   회원가입
 * POST /api/auth/login    로그인 (성공 시 세션 생성 → JSESSIONID 쿠키 발급)
 * POST /api/auth/logout   로그아웃 (SecurityConfig 에서 처리)
 * GET  /api/auth/me       현재 로그인 사용자 (비로그인 시 204)
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final MemberService memberService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(MemberService memberService,
                          AuthenticationManager authenticationManager,
                          SecurityContextRepository securityContextRepository) {
        this.memberService = memberService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    @PostMapping("/signup")
    public ResponseEntity<MemberResponse> signup(@Valid @RequestBody SignupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(memberService.signup(request));
    }

    @PostMapping("/login")
    public MemberResponse login(@Valid @RequestBody LoginRequest request,
                                HttpServletRequest httpRequest,
                                HttpServletResponse httpResponse) {
        // 1) 아이디/비밀번호 검증 (틀리면 BadCredentialsException → GlobalExceptionHandler 에서 401)
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));

        // 2) 세션 고정 공격 방지: 기존 세션이 있으면 ID 를 새로 발급
        if (httpRequest.getSession(false) != null) {
            httpRequest.changeSessionId();
        }

        // 3) 인증 정보를 SecurityContext 에 담아 세션에 저장 → 이후 요청은 쿠키로 로그인 상태 유지
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        return MemberResponse.from((LoginMember) authentication.getPrincipal());
    }

    @GetMapping("/me")
    public ResponseEntity<MemberResponse> me(@AuthenticationPrincipal LoginMember loginMember) {
        if (loginMember == null) {
            return ResponseEntity.noContent().build(); // 비로그인: 에러가 아니라 "사용자 없음"
        }
        return ResponseEntity.ok(MemberResponse.from(loginMember));
    }
}
