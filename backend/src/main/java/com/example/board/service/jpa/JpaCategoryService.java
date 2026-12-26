package com.example.board.service.jpa;

import com.example.board.dto.AdminCategoryResponse;
import com.example.board.dto.CategoryRequest;
import com.example.board.dto.CategoryResponse;
import com.example.board.entity.Category;
import com.example.board.exception.BadRequestException;
import com.example.board.exception.CategoryNotFoundException;
import com.example.board.exception.ConflictException;
import com.example.board.repository.CategoryRepository;
import com.example.board.repository.PostRepository;
import com.example.board.service.CategoryService;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 카테고리 기능 — JPA 구현 (기본). mybatis 프로필이면 MyBatisCategoryService 가 대신 동작합니다.
 */
@Service
@Profile("!mybatis")
@Transactional(readOnly = true)
public class JpaCategoryService implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final PostRepository postRepository;

    public JpaCategoryService(CategoryRepository categoryRepository, PostRepository postRepository) {
        this.categoryRepository = categoryRepository;
        this.postRepository = postRepository;
    }

    @Override
    public List<CategoryResponse> menu() {
        return categoryRepository.findAllByOrderBySortOrderAscIdAsc().stream()
                .map(CategoryResponse::from)
                .toList();
    }

    /** 메뉴 순서대로 + 카테고리별 글 수 (글 수는 GROUP BY 쿼리 한 번으로 계산) */
    @Override
    public List<AdminCategoryResponse> list() {
        Map<Long, Long> counts = postRepository.countGroupByCategory().stream()
                .collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));
        return categoryRepository.findAllByOrderBySortOrderAscIdAsc().stream()
                .map(c -> AdminCategoryResponse.from(c, counts.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    /** 추가: 이름 중복 불가, 순서를 안 주면 맨 뒤 */
    @Override
    @Transactional
    public AdminCategoryResponse create(CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.findByName(name).isPresent()) {
            throw new ConflictException("이미 있는 카테고리입니다: " + name);
        }
        int sortOrder = request.sortOrder() != null ? request.sortOrder() : nextSortOrder();
        boolean mapEnabled = Boolean.TRUE.equals(request.mapEnabled());
        Category saved = categoryRepository.save(new Category(name, sortOrder, mapEnabled));
        return AdminCategoryResponse.from(saved, 0);
    }

    /**
     * 이름·순서·지도 연동 변경: 기존 글은 FK(category_id)로 연결돼 있어 이름을 바꿔도 그대로 따라감.
     * 지도 연동을 꺼도 이미 저장된 장소는 지우지 않음 (다시 켜면 그대로 보임)
     */
    @Override
    @Transactional
    public AdminCategoryResponse update(Long id, CategoryRequest request) {
        Category category = find(id);
        String name = request.name().trim();
        categoryRepository.findByName(name)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new ConflictException("이미 있는 카테고리입니다: " + name);
                });
        int sortOrder = request.sortOrder() != null ? request.sortOrder() : category.getSortOrder();
        boolean mapEnabled = request.mapEnabled() != null ? request.mapEnabled() : category.isMapEnabled();
        category.update(name, sortOrder, mapEnabled);
        return AdminCategoryResponse.from(category, postRepository.countByCategory_Id(id));
    }

    /** 삭제: 글이 남아 있으면 거부 (FK 때문에 지울 수도 없고, 글이 갈 곳이 없어짐) */
    @Override
    @Transactional
    public void delete(Long id) {
        Category category = find(id);
        long postCount = postRepository.countByCategory_Id(id);
        if (postCount > 0) {
            throw new ConflictException("글이 " + postCount + "개 있는 카테고리는 삭제할 수 없습니다. "
                    + "글을 다른 카테고리로 옮긴 뒤 삭제하세요.");
        }
        categoryRepository.delete(category);
    }

    /** 순서 일괄 변경: ids 순서대로 1, 2, 3 ... (전체 카테고리를 빠짐없이 보내야 함) */
    @Override
    @Transactional
    public List<AdminCategoryResponse> reorder(List<Long> ids) {
        List<Category> all = categoryRepository.findAll();
        Set<Long> allIds = all.stream().map(Category::getId).collect(Collectors.toSet());
        if (ids.size() != allIds.size() || !allIds.equals(new HashSet<>(ids))) {
            throw new BadRequestException("모든 카테고리를 한 번씩 포함해야 합니다.");
        }
        Map<Long, Category> byId = all.stream().collect(Collectors.toMap(Category::getId, c -> c));
        for (int i = 0; i < ids.size(); i++) {
            byId.get(ids.get(i)).changeSortOrder(i + 1);
        }
        categoryRepository.flush(); // 변경을 DB 에 반영한 뒤 다시 조회
        return list();
    }

    private Category find(Long id) {
        return categoryRepository.findById(id).orElseThrow(() -> new CategoryNotFoundException(id));
    }

    private int nextSortOrder() {
        return categoryRepository.findAllByOrderBySortOrderAscIdAsc().stream()
                .mapToInt(Category::getSortOrder)
                .max()
                .orElse(0) + 1;
    }
}
