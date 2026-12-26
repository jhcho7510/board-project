package com.example.board.config;

import java.util.List;

/**
 * 서버 시작 시 넣는 기본·샘플 데이터 값 (JPA DataInitializer, MyBatisDataInitializer 가 함께 사용)
 *
 * 관리자 계정: admin / (local) bd-admin-4Rt8w2  (카테고리 관리 + 모든 글 수정·삭제)
 * 테스트 계정 (비밀번호는 모두 bd-sample-7Kq2x9)
 *   ※ password1234 처럼 흔한 비밀번호는 유출 목록에 있어 Chrome 이 로그인할 때마다
 *     "비밀번호를 변경하세요" 경고를 띄우므로 흔하지 않은 값을 사용합니다.
 *   user1 / 홍길동,  user2 / 김철수,  user3 / 이영희,  user4 / 박민수
 */
final class SampleData {

    private SampleData() {
    }

    static final String ADMIN_USERNAME = "admin";
    static final String ADMIN_NICKNAME = "관리자";
    static final String TRAVEL_CATEGORY = "여행";

    /** 기본 카테고리: 이름, 메뉴 순서, 지도 글쓰기 사용 여부 */
    record DefaultCategory(String name, int sortOrder, boolean mapEnabled) {
    }

    static final List<DefaultCategory> CATEGORIES = List.of(
            new DefaultCategory("여행", 1, true),   // 여행은 지도 글쓰기
            new DefaultCategory("취미", 2, false),
            new DefaultCategory("일상", 3, false));

    static final String MEMBER_PASSWORD = "bd-sample-7Kq2x9";
    static final List<String> NICKNAMES = List.of("홍길동", "김철수", "이영희", "박민수");
    static final int POST_COUNT = 55;

    private static final String[] TOPICS = {"스프링부트", "리액트", "JPA", "H2 데이터베이스", "REST API"};

    static String username(int index) {   // index 0부터 → user1, user2 ...
        return "user" + (index + 1);
    }

    static String postTitle(int i) {
        return "[" + TOPICS[i % TOPICS.length] + "] 학습 게시글 " + i;
    }

    static String postContent(int i) {
        return TOPICS[i % TOPICS.length] + "에 대한 " + i + "번째 내용입니다.\n줄바꿈도 확인해 보세요.";
    }

    static final String ADMIN_EXISTS_AS_USER_WARNING =
            "'{}' 아이디가 일반 회원으로 이미 존재해 관리자 계정을 만들지 않았습니다. "
            + "H2 콘솔에서 UPDATE member SET role = 'ADMIN' WHERE username = '{}' 로 권한을 줄 수 있습니다.";
    static final String NO_ADMIN_PASSWORD_WARNING = "ADMIN_PASSWORD 가 설정되지 않아 관리자 계정({})을 만들지 않았습니다.";
}
