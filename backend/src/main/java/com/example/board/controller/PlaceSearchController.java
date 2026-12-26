package com.example.board.controller;

import com.example.board.dto.PlaceSearchResult;
import com.example.board.exception.BadRequestException;
import com.example.board.service.PlaceSearchService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GET /api/places/search?query=경복궁   장소 검색 (로그인 필요 — 검색 API 호출 한도 보호)
 *
 * 네이버 지역 검색 API 를 대신 호출합니다. 키가 없으면 503.
 */
@RestController
@RequestMapping("/api/places")
public class PlaceSearchController {

    private final PlaceSearchService placeSearchService;

    public PlaceSearchController(PlaceSearchService placeSearchService) {
        this.placeSearchService = placeSearchService;
    }

    @GetMapping("/search")
    public List<PlaceSearchResult> search(@RequestParam(defaultValue = "") String query) {
        String q = query.trim();
        if (q.isEmpty()) throw new BadRequestException("검색어를 입력하세요.");
        if (q.length() > 50) throw new BadRequestException("검색어는 50자 이하로 입력하세요.");
        return placeSearchService.search(q);
    }
}
