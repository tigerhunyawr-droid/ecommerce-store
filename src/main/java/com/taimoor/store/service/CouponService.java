package com.taimoor.store.service;

import com.taimoor.store.dto.CouponRequest;
import com.taimoor.store.dto.CouponResponse;
import com.taimoor.store.dto.CouponValidationResponse;
import com.taimoor.store.model.Coupon;
import com.taimoor.store.model.Money;
import com.taimoor.store.repository.CouponRepository;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CouponService {
    private final CouponRepository coupons;

    public CouponService(CouponRepository coupons) { this.coupons = coupons; }

    public CouponResponse create(CouponRequest request) {
        String code = request.code().trim().toUpperCase();
        if (coupons.existsByCode(code)) {
            throw new StoreException("A coupon with code " + code + " already exists.");
        }
        validateDiscount(request);
        if (request.validTo().isBefore(request.validFrom())) {
            throw new StoreException("validTo must not be before validFrom.");
        }
        return CouponResponse.from(coupons.save(request.toCoupon()));
    }

    @Transactional(readOnly = true)
    public CouponResponse get(String code) {
        return CouponResponse.from(findByCode(code));
    }

    @Transactional(readOnly = true)
    public java.util.List<CouponResponse> list() {
        return coupons.findAll().stream().map(CouponResponse::from).toList();
    }

    public CouponResponse setActive(String code, boolean active) {
        Coupon coupon = findByCode(code);
        coupon.setActive(active);
        return CouponResponse.from(coupons.save(coupon));
    }

    public void delete(String code) {
        coupons.delete(findByCode(code));
    }

    /**
     * Validates a coupon against an order subtotal and returns the discount
     * in minor units. Throws StoreException with a plain reason otherwise —
     * the checkout flow and the validate endpoint share this one check.
     */
    @Transactional(readOnly = true)
    public long discountFor(String code, long subtotalMinor) {
        return discountFor(code, subtotalMinor, LocalDate.now());
    }

    /** Same check with an explicit date, so tests do not depend on "today". */
    @Transactional(readOnly = true)
    public long discountFor(String code, long subtotalMinor, LocalDate today) {
        Coupon coupon = findByCode(code);
        validateUsable(coupon, subtotalMinor, today);
        return Money.discountFor(subtotalMinor, coupon.getDiscountType(), coupon.getDiscountValue());
    }

    @Transactional(readOnly = true)
    public CouponValidationResponse validate(String code, long orderTotalMinor) {
        try {
            long discount = discountFor(code, orderTotalMinor);
            return new CouponValidationResponse(code.trim().toUpperCase(), true, discount,
                    Money.subtract(orderTotalMinor, discount), "Coupon is valid.");
        } catch (StoreException | ResourceNotFoundException ex) {
            return new CouponValidationResponse(code.trim().toUpperCase(), false, 0L,
                    orderTotalMinor, ex.getMessage());
        }
    }

    /** Loads the coupon and checks every rule; returns it for the caller to record usage. */
    Coupon usableCoupon(String code, long subtotalMinor, LocalDate today) {
        Coupon coupon = findByCode(code);
        validateUsable(coupon, subtotalMinor, today);
        return coupon;
    }

    void recordUse(Coupon coupon) {
        coupon.setUsedCount(coupon.getUsedCount() + 1);
        coupons.save(coupon);
    }

    private void validateUsable(Coupon coupon, long subtotalMinor, LocalDate today) {
        if (!coupon.isActive()) {
            throw new StoreException("Coupon " + coupon.getCode() + " is inactive.");
        }
        if (today.isBefore(coupon.getValidFrom()) || today.isAfter(coupon.getValidTo())) {
            throw new StoreException("Coupon " + coupon.getCode() + " is not valid on this date.");
        }
        if (coupon.getUsageLimit() != null && coupon.getUsedCount() >= coupon.getUsageLimit()) {
            throw new StoreException("Coupon " + coupon.getCode() + " has reached its usage limit.");
        }
        if (subtotalMinor < coupon.getMinOrderMinor()) {
            throw new StoreException("Coupon " + coupon.getCode() + " needs a minimum order of "
                    + Money.format(coupon.getMinOrderMinor()) + ".");
        }
    }

    private void validateDiscount(CouponRequest request) {
        if (request.discountType() == com.taimoor.store.model.DiscountType.PERCENTAGE
                && (request.discountValue() < 1 || request.discountValue() > 100)) {
            throw new StoreException("A percentage discount must be between 1 and 100.");
        }
    }

    Coupon findByCode(String code) {
        return coupons.findByCode(code.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Coupon " + code.trim().toUpperCase() + " not found."));
    }
}
