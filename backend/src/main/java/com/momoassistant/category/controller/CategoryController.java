package com.momoassistant.category.controller;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.momoassistant.category.domain.Category;
import com.momoassistant.category.domain.Elasticity;
import com.momoassistant.category.service.CategoryService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categories;

    public record CategoryDto(long id, String code, String name, boolean consumable, Elasticity elasticity,
            Integer defaultDaysPerUnit, BigDecimal referenceSize, String sizeUnit) {

        public static CategoryDto of(Category c) {
            return new CategoryDto(c.getId(), c.getCode(), c.getName(), c.isConsumable(), c.getElasticity(),
                    c.getDefaultDaysPerUnit(), c.getReferenceSize(), c.getSizeUnit());
        }
    }

    @GetMapping
    public List<CategoryDto> list() {
        return categories.list().stream().map(CategoryDto::of).toList();
    }
}
