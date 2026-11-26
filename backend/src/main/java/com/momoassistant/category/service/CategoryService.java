package com.momoassistant.category.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.momoassistant.category.domain.Category;
import com.momoassistant.category.repository.CategoryRepository;
import com.momoassistant.common.web.BusinessException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categories;

    public List<Category> list() {
        return categories.findAllByOrderByIdAsc();
    }

    public Category getByCode(String code) {
        return categories.findByCode(code)
                .orElseThrow(() -> new BusinessException("INVALID_CATEGORY", "Danh mục không hợp lệ: " + code));
    }
}
