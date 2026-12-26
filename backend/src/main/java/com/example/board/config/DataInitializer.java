package com.example.board.config;

import com.example.board.entity.Category;
import com.example.board.entity.Member;
import com.example.board.entity.Post;
import com.example.board.entity.Role;
import com.example.board.repository.CategoryRepository;
import com.example.board.repository.MemberRepository;
import com.example.board.repository.PostRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

import static com.example.board.config.SampleData.*;

/**
 * 초기 데이터 — JPA 버전 (mybatis 프로필이면 MyBatisDataInitializer 가 대신 실행)
 * 넣는 값은 SampleData 참고.
 *
 * 프로필별 동작 (application-{local,dev,prod}.yml)
 *   - 카테고리 3개: 모든 프로필 (비어 있을 때만)
 *   - 샘플 회원·게시글: app.seed.sample-data=true 일 때만 (local, dev)
 *   - 관리자 계정: app.admin.password 가 있을 때만 (local 기본값 bd-admin-4Rt8w2, dev/prod 는 환경변수 ADMIN_PASSWORD)
 *     ※ DB 에 이미 데이터가 있어도(파일 DB) 관리자 계정이 없으면 만들어 줍니다.
 */
@Component
@Profile("!mybatis")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final PostRepository postRepository;
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final CategoryRepository categoryRepository;
    private final boolean sampleData;
    private final String adminPassword;

    public DataInitializer(PostRepository postRepository, MemberRepository memberRepository,
                           PasswordEncoder passwordEncoder, CategoryRepository categoryRepository,
                           @Value("${app.seed.sample-data:false}") boolean sampleData,
                           @Value("${app.admin.password:}") String adminPassword) {
        this.postRepository = postRepository;
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
        this.categoryRepository = categoryRepository;
        this.sampleData = sampleData;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        log.info("데이터 접근 방식: JPA");
        // 카테고리: 이름과 메뉴 순서 (이미 있으면 건너뜀)
        if (categoryRepository.count() == 0) {
            categoryRepository.saveAll(CATEGORIES.stream()
                    .map(c -> new Category(c.name(), c.sortOrder(), c.mapEnabled()))
                    .toList());
        }
        fillMapEnabled();
        List<Category> categories = categoryRepository.findAllByOrderBySortOrderAscIdAsc();

        createAdminIfMissing();

        if (!sampleData || postRepository.count() > 0) return;

        String encoded = passwordEncoder.encode(MEMBER_PASSWORD);
        List<Member> members = new ArrayList<>();
        for (int i = 0; i < NICKNAMES.size(); i++) {
            members.add(new Member(username(i), encoded, NICKNAMES.get(i)));
        }
        memberRepository.saveAll(members);

        List<Post> posts = new ArrayList<>();
        for (int i = 1; i <= POST_COUNT; i++) {
            posts.add(new Post(postTitle(i), postContent(i),
                    categories.get(i % categories.size()),
                    members.get(i % members.size())));
        }
        postRepository.saveAll(posts);
    }

    /**
     * map_enabled 칸이 새로 생긴 기존 DB: 값이 비어 있는(null) 카테고리만 채움 → '여행' 만 지도 사용.
     * 관리자가 한 번 정한 값(true/false)은 건드리지 않으므로 사실상 최초 1회만 동작합니다.
     */
    private void fillMapEnabled() {
        categoryRepository.findAll().stream()
                .filter(Category::isMapEnabledUnset)
                .forEach(c -> {
                    c.changeMapEnabled(TRAVEL_CATEGORY.equals(c.getName()));
                    categoryRepository.save(c);
                });
    }

    /** 관리자 계정이 없으면 생성. 같은 아이디의 일반 회원이 이미 있으면 건드리지 않고 경고만 남김 */
    private void createAdminIfMissing() {
        if (adminPassword == null || adminPassword.isBlank()) {
            if (!memberRepository.existsByUsername(ADMIN_USERNAME)) {
                log.warn(NO_ADMIN_PASSWORD_WARNING, ADMIN_USERNAME);
            }
            return;
        }
        memberRepository.findByUsername(ADMIN_USERNAME).ifPresentOrElse(
                existing -> {
                    if (existing.getRole() != Role.ADMIN) {
                        log.warn(ADMIN_EXISTS_AS_USER_WARNING, ADMIN_USERNAME, ADMIN_USERNAME);
                    }
                },
                () -> {
                    String nickname = memberRepository.existsByNickname(ADMIN_NICKNAME) ? "admin" : ADMIN_NICKNAME;
                    memberRepository.save(new Member(ADMIN_USERNAME, passwordEncoder.encode(adminPassword),
                            nickname, Role.ADMIN));
                    log.info("관리자 계정 생성: {}", ADMIN_USERNAME); // 비밀번호는 로그에 남기지 않음
                });
    }
}
