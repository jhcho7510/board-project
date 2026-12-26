package com.example.board.repository;

import com.example.board.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    /** 메뉴 순서대로 (정렬 순서가 같으면 먼저 만든 것부터) */
    List<Category> findAllByOrderBySortOrderAscIdAsc();

    Optional<Category> findByName(String name);
}
