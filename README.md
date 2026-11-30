# SpendCatcher

Ứng dụng Android tự động bắt thông báo biến động số dư từ ngân hàng/ví điện tử, nhắc nhập nhanh 1 chạm và đồng bộ về **Google Sheet cá nhân** của bạn.

## Tính năng chính
- **Tự động đọc biến động số dư** từ TPBank Mobile, Techcombank, MoMo (và tự cập nhật thêm ngân hàng mới qua [`bank_rules.json`](bank_rules.json) mà không cần cài lại app).
- **Nhắc nhập nhanh 1 chạm**: hiện thông báo heads-up khi có giao dịch mới, tự gợi ý danh mục dựa trên lịch sử, có danh mục **Chuyển nội bộ** (không tính vào chi tiêu thực).
- **Đồng bộ Google Sheet cá nhân (0đ, không server trung gian)**: tự động tạo tab mới theo từng tháng (`yyyy-MM`), chống ghi trùng theo ID giao dịch, tự thử lại khi có mạng bằng WorkManager.
- **Bảo mật & Riêng tư**: không lưu số tài khoản đầy đủ, token được mã hóa bằng `EncryptedSharedPreferences`, không analytics, không gửi dữ liệu ra bên ngoài ngoài URL Google Apps Script do chính bạn tạo.

---

## Hướng dẫn cài đặt cho người dùng

### Bước 1: Tải và cài APK
1. Tải file `SpendCatcher-v1.0.0.apk` từ mục **Releases** trên GitHub.
2. Mở file APK trên điện thoại Android (Android 8.0+) và cho phép cài đặt ứng dụng từ nguồn không xác định nếu được hỏi.

### Bước 2: Cấp quyền lần đầu (Onboarding)
Mở **SpendCatcher** và làm theo 4 bước trên màn hình hướng dẫn:
1. **Quyền đọc thông báo**: bấm **Mở Cài đặt quyền** -> bật **SpendCatcher**.
   - *Lưu ý Android 13+*: Nếu công tắc bị mờ, bấm **Thông tin app** -> chạm dấu **3 chấm (⋮)** ở góc trên phải -> chọn **Cho phép cài đặt bị hạn chế**, sau đó quay lại bật quyền.
2. **Quyền hiển thị thông báo** (Android 13+): cho phép để nhận thông báo nhập nhanh.
3. **Tắt tối ưu pin**: giúp app chạy ổn định dưới nền.
4. **Tự khởi động** (Xiaomi / OPPO / Vivo / Samsung): mở Thông tin app -> bật **Tự khởi động** và chọn pin **Không hạn chế**.

### Bước 3: Gắn Google Sheet của riêng bạn
1. Tạo một Google Trang tính (Google Sheet) mới trên Google Drive của bạn.
2. Chọn **Tiện ích mở rộng (Extensions)** -> **Apps Script**.
3. Dán toàn bộ nội dung file [`google-apps-script/Code.gs`](google-apps-script/Code.gs) vào, đổi giá trị `SECRET_TOKEN` thành mật khẩu bí mật của riêng bạn, rồi lưu (`Ctrl + S`).
4. Chọn **Triển khai (Deploy)** -> **Tùy chọn triển khai mới (New deployment)** -> loại **Ứng dụng web (Web app)**:
   - *Execute as*: **Me (Tôi)**
   - *Who has access*: **Anyone (Bất kỳ ai)**
5. Ủy quyền và copy **Web App URL**.
6. Mở app **SpendCatcher** -> tab **Cài đặt** -> dán **Web App URL** và **Secret Token** -> bấm **Gửi thử 1 dòng** để kiểm tra.

---

## Đóng góp mẫu ngân hàng mới
Nếu ngân hàng của bạn chưa được hỗ trợ hoặc giao dịch hiện trạng thái **Chưa parse**:
1. Chạm vào giao dịch đó -> bấm **Copy mẫu gửi admin** (app đã tự động che bớt số tài khoản).
2. Mở Issue trên GitHub kèm mẫu vừa copy để bổ sung vào [`bank_rules.json`](bank_rules.json). Sau khi cập nhật, mọi người dùng chỉ cần bấm **Cập nhật** trong tab **Cài đặt** mà không cần cài lại app.
