package com.example.board.mybatis.service;

import com.example.board.dto.AdminCategoryResponse;
import com.example.board.dto.CategoryRequest;
import com.example.board.dto.CategoryResponse;
import com.example.board.exception.BadRequestException;
import com.example.board.exception.CategoryNotFoundException;
import com.example.board.exception.ConflictException;
import com.example.board.mybatis.domain.CategoryVO;
import com.example.board.mybatis.mapper.CategoryMapper;
import com.example.board.mybatis.mapper.PostMapper;
import com.example.board.service.CategoryService;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 카테고리 기능 — MyBatis 구현 (mybatis 프로필에서만 동작)
 */
@Service
@Profile("mybatis")
@Transactional(readOnly = true)
public class MyBatisCategoryService implements CategoryService {

    private final CategoryMapper categoryMapper;
    private final PostMapper postMapper;

    public MyBatisCategoryService(CategoryMapper categoryMapper, PostMapper postMapper) {
        this.categoryMapper = categoryMapper;
        this.postMapper = postMapper;
    }

    @Override
    public List<CategoryResponse> menu() {
        return categoryMapper.findAllOrdered().stream().map(CategoryVO::toResponse).toList();
    }

    /** 글 수까지 SQL 한 번 (CategoryMapper.xml 의 LEFT JOIN + GROUP BY) */
    @Override
    public List<AdminCategoryResponse> list() {
        return categoryMapper.findAllWithPostCount().stream().map(CategoryVO::toAdminResponse).toList();
    }

    @Override
    @Transactional
    public AdminCategoryResponse create(CategoryRequest request) {
        String name = request.name().trim();
        if (categoryMapper.findByName(name).isPresent()) {
            throw new ConflictException("이미 있는 카테고리입니다: " + name);
        }
        int sortOrder = request.sortOrder() != null ? request.sortOrder() : categoryMapper.maxSortOrder() + 1;
        CategoryVO category = new CategoryVO(name, sortOrder, Boolean.TRUE.equals(request.mapEnabled()));
        categoryMapper.insert(category);   // category.id 채워짐
        return category.toAdminResponse(); // 새 카테고리라 글 수 0
    }

    @Override
    @Transactional
    public AdminCategoryResponse update(Long id, CategoryRequest request) {
        CategoryVO category = find(id);
        String name = request.name().trim();
        categoryMapper.findByName(name)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new ConflictException("이미 있는 카테고리입니다: " + name);
                });
        if (request.sortOrder() != null) category.setSortOrder(request.sortOrder());
        if (request.mapEnabled() != null) category.setMapEnabled(request.mapEnabled());
        else category.setMapEnabled(category.usesMap());   // 예전 행의 NULL → false 로 정리 (JPA 버전과 같음)
        category.setName(name);
        categoryMapper.update(category);

        category.setPostCount(postMapper.countByCategoryId(id));
        return category.toAdminResponse();
    }

    @Override
    @Transactional
    public void delete(Long id) {
        find(id);
        long postCount = postMapper.countByCategoryId(id);
        if (postCount > 0) {
            throw new ConflictException("글이 " + postCount + "개 있는 카테고리는 삭제할 수 없습니다. "
                    + "글을 다른 카테고리로 옮긴 뒤 삭제하세요.");
        }
        categoryMapper.deleteById(id);
    }

    @Override
    @Transactional
    public List<AdminCategoryResponse> reorder(List<Long> ids) {
        Set<Long> allIds = categoryMapper.findAllOrdered().stream()
                .map(CategoryVO::getId)
                .collect(Collectors.toSet());
        if (ids.size() != allIds.size() || !allIds.equals(new HashSet<>(ids))) {
            throw new BadRequestException("모든 카테고리를 한 번씩 포함해야 합니다.");
        }
        for (int i = 0; i < ids.size(); i++) {
            categoryMapper.updateSortOrder(ids.get(i), i + 1);
        }
        return list();   // MyBatis 는 SQL 을 바로 실행하므로 JPA 의 flush() 가 필요 없음
    }

    private CategoryVO find(Long id) {
        return categoryMapper.findById(id).orElseThrow(() -> new CategoryNotFoundException(id));
    }
}
