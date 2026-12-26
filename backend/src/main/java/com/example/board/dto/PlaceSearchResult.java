package com.example.board.dto;

/**
 * 장소 검색 결과 (여행 글쓰기의 검색창)
 * 프론트는 이 값을 그대로 장소 목록에 추가합니다 (PlaceRequest 와 같은 모양).
 */
public record PlaceSearchResult(String name, String address, String category, double latitude, double longitude) {
}
