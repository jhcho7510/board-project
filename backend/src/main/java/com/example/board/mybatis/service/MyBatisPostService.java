package com.example.board.mybatis.service;

import com.example.board.dto.PageResponse;
import com.example.board.dto.PlaceRequest;
import com.example.board.dto.PostRequest;
import com.example.board.dto.PostResponse;
import com.example.board.exception.BadRequestException;
import com.example.board.exception.ForbiddenException;
import com.example.board.exception.PostNotFoundException;
import com.example.board.mybatis.domain.CategoryVO;
import com.example.board.mybatis.domain.MemberVO;
import com.example.board.mybatis.domain.PlaceVO;
import com.example.board.mybatis.domain.PostVO;
import com.example.board.mybatis.mapper.CategoryMapper;
import com.example.board.mybatis.mapper.MemberMapper;
import com.example.board.mybatis.mapper.PostMapper;
import com.example.board.service.PostService;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 게시글 기능 — MyBatis 구현 (mybatis 프로필에서만 동작)
 *
 * JPA 버전(JpaPostService)과 비교해 보세요.
 *  - JPA     : 엔티티 값을 바꾸면 트랜잭션이 끝날 때 UPDATE 가 자동 실행 (변경 감지)
 *  - MyBatis : 필요한 SQL(INSERT/UPDATE/DELETE)을 매퍼로 직접 호출
 */
@Service
@Profile("mybatis")
@Transactional(readOnly = true)
public class MyBatisPostService implements PostService {

    private final PostMapper postMapper;
    private final MemberMapper memberMapper;
    private final CategoryMapper categoryMapper;

    public MyBatisPostService(PostMapper postMapper, MemberMapper memberMapper, CategoryMapper categoryMapper) {
        this.postMapper = postMapper;
        this.memberMapper = memberMapper;
        this.categoryMapper = categoryMapper;
    }

    /** 목록: 글 조회(LIMIT) + 개수 조회(COUNT) + 장소 조회(IN) 세 번의 SQL */
    @Override
    public PageResponse<PostResponse> getPosts(int page, int size, String category,
                                               String searchType, String keyword) {
        String cat = PostService.blankToNull(category);
        String type = PostService.normalizeSearchType(searchType);
        String kw = PostService.blankToNull(keyword);

        long offset = (long) page * size;
        List<PostVO> posts = postMapper.search(cat, type, kw, size, offset);
        long total = postMapper.count(cat, type, kw);
        fillPlaces(posts);

        return PageResponse.of(posts.stream().map(PostVO::toResponse).toList(), page, size, total);
    }

    /** 목록의 글들에 장소를 붙임 — 글마다 조회하지 않고 IN 쿼리 한 번 (JPA 의 @BatchSize 와 같은 효과) */
    private void fillPlaces(List<PostVO> posts) {
        if (posts.isEmpty()) return;
        List<Long> ids = posts.stream().map(PostVO::getId).toList();
        Map<Long, List<PlaceVO>> byPost = postMapper.findPlacesByPostIds(ids).stream()
                .collect(Collectors.groupingBy(PlaceVO::getPostId));
        posts.forEach(p -> p.setPlaces(byPost.getOrDefault(p.getId(), List.of())));
    }

    /** 상세: 조회수를 DB 에서 +1 한 뒤 다시 조회 */
    @Override
    @Transactional
    public PostResponse getPost(Long id) {
        if (postMapper.increaseViewCount(id) == 0) {   // 바뀐 행이 없으면 없는 글
            throw new PostNotFoundException(id);
        }
        return findPost(id).toResponse();
    }

    @Override
    @Transactional
    public PostResponse create(PostRequest request, Long memberId) {
        MemberVO author = memberMapper.findById(memberId)
                .orElseThrow(() -> new ForbiddenException("회원 정보를 찾을 수 없습니다."));
        CategoryVO category = categoryOf(request);

        LocalDateTime now = LocalDateTime.now();
        PostVO post = new PostVO();
        post.setTitle(request.title());
        post.setContent(request.content());
        post.setCategoryId(category.getId());
        post.setWriter(author.getNickname());
        post.setMemberId(author.getId());
        post.setCreatedAt(now);
        post.setUpdatedAt(now);
        postMapper.insert(post);   // 이후 post.getId() 에 새 id 가 들어 있음

        savePlaces(post.getId(), category, request, false);
        return findPost(post.getId()).toResponse();
    }

    /** 수정: JPA 와 달리 UPDATE 문을 직접 실행 */
    @Override
    @Transactional
    public PostResponse update(Long id, PostRequest request, Long memberId, boolean admin) {
        PostVO post = findPost(id);
        checkOwner(post, memberId, admin, "수정");
        CategoryVO category = categoryOf(request);

        post.setTitle(request.title());
        post.setContent(request.content());
        post.setCategoryId(category.getId());
        post.setUpdatedAt(LocalDateTime.now());
        postMapper.update(post);

        savePlaces(id, category, request, true);
        return findPost(id).toResponse();
    }

    /** 삭제: JPA 의 cascade 가 없으므로 자식(장소)부터 지운 뒤 글을 지움 (FK 제약) */
    @Override
    @Transactional
    public void delete(Long id, Long memberId, boolean admin) {
        PostVO post = findPost(id);
        checkOwner(post, memberId, admin, "삭제");
        postMapper.deletePlacesByPostId(id);
        postMapper.deleteById(id);
    }

    /**
     * 장소 저장 규칙 (JPA 버전과 같음)
     *  - 지도 연동 카테고리 : places 가 오면 통째로 교체, null 이면 기존 장소 유지
     *  - 그 외 카테고리     : 장소를 저장하지 않음 (여행 → 일상으로 옮기면 장소 삭제)
     */
    private void savePlaces(Long postId, CategoryVO category, PostRequest request, boolean existing) {
        if (!category.usesMap()) {
            if (existing) postMapper.deletePlacesByPostId(postId);
            return;
        }
        if (request.places() == null) return;

        if (existing) postMapper.deletePlacesByPostId(postId);
        List<PlaceVO> places = new ArrayList<>();
        int seq = 1;
        for (PlaceRequest p : request.places()) {
            places.add(new PlaceVO(seq++, p.name().trim(), PostService.blankToNull(p.address()),
                    p.latitude(), p.longitude()));
        }
        if (!places.isEmpty()) postMapper.insertPlaces(postId, places);
    }

    /** 요청의 카테고리 이름 → DB 의 카테고리. 없는 이름이면 400 */
    private CategoryVO categoryOf(PostRequest request) {
        String name = request.category();
        if (name == null || name.isBlank()) {
            return categoryMapper.findByName(DEFAULT_CATEGORY)
                    .or(() -> categoryMapper.findAllOrdered().stream().findFirst())
                    .orElseThrow(() -> new BadRequestException("등록된 카테고리가 없습니다."));
        }
        return categoryMapper.findByName(name.trim())
                .orElseThrow(() -> new BadRequestException("존재하지 않는 카테고리입니다: " + name));
    }

    /** 관리자는 모든 글의 owner 로 취급 → 통과. 그 외에는 작성자 본인만 */
    private void checkOwner(PostVO post, Long memberId, boolean admin, String action) {
        if (!admin && !post.isWrittenBy(memberId)) {
            throw new ForbiddenException("본인이 작성한 글만 " + action + "할 수 있습니다.");
        }
    }

    private PostVO findPost(Long id) {
        return postMapper.findById(id).orElseThrow(() -> new PostNotFoundException(id));
    }
}
