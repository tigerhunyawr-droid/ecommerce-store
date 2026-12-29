package com.taimoor.store.controller;

import com.taimoor.store.dto.AdminStatsResponse;
import com.taimoor.store.dto.ProductResponse;
import com.taimoor.store.service.AdminService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    private final AdminService admin;

    public AdminController(AdminService admin) { this.admin = admin; }

    @GetMapping("/stats")
    public AdminStatsResponse stats() {
        return admin.stats();
    }

    @GetMapping("/low-stock")
    public List<ProductResponse> lowStock(@RequestParam(required = false) Integer threshold) {
        return admin.lowStock(threshold);
    }

    @GetMapping("/top-selling")
    public List<AdminStatsResponse.TopSellerResponse> topSelling(
            @RequestParam(defaultValue = "5") int limit) {
        return admin.topSelling(limit);
    }
}
