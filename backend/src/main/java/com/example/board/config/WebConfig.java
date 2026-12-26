package com.example.board.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS 설정
 * React 프론트엔드에서 스프링으로 직접 호출할 때 필요합니다.
 * (frontend/vite.config.js 의 proxy를 쓰면 없어도 동작하지만, 학습용으로 둡니다)
 * 허용 주소는 프로필별 설정 app.cors.allowed-origins 에서 읽습니다. (local: 5173/5174)
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String[] allowedOrigins;

    public WebConfig(@Value("${app.cors.allowed-origins:}") String[] allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                // 목록에 없는 주소에서 POST/PUT/DELETE 를 보내면 "Invalid CORS request" 403 이 납니다.
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowCredentials(true); // 세션 쿠키(JSESSIONID) 전송 허용
    }
}
