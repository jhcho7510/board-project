package com.example.board.config;

import com.example.board.entity.Role;
import com.example.board.mybatis.domain.CategoryVO;
import com.example.board.mybatis.domain.MemberVO;
import com.example.board.mybatis.domain.PostVO;
import com.example.board.mybatis.mapper.CategoryMapper;
import com.example.board.mybatis.mapper.MemberMapper;
import com.example.board.mybatis.mapper.PostMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static com.example.board.config.SampleData.*;

/**
 * 초기 데이터 — MyBatis 버전 (mybatis 프로필에서만 실행). 동작은 JPA 버전 DataInitializer 와 같습니다.
 * 테이블은 이 클래스보다 먼저 db/mybatis/schema.sql 로 만들어집니다.
 */
@Component
@Profile("mybatis")
public class MyBatisDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(MyBatisDataInitializer.class);

    private final CategoryMapper categoryMapper;
    private final MemberMapper memberMapper;
    private final PostMapper postMapper;
    private final PasswordEncoder passwordEncoder;
    private final boolean sampleData;
    private final String adminPassword;

    public MyBatisDataInitializer(CategoryMapper categoryMapper, MemberMapper memberMapper, PostMapper postMapper,
                                  PasswordEncoder passwordEncoder,
                                  @Value("${app.seed.sample-data:false}") boolean sampleData,
                                  @Value("${app.admin.password:}") String adminPassword) {
        this.categoryMapper = categoryMapper;
        this.memberMapper = memberMapper;
        this.postMapper = postMapper;
        this.passwordEncoder = passwordEncoder;
        this.sampleData = sampleData;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        log.info("데이터 접근 방식: MyBatis");
        if (categoryMapper.count() == 0) {
            CATEGORIES.forEach(c -> categoryMapper.insert(new CategoryVO(c.name(), c.sortOrder(), c.mapEnabled())));
        }
        categoryMapper.fillMapEnabled(TRAVEL_CATEGORY);   // 예전 DB 의 NULL 만 채움 (UPDATE 한 번)
        List<CategoryVO> categories = categoryMapper.findAllOrdered();

        createAdminIfMissing();

        if (!sampleData || postMapper.countAll() > 0) return;

        LocalDateTime now = LocalDateTime.now();
        String encoded = passwordEncoder.encode(MEMBER_PASSWORD);
        List<MemberVO> members = new ArrayList<>();
        for (int i = 0; i < NICKNAMES.size(); i++) {
            MemberVO m = new MemberVO(username(i), encoded, NICKNAMES.get(i), Role.USER);
            m.setCreatedAt(now);
            memberMapper.insert(m);
            members.add(m);
        }

        for (int i = 1; i <= POST_COUNT; i++) {
            MemberVO author = members.get(i % members.size());
            PostVO post = new PostVO();
            post.setTitle(postTitle(i));
            post.setContent(postContent(i));
            post.setCategoryId(categories.get(i % categories.size()).getId());
            post.setWriter(author.getNickname());
            post.setMemberId(author.getId());
            post.setCreatedAt(now);
            post.setUpdatedAt(now);
            postMapper.insert(post);
        }
    }

    private void createAdminIfMissing() {
        if (adminPassword == null || adminPassword.isBlank()) {
            if (!memberMapper.existsByUsername(ADMIN_USERNAME)) {
                log.warn(NO_ADMIN_PASSWORD_WARNING, ADMIN_USERNAME);
            }
            return;
        }
        memberMapper.findByUsername(ADMIN_USERNAME).ifPresentOrElse(
                existing -> {
                    if (existing.getRole() != Role.ADMIN) {
                        log.warn(ADMIN_EXISTS_AS_USER_WARNING, ADMIN_USERNAME, ADMIN_USERNAME);
                    }
                },
                () -> {
                    String nickname = memberMapper.existsByNickname(ADMIN_NICKNAME) ? "admin" : ADMIN_NICKNAME;
                    MemberVO admin = new MemberVO(ADMIN_USERNAME, passwordEncoder.encode(adminPassword),
                            nickname, Role.ADMIN);
                    admin.setCreatedAt(LocalDateTime.now());
                    memberMapper.insert(admin);
                    log.info("관리자 계정 생성: {}", ADMIN_USERNAME); // 비밀번호는 로그에 남기지 않음
                });
    }
}
