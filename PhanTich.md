# Vận dụng chuyên sâu: Tối ưu hóa quy trình Refresh Token

## Phần 1 - Phân tích logic

### 1. Phân tích các phương thức hiện có trong RefreshTokenService và RefreshTokenRepository

Trong hệ thống cũ trước khi tối ưu hóa, thông thường:

- **`RefreshTokenRepository`**: Chỉ hỗ trợ tìm kiếm dựa trên `token` (`findByToken`) và xóa một token duy nhất (`delete` hoặc `deleteByToken`). Nó không liên kết quản lý theo thiết bị hay cung cấp tiện ích truy vấn xóa hàng loạt hiệu quả.
- **`RefreshTokenService`**: Hàm `createRefreshToken` sinh chuỗi rỗng không định danh và lưu vào cơ sở dữ liệu. Hàm `logout` (hoặc thu hồi token) chỉ thực hiện truy vấn để lấy ra token cụ thể mà client gửi lên rồi xóa nó khởi CSDL.

### 2. Đánh giá tính hiệu quả của cơ chế thu hồi token hiện tại

Cơ chế hiện tại **kém hiệu quả** và **chưa an toàn** khi áp dụng thực tế trên nhiều thiết bị:

- **Thiếu kiểm soát trên bình diện tài khoản:** Nếu người dùng đang mượn máy lạ để đăng nhập, nhưng sau đó quên không đăng xuất ở máy lạ mà về nhà đổi mật khẩu hay đăng xuất thì phiên ở máy lạ vẫn tồn tại (do token của máy đó không bị xóa).
- **Nguy cơ bảo mật và tài khoản:** Nếu thiết bị di động bị đánh cắp, người đánh cắp có trong tay Refresh Token chưa hết hạn sẽ có khả năng truy cập trọn vẹn quyền lợi user. Chức năng logout thông thường không hỗ trợ ngắt hiệu lực của thiết bị này.

### 3. Hạn chế của hệ thống liên quan đến quản lý Refresh Token

- **Thiếu Device ID:** Hệ thống chỉ biết token nào của user nào thông qua mapping userId, chứ không nắm được token đó phát sinh từ thiết bị nào.
- **Rác dữ liệu phình to:** Không có cơ chế Auto Cleanup Token hết hạn, càng nhiều lần user đăng nhập thì rác trong DB `RefreshToken` càng nhiều. Token hết hạn không tự mất đi, gây lãng phí tài nguyên cũng như làm chậm thao tác truy vấn (quét Table dung lượng lớn).
- **Trải nghiệm thiếu linh hoạt:** Không cung cấp tùy chọn "Đăng xuất khỏi tất cả thiết bị" - một tính năng tiêu chuẩn của các ứng dụng thanh toán hay mạng xã hội ngày nay để bảo vệ người tiêu dùng.

### Đề xuất phương án cải tiến chi tiết

- **Định danh thiết bị (Device Tracking):** Bổ sung trường `deviceId` vào cấu trúc Entity RefreshToken. Giá trị này có thể lấy từ client (ví dụ gen app UID, trình duyệt fingerprint gửi qua header `Device-Id`) hoặc backend tự tạo trả về. Từ đây, 1 RefreshToken = 1 Session cụ thể (1 thiết bị của 1 User).
- **Mở rộng API:** Tách bạch hành vi của `logout` và `logoutAllDevices`:
  - `logout`: Nhận UserId + DeviceId -> Xóa riêng Session hiện tại.
  - `logoutAllDevices`: Nhận UserId -> Dọn dẹp Database (DELETE FROM WHERE userId = ?), "Clear" mọi rủi ro tài khoản.
- **Job Dọn Dẹp (Auto Cleanup Job):** Tạo hàm dọn dẹp chạy định kì để xoá toàn bộ những record có `expiryDate < now()`, kết hợp annotation `@Transactional`.

---

## Phần 2 - Thực thi

Mình đã triển khai cấu hình code thành các lớp tương ứng để đáp ứng toàn bộ các yêu cầu trên. Bạn có thể kiểm tra trực tiếp mã nguồn trong project:

1. **`RefreshToken.java` (Entity):** Mở rộng bổ sung cột `deviceId` gắn cho mỗi token.
2. **`RefreshTokenRepository.java`:** Tạo các Native/JPQL Query với `@Modifying` như `deleteAllByUserId`, `deleteByUserIdAndDeviceId` và `deleteAllExpiredTokens`.
3. **`RefreshTokenService.java`:**
   - `createRefreshToken`: Gán `deviceId` cho Refresh Token (random UUID nếu client không gửi).
   - `logout`: Xóa duy nhất token của thiết bị đó.
   - `logoutAllDevices`: Xóa toàn bộ token của User.
   - `cleanUpExpiredTokens`: Chức năng thu hồi dọn dẹp các token đã quá hạn. (Có thể gắn `@Scheduled(cron = "0 0 0 * * ?")` để chạy ngầm).
4. **`AuthController.java`:** Expose các endpoints `/logout` (nhận Device-Id header) và `/logoutAllDevices`.
