package com.example.board;

import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

/**
 * TravelPlaceTest 의 테스트를 MyBatis 구현으로 똑같이 실행 (상속으로 @Test 메서드를 그대로 물려받음)
 * DB 이름을 따로 써서 JPA 테스트의 메모리 DB 와 섞이지 않게 합니다.
 * (DB_CLOSE_DELAY 없음 → 테스트마다 컨텍스트가 닫히면 DB 도 사라져 매번 새로 시작)
 */
@ActiveProfiles({"test", "mybatis"})
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:mybatis_test")
class MyBatisTravelPlaceTest extends TravelPlaceTest {
}
