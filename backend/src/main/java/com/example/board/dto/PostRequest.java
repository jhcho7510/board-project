package com.example.board.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 등록/수정 요청 DTO (클라이언트 → 서버)
 * 엔티티를 직접 받지 않고 DTO로 받는 것이 안전합니다.
 * 작성자는 클라이언트가 보내지 않고, 서버가 로그인 정보에서 정합니다 (위조 방지).
 */
public record PostRequest(
        @NotBlank(message = "제목을 입력하세요.")
        @Size(max = 200, message = "제목은 200자 이하로 입력하세요.")
        String title,

        @NotBlank(message = "내용을 입력하세요.")
        String content,

        /** 카테고리 이름 (예: "여행"). DB 에 있는 값인지는 PostService 가 확인. 비어 있으면 "일상" */
        String category,

        /**
         * 장소 목록 (지도 연동 카테고리에서만 저장, 순서 = 방문 순서)
         *  - null : 장소를 건드리지 않음 (일반 글쓰기 폼은 이 값을 보내지 않음)
         *  - []   : 장소 모두 삭제
         */
        @Size(max = 20, message = "장소는 20개까지 등록할 수 있습니다.")
        List<@Valid PlaceRequest> places
) {
    /** 장소 없이 만드는 편의 생성자 (기존 코드·테스트 호환) */
    public PostRequest(String title, String content, String category) {
        this(title, content, category, null);
    }

}
