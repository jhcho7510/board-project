package com.example.board.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 여행 글의 장소 하나 (지도에서 고른 위치)
 */
public record PlaceRequest(
        @NotBlank(message = "장소 이름을 입력하세요.")
        @Size(max = 100, message = "장소 이름은 100자 이하로 입력하세요.")
        String name,

        @Size(max = 255, message = "주소는 255자 이하로 입력하세요.")
        String address,

        @NotNull(message = "위도가 없습니다.")
        @DecimalMin(value = "-90", message = "위도는 -90 ~ 90 사이여야 합니다.")
        @DecimalMax(value = "90", message = "위도는 -90 ~ 90 사이여야 합니다.")
        Double latitude,

        @NotNull(message = "경도가 없습니다.")
        @DecimalMin(value = "-180", message = "경도는 -180 ~ 180 사이여야 합니다.")
        @DecimalMax(value = "180", message = "경도는 -180 ~ 180 사이여야 합니다.")
        Double longitude
) {
}
