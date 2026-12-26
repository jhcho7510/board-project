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
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 로그인 기능 통합 테스트
 * 샘플 계정(user1~user4 / bd-sample-7Kq2x9)은 DataInitializer 가 만들어 둡니다.
 */
@SpringBootTest
@ActiveProfiles("test") // 메모리 DB 사용 (src/test/resources/application-test.yml)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AuthFlowTest {

    @Autowired
    MockMvc mvc;

    private static final String POST_JSON = "{\"title\":\"테스트 제목\",\"content\":\"테스트 내용\"}";

    /** 로그인 후 세션을 돌려줌 (브라우저의 JSESSIONID 쿠키 역할) */
    private MockHttpSession login(String username, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void 비로그인은_목록조회만_가능하고_글쓰기는_401() throws Exception {
        mvc.perform(get("/api/posts")).andExpect(status().isOk());
        mvc.perform(get("/api/posts/1")).andExpect(status().isOk());
        mvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON).content(POST_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("로그인이 필요합니다."));
        mvc.perform(get("/api/auth/me")).andExpect(status().isNoContent());
    }

    @Test
    void 회원가입_로그인_글쓰기_로그아웃() throws Exception {
        mvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"newbie\",\"password\":\"secret1234\",\"nickname\":\"새내기\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nickname").value("새내기"))
                .andExpect(jsonPath("$.password").doesNotExist());

        MockHttpSession session = login("newbie", "secret1234");

        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("newbie"));

        // 작성자는 요청 본문이 아니라 로그인 정보에서 결정됨
        mvc.perform(post("/api/posts").session(session)
                        .contentType(MediaType.APPLICATION_JSON).content(POST_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.writer").value("새내기"));

        mvc.perform(post("/api/auth/logout").session(session)).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isNoContent());
    }

    @Test
    void 중복_아이디는_409() throws Exception {
        mvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"user1\",\"password\":\"secret1234\",\"nickname\":\"다른이름\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("이미 사용 중인 아이디입니다."));
    }

    @Test
    void 비밀번호가_틀리면_401() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"user1\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("아이디 또는 비밀번호가 올바르지 않습니다."));
    }

    @Test
    void 남의_글은_수정_삭제할_수_없다() throws Exception {
        // 샘플 데이터: 글 id=1 은 i=1 → members[1] = user2(김철수) 작성
        MockHttpSession user1 = login("user1", "bd-sample-7Kq2x9");
        mvc.perform(put("/api/posts/1").session(user1)
                        .contentType(MediaType.APPLICATION_JSON).content(POST_JSON))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/posts/1").session(user1))
                .andExpect(status().isForbidden());

        MockHttpSession user2 = login("user2", "bd-sample-7Kq2x9");
        mvc.perform(put("/api/posts/1").session(user2)
                        .contentType(MediaType.APPLICATION_JSON).content(POST_JSON))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/posts/1").session(user2))
                .andExpect(status().isNoContent());
    }
}
