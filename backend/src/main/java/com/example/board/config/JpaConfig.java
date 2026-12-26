package com.example.board.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * JPA 전용 설정 (mybatis 프로필에서는 JPA 를 끄므로 이 설정도 꺼짐)
 * 작성일/수정일 자동 기록 (@CreatedDate, @LastModifiedDate)
 */
@Configuration
@Profile("!mybatis")
@EnableJpaAuditing
public class JpaConfig {
}
