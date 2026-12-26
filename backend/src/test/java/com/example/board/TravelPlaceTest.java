package com.example.board;

import com.jayway.jsonpath.JsonPath;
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
 * 여행(지도 연동) 글의 장소 저장 테스트
 *  - 샘플 카테고리: 1 여행(지도 사용), 2 취미, 3 일상
 */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class TravelPlaceTest {

    @Autowired
    MockMvc mvc;

    private static final String TWO_PLACES = """
            [{"name":"경복궁","address":"서울 종로구 사직로 161","latitude":37.5797,"longitude":126.9770},
             {"name":"남산서울타워","latitude":37.5512,"longitude":126.9882}]""";

    private MockHttpSession login(String username, String password) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }

    private MockHttpSession user1() throws Exception {
        return login("user1", "bd-sample-7Kq2x9");
    }

    private long createTravelPost(MockHttpSession session) throws Exception {
        String body = mvc.perform(post("/api/posts").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"서울 여행\",\"content\":\"코스\",\"category\":\"여행\",\"places\":" + TWO_PLACES + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    @Test
    void 카테고리_목록에_지도_사용_여부() throws Exception {
        mvc.perform(get("/api/categories"))
                .andExpect(jsonPath("$[0].name").value("여행"))
                .andExpect(jsonPath("$[0].mapEnabled").value(true))
                .andExpect(jsonPath("$[1].mapEnabled").value(false))
                .andExpect(jsonPath("$[2].mapEnabled").value(false));
    }

    @Test
    void 여행_글은_장소를_순서대로_저장() throws Exception {
        long id = createTravelPost(user1());

        mvc.perform(get("/api/posts/" + id))
                .andExpect(jsonPath("$.places.length()").value(2))
                .andExpect(jsonPath("$.places[0].seq").value(1))
                .andExpect(jsonPath("$.places[0].name").value("경복궁"))
                .andExpect(jsonPath("$.places[0].latitude").value(37.5797))
                .andExpect(jsonPath("$.places[1].seq").value(2))
                .andExpect(jsonPath("$.places[1].address").doesNotExist()); // 비어 있으면 null

        // 목록에도 장소가 포함됨 (최신 글이 맨 앞)
        mvc.perform(get("/api/posts").param("category", "여행"))
                .andExpect(jsonPath("$.content[0].id").value(id))
                .andExpect(jsonPath("$.content[0].places.length()").value(2))
                .andExpect(jsonPath("$.content[1].places.length()").value(0));
    }

    @Test
    void 수정_규칙() throws Exception {
        MockHttpSession session = user1();
        long id = createTravelPost(session);

        // places 를 보내면 통째로 교체 (순서 뒤집기 + 1개로 줄이기)
        mvc.perform(put("/api/posts/" + id).session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"t\",\"content\":\"c\",\"category\":\"여행\",\"places\":"
                                + "[{\"name\":\"남산서울타워\",\"latitude\":37.5512,\"longitude\":126.9882}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.places.length()").value(1))
                .andExpect(jsonPath("$.places[0].name").value("남산서울타워"));

        // places 를 안 보내면(일반 글쓰기 폼) 기존 장소 유지
        mvc.perform(put("/api/posts/" + id).session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"t2\",\"content\":\"c\",\"category\":\"여행\"}"))
                .andExpect(jsonPath("$.places.length()").value(1));

        // 지도 없는 카테고리로 옮기면 장소 삭제
        mvc.perform(put("/api/posts/" + id).session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"t3\",\"content\":\"c\",\"category\":\"일상\",\"places\":" + TWO_PLACES + "}"))
                .andExpect(jsonPath("$.category").value("일상"))
                .andExpect(jsonPath("$.places.length()").value(0));

        // 글 삭제 시 장소도 함께 삭제 (cascade) → 오류 없이 204
        mvc.perform(delete("/api/posts/" + id).session(session)).andExpect(status().isNoContent());
    }

    @Test
    void 장소_검증() throws Exception {
        MockHttpSession session = user1();
        // 위도 범위 초과
        mvc.perform(post("/api/posts").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"t\",\"content\":\"c\",\"category\":\"여행\",\"places\":"
                                + "[{\"name\":\"이상한곳\",\"latitude\":91,\"longitude\":0}]}"))
                .andExpect(status().isBadRequest());
        // 이름 없음
        mvc.perform(post("/api/posts").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"t\",\"content\":\"c\",\"category\":\"여행\",\"places\":"
                                + "[{\"name\":\" \",\"latitude\":37,\"longitude\":127}]}"))
                .andExpect(status().isBadRequest());
        // 21개 → 400
        StringBuilder many = new StringBuilder("[");
        for (int i = 0; i < 21; i++) {
            if (i > 0) many.append(',');
            many.append("{\"name\":\"p").append(i).append("\",\"latitude\":37,\"longitude\":127}");
        }
        many.append(']');
        mvc.perform(post("/api/posts").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"t\",\"content\":\"c\",\"category\":\"여행\",\"places\":" + many + "}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 관리자는_카테고리의_지도_사용을_켜고_끈다() throws Exception {
        MockHttpSession admin = login("admin", "bd-admin-4Rt8w2");
        // 취미(2)에 지도 켜기
        mvc.perform(put("/api/admin/categories/2").session(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"취미\",\"mapEnabled\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mapEnabled").value(true));
        // mapEnabled 생략 → 기존 값 유지
        mvc.perform(put("/api/admin/categories/2").session(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"취미생활\"}"))
                .andExpect(jsonPath("$.mapEnabled").value(true));
        // 새 카테고리 기본값 false, 지정하면 그대로
        mvc.perform(post("/api/admin/categories").session(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"해외여행\",\"mapEnabled\":true}"))
                .andExpect(jsonPath("$.mapEnabled").value(true));
        mvc.perform(get("/api/categories"))
                .andExpect(jsonPath("$[1].name").value("취미생활"))
                .andExpect(jsonPath("$[1].mapEnabled").value(true))
                .andExpect(jsonPath("$[3].name").value("해외여행"))
                .andExpect(jsonPath("$[3].mapEnabled").value(true));
    }
}
