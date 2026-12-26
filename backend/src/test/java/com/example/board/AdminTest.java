package com.example.board;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 관리자 기능 테스트
 *  - 관리자 계정(admin)은 DataInitializer 가 만듦
 *  - 샘플 카테고리 id: 1 여행, 2 취미, 3 일상 / 글 id=1 은 user2(김철수) 작성
 */
@SpringBootTest
@ActiveProfiles("test") // 메모리 DB 사용 (src/test/resources/application-test.yml)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AdminTest {

    @Autowired
    MockMvc mvc;

    private MockHttpSession login(String username, String password) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }

    private MockHttpSession admin() throws Exception {
        return login("admin", "bd-admin-4Rt8w2");
    }

    @Test
    void 로그인_응답에_권한이_포함된다() throws Exception {
        mvc.perform(get("/api/auth/me").session(admin()))
                .andExpect(jsonPath("$.role").value("ADMIN"));
        mvc.perform(get("/api/auth/me").session(login("user1", "bd-sample-7Kq2x9")))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void 관리자_API는_관리자만() throws Exception {
        mvc.perform(get("/api/admin/categories")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/categories").session(login("user1", "bd-sample-7Kq2x9")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/categories").session(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("여행"))
                .andExpect(jsonPath("$[0].postCount").value(18));
    }

    @Test
    void 카테고리_추가_수정_삭제() throws Exception {
        MockHttpSession admin = admin();

        // 추가 (순서 생략 → 맨 뒤 4)
        mvc.perform(post("/api/admin/categories").session(admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"맛집\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sortOrder").value(4))
                .andExpect(jsonPath("$.postCount").value(0));

        // 중복 이름 → 409
        mvc.perform(post("/api/admin/categories").session(admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"여행\"}"))
                .andExpect(status().isConflict());

        // 이름 변경: 기존 글은 FK 로 연결돼 새 이름으로 조회됨
        mvc.perform(put("/api/admin/categories/1").session(admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"국내여행\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("국내여행"))
                .andExpect(jsonPath("$.sortOrder").value(1));
        mvc.perform(get("/api/posts").param("category", "국내여행"))
                .andExpect(jsonPath("$.totalElements").value(18));

        // 글이 있는 카테고리 삭제 → 409
        mvc.perform(delete("/api/admin/categories/1").session(admin))
                .andExpect(status().isConflict());

        // 글이 없는 카테고리(맛집, id=4) 삭제 → 204, 공개 목록에서도 사라짐
        mvc.perform(delete("/api/admin/categories/4").session(admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/categories")).andExpect(jsonPath("$.length()").value(3));

        // 없는 카테고리 → 404
        mvc.perform(delete("/api/admin/categories/999").session(admin)).andExpect(status().isNotFound());
    }

    @Test
    void 카테고리_순서_변경() throws Exception {
        MockHttpSession admin = admin();
        mvc.perform(put("/api/admin/categories/order").session(admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ids\":[3,1,2]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("일상"))
                .andExpect(jsonPath("$[0].sortOrder").value(1));
        mvc.perform(get("/api/categories"))
                .andExpect(jsonPath("$[0].name").value("일상"))
                .andExpect(jsonPath("$[1].name").value("여행"))
                .andExpect(jsonPath("$[2].name").value("취미"));

        // 일부만 보내면 400
        mvc.perform(put("/api/admin/categories/order").session(admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ids\":[1,2]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 관리자는_모든_글의_owner() throws Exception {
        String json = "{\"title\":\"관리자 수정\",\"content\":\"내용\",\"category\":\"일상\"}";
        // 일반 회원(user1)은 남의 글(id=1, user2 작성) 수정 불가
        mvc.perform(put("/api/posts/1").session(login("user1", "bd-sample-7Kq2x9"))
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isForbidden());

        // 관리자는 수정 가능 — 작성자는 원래 작성자 그대로
        MockHttpSession admin = admin();
        mvc.perform(put("/api/posts/1").session(admin)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("관리자 수정"))
                .andExpect(jsonPath("$.writer").value("김철수"));

        mvc.perform(delete("/api/posts/1").session(admin)).andExpect(status().isNoContent());
    }
}
