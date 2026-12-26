package com.example.board.service.jpa;

import com.example.board.dto.PageResponse;
import com.example.board.dto.PostRequest;
import com.example.board.dto.PostResponse;
import com.example.board.entity.Category;
import com.example.board.entity.Member;
import com.example.board.entity.Post;
import com.example.board.exception.BadRequestException;
import com.example.board.exception.ForbiddenException;
import com.example.board.exception.PostNotFoundException;
import com.example.board.repository.CategoryRepository;
import com.example.board.repository.MemberRepository;
import com.example.board.repository.PostRepository;
import com.example.board.service.PostService;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 게시글 기능 — JPA 구현 (기본). mybatis 프로필이면 MyBatisPostService 가 대신 동작합니다.
 */
@Service
@Profile("!mybatis")
@Transactional(readOnly = true) // 기본은 읽기 전용, 쓰기 메서드에만 @Transactional 별도 지정
public class JpaPostService implements PostService {

    private final PostRepository postRepository;
    private final MemberRepository memberRepository;
    private final CategoryRepository categoryRepository;

    // 생성자 주입 (생성자가 하나면 @Autowired 생략 가능)
    public JpaPostService(PostRepository postRepository, MemberRepository memberRepository,
                       CategoryRepository categoryRepository) {
        this.postRepository = postRepository;
        this.memberRepository = memberRepository;
        this.categoryRepository = categoryRepository;
    }

    /** 목록 조회 + 카테고리 + 검색 + 페이징 (JPQL 하나로 처리 — PostRepository.search) */
    @Override
    public PageResponse<PostResponse> getPosts(int page, int size, String category,
                                               String searchType, String keyword) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));

        // 빈 값은 "조건 없음(null)" 으로 정리해서 쿼리에 넘김
        String cat = PostService.blankToNull(category);
        String type = PostService.normalizeSearchType(searchType);
        String kw = PostService.blankToNull(keyword);

        Page<Post> result = postRepository.search(cat, type, kw, pageable);

        // Page<Post> → Page<PostResponse> 변환
        return PageResponse.from(result.map(PostResponse::from));
    }

    /** 상세 조회 (조회수 증가 때문에 쓰기 트랜잭션) */
    @Override
    @Transactional
    public PostResponse getPost(Long id) {
        Post post = findPost(id);
        post.increaseViewCount();
        return PostResponse.from(post);
    }

    /** 등록: 작성자 = 로그인한 회원 */
    @Override
    @Transactional
    public PostResponse create(PostRequest request, Long memberId) {
        // 작성자 닉네임을 게시글에 복사해야 하므로 회원을 실제로 조회
        Member author = memberRepository.findById(memberId)
                .orElseThrow(() -> new ForbiddenException("회원 정보를 찾을 수 없습니다."));
        Category category = categoryOf(request);
        Post post = new Post(request.title(), request.content(), category, author);
        applyPlaces(post, category, request);
        return PostResponse.from(postRepository.save(post));
    }

    /** 수정 - 작성자 본인 또는 관리자. save()를 호출하지 않아도 변경 감지로 UPDATE 됩니다 */
    @Override
    @Transactional
    public PostResponse update(Long id, PostRequest request, Long memberId, boolean admin) {
        Post post = findPost(id);
        checkOwner(post, memberId, admin, "수정");
        Category category = categoryOf(request);
        post.update(request.title(), request.content(), category);
        applyPlaces(post, category, request);
        return PostResponse.from(post);
    }

    /** 삭제 - 작성자 본인 또는 관리자 */
    @Override
    @Transactional
    public void delete(Long id, Long memberId, boolean admin) {
        Post post = findPost(id);
        checkOwner(post, memberId, admin, "삭제");
        postRepository.delete(post);
    }

    /**
     * 장소 저장 규칙
     *  - 지도 연동 카테고리 : places 가 오면 통째로 교체, null 이면 기존 장소 유지 (일반 폼으로 수정한 경우)
     *  - 그 외 카테고리     : 장소를 저장하지 않음 (여행 → 일상으로 옮기면 장소 삭제)
     */
    private void applyPlaces(Post post, Category category, PostRequest request) {
        if (!category.isMapEnabled()) {
            post.replacePlaces(List.of());
            return;
        }
        if (request.places() == null) return;
        post.replacePlaces(request.places().stream()
                .map(p -> new Post.Place(p.name().trim(), PostService.blankToNull(p.address()), p.latitude(), p.longitude()))
                .toList());
    }

    /** 요청의 카테고리 이름 → DB 의 Category. 없는 이름이면 400 */
    private Category categoryOf(PostRequest request) {
        String name = request.category();
        if (name == null || name.isBlank()) {
            return categoryRepository.findByName(DEFAULT_CATEGORY)
                    .or(() -> categoryRepository.findAllByOrderBySortOrderAscIdAsc().stream().findFirst())
                    .orElseThrow(() -> new BadRequestException("등록된 카테고리가 없습니다."));
        }
        return categoryRepository.findByName(name.trim())
                .orElseThrow(() -> new BadRequestException("존재하지 않는 카테고리입니다: " + name));
    }

    /** 관리자는 모든 글의 owner 로 취급 → 통과. 그 외에는 작성자 본인만 */
    private void checkOwner(Post post, Long memberId, boolean admin, String action) {
        if (!admin && !post.isWrittenBy(memberId)) {
            throw new ForbiddenException("본인이 작성한 글만 " + action + "할 수 있습니다.");
        }
    }

    private Post findPost(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new PostNotFoundException(id));
    }
}
