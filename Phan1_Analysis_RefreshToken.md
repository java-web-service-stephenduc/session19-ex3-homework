# Phần 1 - Phân tích cơ chế quản lý Refresh Token

## 1. Các phương thức hiện có trong hệ thống

### RefreshTokenRepository (giả định)

| Phương thức | Mô tả |
|---|---|
| `findByToken(String token)` | Tìm Refresh Token theo giá trị token |
| `deleteByToken(String token)` | Xóa một Refresh Token cụ thể |

### RefreshTokenService (giả định)

| Phương thức | Mô tả |
|---|---|
| `createRefreshToken(String userId)` | Tạo Refresh Token mới cho user |
| `revokeToken(String token)` | Thu hồi token cụ thể khi user logout |

### AuthController (giả định)

| Endpoint | Mô tả |
|---|---|
| `POST /api/auth/logout` | Nhận token, gọi `revokeToken()` để xóa token đó |

## 2. Đánh giá cơ chế thu hồi hiện tại

Cơ chế hiện tại chỉ cho phép thu hồi **một token cụ thể** dựa trên giá trị token string. Khi người dùng đăng xuất khỏi một thiết bị:

- **Thiết bị hiện tại:** Token bị xóa thành công → không thể dùng lại.
- **Thiết bị khác:** Token của các phiên khác **vẫn còn hiệu lực** → người dùng vẫn đăng nhập trên các thiết bị đó.

**Vấn đề chính:** Thiếu cơ chế định danh thiết bị (`deviceId`) nên không thể phân biệt các phiên làm việc khác nhau của cùng một người dùng.

## 3. Các hạn chế hiện có

| Hạn chế | Mô tả | Ảnh hưởng |
|---|---|---|
| **Không có deviceId** | Token không gắn với thiết bị cụ thể | Không thể thu hồi token theo thiết bị |
| **Logout chỉ xóa 1 token** | Chỉ revoke token được gửi lên | Token các thiết bị khác vẫn sống |
| **Không có logoutAllDevices** | Không có API để xóa tất cả phiên | Mất điện thoại → token vẫn còn 30 ngày |
| **Không dọn dẹp token hết hạn** | Token expired vẫn tồn tại trong DB | Lãng phí bộ nhớ, tiềm ẩn rủi ro bảo mật |

## 4. Đề xuất cải tiến

### 4.1 Bổ sung trường `deviceId` vào RefreshToken Entity

Gắn mỗi Refresh Token với một định danh thiết bị duy nhất (UUID do server tạo hoặc client gửi lên).

**Lợi ích:**
- Cho phép thu hồi token theo thiết bị cụ thể
- Hỗ trợ tính năng "hiển thị các thiết bị đã đăng nhập" cho người dùng

### 4.2 Cải tiến Logout

| Endpoint | Chức năng |
|---|---|
| `POST /api/auth/logout` | Thu hồi token của **thiết bị hiện tại** (dựa trên `userId` + `deviceId`) |
| `POST /api/auth/logoutAllDevices` | Thu hồi **tất cả token** của người dùng (dựa trên `userId`) |

### 4.3 Tự động dọn dẹp token hết hạn

Tạo scheduled task chạy định kỳ (ví dụ mỗi giờ) xóa các token có `expiryDate < now` khỏi database.

### 4.4 Tầm quan trọng của deviceId

`deviceId` là yếu tố then chốt để phân biệt các phiên làm việc. Khi người dùng đăng nhập trên nhiều thiết bị (điện thoại, máy tính bảng, laptop), mỗi thiết bị sẽ có một deviceId riêng. Thiết bị này được:

- **Tạo từ server** dưới dạng UUID khi client đăng nhập (cách tiếp cận được chọn trong bài này)
- **Hoặc** do client gửi lên qua header/body request

Việc định danh thiết bị giúp:
1. Thu hồi chính xác token của thiết bị bị mất mà không ảnh hưởng thiết bị khác
2. Cung cấp tính năng quản lý phiên cho người dùng (xem danh sách thiết bị đã đăng nhập)
3. Hỗ trợ logging và audit theo thiết bị
