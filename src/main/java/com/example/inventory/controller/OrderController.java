package com.example.inventory.controller;

import com.example.inventory.dto.ResponseDTOs.OrderSummaryDTO;
import com.example.inventory.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /**
     * GET /api/inventory/orders/my-summary
     * Thống kê lịch sử mua hàng cá nhân (chỉ đơn COMPLETED).
     * Toàn bộ tính toán thực hiện trên Memory bằng Java Stream API.
     */
    @GetMapping("/my-summary")
    public ResponseEntity<OrderSummaryDTO> getMySummary() {
        return ResponseEntity.ok(orderService.getMySummary());
    }
}
