package com.example.board;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 카테고리 기능 테스트 (카테고리는 DB의 category 테이블에서 관리)
 * 샘플 글 55개: i % 3 → 0:여행, 1:취미, 2:일상  ⇒ 여행 18, 취미 19, 일상 18
 */
@SpringBootTest
@ActiveProfiles("test") // 메모리 DB 사용 (src/test/resources/application-test.yml)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CategoryTest {

    @Autowired
    MockMvc mvc;

    /** JPA·MyBatis 어느 쪽이든 같은 DB 를 쓰므로, 테스트 데이터는 SQL 로 직접 넣음 */
    @Autowired
    JdbcTemplate jdbc;

    @Test
    void 카테고리_목록은_DB에서_메뉴_순서대로() throws Exception {
        mvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].name").value("여행"))
                .andExpect(jsonPath("$[1].name").value("취미"))
                .andExpect(jsonPath("$[2].name").value("일상"));

        // DB에 행을 추가하면 코드 수정 없이 목록에 반영됨 (sort_order 0 → 맨 앞)
        jdbc.update("INSERT INTO category (name, sort_order, map_enabled) VALUES ('맛집', 0, FALSE)");
        mvc.perform(get("/api/categories"))
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].name").value("맛집"));
    }

    @Test
    void 카테고리별_목록() throws Exception {
        mvc.perform(get("/api/posts").param("category", "여행"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(18))
                .andExpect(jsonPath("$.content[*].category", everyItem(is("여행"))));
        mvc.perform(get("/api/posts").param("category", "취미"))
                .andExpect(jsonPath("$.totalElements").value(19));
        mvc.perform(get("/api/posts"))
                .andExpect(jsonPath("$.totalElements").value(55));
        // DB에 없는 카테고리 → 0건
        mvc.perform(get("/api/posts").param("category", "없는분류"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void 카테고리와_검색을_함께() throws Exception {
        // "리액트" 주제 글: i % 5 == 1 → 11개, 그중 여행(i % 3 == 0): i = 6, 21, 36, 51 → 4개
        mvc.perform(get("/api/posts")
                        .param("category", "여행")
                        .param("searchType", "title")
                        .param("keyword", "리액트"))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.content[*].category", everyItem(is("여행"))));
    }

    @Test
    void 글쓰기_카테고리_지정과_기본값_검증() throws Exception {
        MockHttpSession session = (MockHttpSession) mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"user1\",\"password\":\"bd-sample-7Kq2x9\"}"))
                .andReturn().getRequest().getSession(false);

        mvc.perform(post("/api/posts").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"제주\",\"content\":\"여행 후기\",\"category\":\"여행\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("여행"));

        // category 생략 → 일상
        mvc.perform(post("/api/posts").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"오늘\",\"content\":\"내용\"}"))
                .andExpect(jsonPath("$.category").value("일상"));

        // DB에 없는 카테고리 → 400
        mvc.perform(post("/api/posts").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"t\",\"content\":\"c\",\"category\":\"음식\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("존재하지 않는 카테고리입니다: 음식"));

        // DB에 카테고리를 추가하면 바로 글쓰기에 사용 가능
        jdbc.update("INSERT INTO category (name, sort_order, map_enabled) VALUES ('음식', 4, FALSE)");
        mvc.perform(post("/api/posts").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"t\",\"content\":\"c\",\"category\":\"음식\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("음식"));
    }
}
