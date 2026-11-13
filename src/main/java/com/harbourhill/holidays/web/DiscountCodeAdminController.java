package com.harbourhill.holidays.web;

import com.harbourhill.holidays.model.DiscountCode;
import com.harbourhill.holidays.service.DiscountCodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/discount-codes")
@RequiredArgsConstructor
public class DiscountCodeAdminController {

    private final DiscountCodeService discountCodeService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DiscountCode create(@RequestBody DiscountCode discountCode) {
        return discountCodeService.create(discountCode);
    }

    @GetMapping
    public List<DiscountCode> list() {
        return discountCodeService.all();
    }

    @GetMapping("/{code}")
    public DiscountCode get(@PathVariable String code) {
        return discountCodeService.get(code);
    }

    @PostMapping("/{code}/deactivate")
    public DiscountCode deactivate(@PathVariable String code) {
        return discountCodeService.deactivate(code);
    }
}
