# Inventory System — Bài Tập Tổng Hợp

## Cấu trúc dự án

```
inventory-system/
├── build.gradle
├── settings.gradle
├── test-flow.http                          ← Script kiểm thử HTTP
└── src/main/
    ├── resources/
    │   ├── application.yml                 ← Cấu hình DB & JWT
    │   └── data-sample.sql                 ← Dữ liệu mẫu + kết quả mong đợi
    └── java/com/example/inventory/
        ├── InventoryApplication.java
        ├── entity/
        │   ├── AppUser.java
        │   ├── UserToken.java
        │   ├── Product.java
        │   ├── PurchaseOrder.java          ← Enum Status: PENDING/COMPLETED/CANCELED
        │   └── OrderItem.java
        ├── repository/
        │   ├── UserRepository.java
        │   ├── UserTokenRepository.java    ← Query active tokens
        │   └── PurchaseOrderRepository.java ← Fetch với JOIN FETCH
        ├── service/
        │   ├── JwtService.java             ← Generate & validate JWT
        │   ├── AuthService.java            ← Login / Refresh / Logout
        │   ├── OrderService.java           ← Stream API logic
        │   └── CustomUserDetailsService.java
        ├── filter/
        │   └── JwtAuthFilter.java          ← Bảo vệ endpoint, query DB
        ├── controller/
        │   ├── AuthController.java
        │   └── OrderController.java
        ├── dto/
        │   ├── AuthDTOs.java
        │   └── ResponseDTOs.java           ← OrderSummaryDTO
        ├── exception/
        │   ├── InvalidTokenException.java
        │   └── GlobalExceptionHandler.java
        └── config/
            └── SecurityConfig.java
```

## Cài đặt & Chạy

### 1. Chuẩn bị Database
```sql
CREATE DATABASE inventory_db;
```

### 2. Cập nhật application.yml
Chỉnh `username`, `password` DB theo môi trường của bạn.

### 3. Build và chạy
```bash
./gradlew bootRun
```

### 4. Seed dữ liệu mẫu
Chạy file `src/main/resources/data-sample.sql` trong PostgreSQL client.

---

## Các điểm kỹ thuật cốt lõi

### Bảo mật JWT (2 loại token)
| Token | Thời sống | Mục đích |
|-------|-----------|----------|
| Access Token | 10 phút | Xác thực mỗi request |
| Refresh Token | 3 ngày | Cấp lại Access Token |

### Cơ chế Revoke sau Logout
`JwtAuthFilter` **bắt buộc query DB** kiểm tra `existsActiveTokenByUsername()`.  
→ Khi logout đánh `is_revoked = true`, Access Token còn hạn cũng bị block ngay.

### Stream API trong OrderService
```
allOrders
  .stream()
  .filter(COMPLETED)          ← chỉ đơn hoàn thành
  .flatMap(items)             ← trải phẳng OrderItem
  .mapToDouble(qty * price)   ← tính tiền từng item
  .sum()                      ← tổng tiền
  
  +
  
  .flatMap(items)
  .map(product.name)
  .distinct()                 ← loại trùng sản phẩm
  .toList()
```
**Không dùng** `for`, `while`, hoặc `array` ở tầng Service.

### Kết quả mong đợi với dữ liệu mẫu
```json
{
  "total_spent": 38500000.0,
  "purchased_items": [
    "Laptop Dell XPS 15",
    "Chuột Logitech MX Master",
    "Bàn phím Keychron K2",
    "Tai nghe Sony WH-1000XM5"
  ]
}
```
