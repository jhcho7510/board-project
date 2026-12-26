package com.example.board.dto;

import com.example.board.entity.PostPlace;

/**
 * 장소 응답 (seq = 방문 순서, 지도 마커 번호)
 */
public record PlaceResponse(int seq, String name, String address, double latitude, double longitude) {

    public static PlaceResponse from(PostPlace place) {
        return new PlaceResponse(place.getSeq(), place.getName(), place.getAddress(),
                place.getLatitude(), place.getLongitude());
    }
}
