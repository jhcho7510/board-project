package com.example.board.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

import java.io.IOException;

/**
 * Spring Security 설정 (세션 기반 로그인)
 *
 *  - 목록/상세/카테고리 조회(GET), 회원가입/로그인 : 누구나
 *  - /api/admin/** (카테고리 관리)          : 관리자만 → 일반 회원은 403
 *  - 그 외 /api/** (글 등록·수정·삭제 등)   : 로그인 필요 → 아니면 401
 *  - 로그인 상태는 서버 세션에 저장되고, 브라우저는 JSESSIONID 쿠키(HttpOnly)로 식별됩니다.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // REST API 이므로 기본 로그인 폼·HTTP Basic 팝업은 끔
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                // CSRF: 세션 쿠키에 SameSite=Lax(application.yml)를 걸어 다른 사이트에서의 POST/PUT/DELETE 에
                // 쿠키가 실리지 않게 하고, 학습 편의상 토큰 검사는 끕니다. (운영에서는 CSRF 토큰 사용 권장)
                .csrf(AbstractHttpConfigurer::disable)
                // WebConfig 의 CORS 설정 사용
                .cors(Customizer.withDefaults())
                // H2 콘솔은 iframe 을 쓰므로 같은 출처 iframe 허용
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/signup", "/api/auth/login", "/api/auth/me").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/posts", "/api/posts/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/categories").permitAll()
                        .requestMatchers("/h2-console/**").permitAll()
                        // 관리자 전용 API (카테고리 관리 등) — ROLE_ADMIN 이 아니면 403
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll()
                )

                // 로그인 안 했을 때 401, 권한 없을 때 403 을 JSON 으로 응답 (기본은 HTML/리다이렉트)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, e) ->
                                writeJson(res, HttpServletResponse.SC_UNAUTHORIZED, "로그인이 필요합니다."))
                        .accessDeniedHandler((req, res, e) ->
                                writeJson(res, HttpServletResponse.SC_FORBIDDEN, "권한이 없습니다."))
                )

                // 로그아웃: 세션 무효화 + 쿠키 삭제 후 204
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((req, res, auth) -> res.setStatus(HttpServletResponse.SC_NO_CONTENT))
                );

        return http.build();
    }

    /** 비밀번호 해시 (BCrypt: 같은 비밀번호도 매번 다른 해시 → 레인보우 테이블 공격 방어) */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** AuthController 에서 아이디/비밀번호 검증에 사용 */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /** 인증 결과(SecurityContext)를 HTTP 세션에 저장/조회 */
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    private static void writeJson(HttpServletResponse res, int status, String message) throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}
