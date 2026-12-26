package com.example.board.controller;

import com.example.board.dto.PageResponse;
import com.example.board.dto.PostRequest;
import com.example.board.dto.PostResponse;
import com.example.board.security.LoginMember;
import com.example.board.service.PostService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * REST API
 *
 * GET    /api/posts?page=0&size=10&category=여행&searchType=title&keyword=스프링   목록(카테고리/페이징/검색)
 * GET    /api/posts/{id}                                         상세
 * POST   /api/posts                                              등록 (로그인)
 * PUT    /api/posts/{id}                                         수정 (작성자 본인 또는 관리자)
 * DELETE /api/posts/{id}                                         삭제 (작성자 본인 또는 관리자)
 *
 * @AuthenticationPrincipal : 세션에 저장된 로그인 사용자(LoginMember)를 주입받습니다.
 * SecurityConfig 에서 이 API들은 로그인 필수이므로 loginMember 는 null 이 아닙니다.
 */
@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @GetMapping
    public PageResponse<PostResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "all") String searchType,
            @RequestParam(required = false) String keyword) {
        // 잘못된 값 방어
        page = Math.max(page, 0);
        size = Math.min(Math.max(size, 1), 100);
        return postService.getPosts(page, size, category, searchType, keyword);
    }

    @GetMapping("/{id}")
    public PostResponse detail(@PathVariable Long id) {
        return postService.getPost(id);
    }

    @PostMapping
    public ResponseEntity<PostResponse> create(@Valid @RequestBody PostRequest request,
                                               @AuthenticationPrincipal LoginMember loginMember) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(postService.create(request, loginMember.getId()));
    }

    @PutMapping("/{id}")
    public PostResponse update(@PathVariable Long id, @Valid @RequestBody PostRequest request,
                               @AuthenticationPrincipal LoginMember loginMember) {
        return postService.update(id, request, loginMember.getId(), loginMember.isAdmin());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id,
                                       @AuthenticationPrincipal LoginMember loginMember) {
        postService.delete(id, loginMember.getId(), loginMember.isAdmin());
        return ResponseEntity.noContent().build(); // 204
    }
}
