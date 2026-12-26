package com.example.board;

import com.example.board.dto.PlaceSearchResult;
import com.example.board.service.PlaceSearchService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 장소 검색 (네이버 지역 검색 API 프록시)
 *  - 테스트 환경에는 키가 없으므로 API 는 503
 *  - 네이버 응답 변환은 가짜 서버(MockRestServiceServer)로 확인
 */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class PlaceSearchTest {

    @Autowired
    MockMvc mvc;

    private MockHttpSession user1() throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"user1\",\"password\":\"bd-sample-7Kq2x9\"}"))
                .andReturn().getRequest().getSession(false);
    }

    @Test
    void 로그인해야_검색할_수_있고_키가_없으면_503() throws Exception {
        mvc.perform(get("/api/places/search").param("query", "경복궁")).andExpect(status().isUnauthorized());
        MockHttpSession session = user1();
        mvc.perform(get("/api/places/search").param("query", "경복궁").session(session))
                .andExpect(status().isServiceUnavailable());
        mvc.perform(get("/api/places/search").param("query", " ").session(session))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 네이버_응답을_장소로_변환() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        PlaceSearchService service = new PlaceSearchService(builder, "id", "secret");

        server.expect(requestTo("https://openapi.naver.com/v1/search/local.json?query=%EA%B2%BD%EB%B3%B5%EA%B6%81%20%26%20%EA%B4%91%ED%99%94%EB%AC%B8&display=5"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-Naver-Client-Id", "id"))
                .andExpect(header("X-Naver-Client-Secret", "secret"))
                .andRespond(withSuccess("""
                        {"items":[
                          {"title":"<b>경복궁</b> &amp; 정원","category":"여행,명소>궁궐","address":"서울특별시 종로구 세종로 1-1",
                           "roadAddress":"서울특별시 종로구 사직로 161","mapx":"1269767818","mapy":"375797540"},
                          {"title":"좌표없음","address":"어딘가","roadAddress":"","mapx":"","mapy":""}
                        ]}""", MediaType.APPLICATION_JSON));

        List<PlaceSearchResult> results = service.search("경복궁 & 광화문");
        server.verify();

        assertThat(results).hasSize(1); // 좌표 없는 항목은 제외
        PlaceSearchResult r = results.get(0);
        assertThat(r.name()).isEqualTo("경복궁 & 정원");               // <b> 제거 + &amp; 해제
        assertThat(r.address()).isEqualTo("서울특별시 종로구 사직로 161"); // 도로명 주소 우선
        assertThat(r.latitude()).isEqualTo(37.579754);
        assertThat(r.longitude()).isEqualTo(126.976782);
    }

    @Test
    void 네이버_오류는_502() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        PlaceSearchService service = new PlaceSearchService(builder, "id", "wrong");
        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://openapi.naver.com/v1/search/local.json")))
                .andRespond(withStatus(org.springframework.http.HttpStatus.UNAUTHORIZED)
                        .body("{\"errorMessage\":\"Authentication failed\"}"));
        assertThatThrownBy(() -> service.search("경복궁"))
                .hasMessageContaining("네이버 장소 검색에 실패했습니다. (401)");
    }
}
