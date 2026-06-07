package com.example.inventory.service;

import com.example.inventory.dto.ResponseDTOs.OrderSummaryDTO;
import com.example.inventory.entity.AppUser;
import com.example.inventory.entity.PurchaseOrder;
import com.example.inventory.entity.PurchaseOrder.Status;
import com.example.inventory.repository.PurchaseOrderRepository;
import com.example.inventory.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final PurchaseOrderRepository orderRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public OrderSummaryDTO getMySummary() {
        // 1. ĐỊNH DANH: Lấy username từ SecurityContextHolder
        String username = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        AppUser currentUser = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));

        // 2. TRUY XUẤT THÔ: Lấy toàn bộ đơn hàng (kèm items) từ DB
        List<PurchaseOrder> allOrders = orderRepository.findAllByUserIdWithItems(currentUser.getId());

        // 3. XỬ LÝ BẰNG STREAM API
        // (Không dùng for/while, không dùng array)

        // Bước 3a: Lọc chỉ giữ đơn hàng COMPLETED
        List<PurchaseOrder> completedOrders = allOrders.stream()
                .filter(order -> Status.COMPLETED.equals(order.getStatus()))
                .toList();

        // Bước 3b: Tính tổng tiền đã chi tiêu từ các đơn COMPLETED
        // flatMap() để trải phẳng tất cả OrderItem của mọi đơn hàng
        // mapToDouble() để lấy (quantity * unitPrice)
        // sum() để tổng hợp
        double totalSpent = completedOrders.stream()
                .flatMap(order -> order.getItems().stream())
                .mapToDouble(item -> item.getQuantity() * item.getUnitPrice().doubleValue())
                .sum();

        // Bước 3c: Chiết xuất danh sách tên sản phẩm không trùng lặp
        // flatMap() → lấy tất cả items từ đơn COMPLETED
        // map()     → lấy tên sản phẩm từ mỗi item
        // distinct()→ loại bỏ trùng lặp
        // toList()  → thu về List<String>
        List<String> purchasedItems = completedOrders.stream()
                .flatMap(order -> order.getItems().stream())
                .map(item -> item.getProduct().getName())
                .distinct()
                .toList();

        // 4. TRẢ VỀ DTO
        return OrderSummaryDTO.builder()
                .totalSpent(totalSpent)
                .purchasedItems(purchasedItems)
                .build();
    }
}
