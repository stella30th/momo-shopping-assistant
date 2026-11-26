package com.momoassistant.inventory.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.momoassistant.common.security.CurrentUser;
import com.momoassistant.common.time.AppClock;
import com.momoassistant.inventory.domain.Product;
import com.momoassistant.inventory.dto.InventoryDtos.ItemDto;
import com.momoassistant.inventory.dto.InventoryDtos.ProductDetailDto;
import com.momoassistant.inventory.service.InventoryService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventory;
    private final AppClock clock;

    @GetMapping
    public List<ItemDto> active() {
        long userId = CurrentUser.id();
        LocalDate today = clock.today(userId);
        return inventory.activeItems(userId).stream().map(i -> ItemDto.of(i, today)).toList();
    }

    @GetMapping("/products/{productId}")
    public ProductDetailDto product(@PathVariable long productId) {
        long userId = CurrentUser.id();
        Product p = inventory.product(userId, productId);
        return ProductDetailDto.of(p, inventory.history(p.getId()), clock.today(userId));
    }

    @PostMapping("/{itemId}/finish")
    public ItemDto finish(@PathVariable long itemId) {
        long userId = CurrentUser.id();
        LocalDate today = clock.today(userId);
        return ItemDto.of(inventory.finish(userId, itemId, today), today);
    }

    @PostMapping("/{itemId}/discard")
    public ItemDto discard(@PathVariable long itemId) {
        long userId = CurrentUser.id();
        LocalDate today = clock.today(userId);
        return ItemDto.of(inventory.discard(userId, itemId, today), today);
    }
}
