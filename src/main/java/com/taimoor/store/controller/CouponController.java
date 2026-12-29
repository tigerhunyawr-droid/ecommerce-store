package com.taimoor.store.controller;

import com.taimoor.store.dto.CouponRequest;
import com.taimoor.store.dto.CouponResponse;
import com.taimoor.store.dto.CouponValidationRequest;
import com.taimoor.store.dto.CouponValidationResponse;
import com.taimoor.store.service.CouponService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/coupons")
public class CouponController {
    private final CouponService coupons;

    public CouponController(CouponService coupons) { this.coupons = coupons; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CouponResponse create(@Valid @RequestBody CouponRequest request) {
        return coupons.create(request);
    }

    @GetMapping
    public List<CouponResponse> list() {
        return coupons.list();
    }

    @GetMapping("/{code}")
    public CouponResponse get(@PathVariable String code) {
        return coupons.get(code);
    }

    @PostMapping("/validate")
    public CouponValidationResponse validate(@Valid @RequestBody CouponValidationRequest request) {
        return coupons.validate(request.code(), request.orderTotalMinor());
    }

    @PatchMapping("/{code}/active")
    public CouponResponse setActive(@PathVariable String code, @RequestBody ActiveRequest request) {
        return coupons.setActive(code, request.active());
    }

    @DeleteMapping("/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String code) {
        coupons.delete(code);
    }

    public record ActiveRequest(boolean active) {}
}
