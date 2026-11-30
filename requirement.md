Hãy xây dựng cho tôi một app Android cá nhân tên "SpendCatcher" để tự động bắt biến động số dư từ các app ngân hàng/ví và ghi vào Google Sheet quản lý chi tiêu. Tôi KHÔNG biết lập trình Android, nên hãy tự quyết định các chi tiết kỹ thuật, giải thích ngắn gọn bằng tiếng Việt, và hướng dẫn tôi từng bước build/cài đặt/test.

## 1. Mục tiêu
Mỗi khi tài khoản của tôi có biến động số dư (tiền ra HOẶC tiền vào), app tự phát hiện, hiện thông báo yêu cầu tôi nhập nhanh "đây là khoản gì", sau đó tự động ghi một dòng vào Google Sheet. Mục đích: không bỏ sót việc ghi chú chi tiêu.

## 2. Công nghệ
- Kotlin + Jetpack Compose, Material 3, giao diện tiếng Việt
- minSdk 26, targetSdk mới nhất
- Room (lưu giao dịch cục bộ), WorkManager (đồng bộ nền, retry khi mất mạng), DataStore/EncryptedSharedPreferences (lưu cấu hình)
- App chỉ dùng cho cá nhân, cài trực tiếp bằng APK, không đưa lên Google Play

## 3. Nguồn dữ liệu: đọc notification
- Dùng NotificationListenerService để đọc thông báo từ các app: TPBank Mobile, Techcombank (F@st Mobile/Techcombank Mobile), MoMo. Hãy tự tìm package name chính xác của từng app; nếu không chắc, cho tôi một màn hình Cài đặt để tự thêm/bớt package name.
- Chỉ xử lý thông báo từ danh sách package đã chọn, bỏ qua mọi app khác.
- Thiết kế parser theo dạng plugin: mỗi ngân hàng một lớp parser riêng (interface BankParser), dễ thêm ngân hàng mới sau này. Trích xuất: số tiền, loại (thu/chi), số dư sau giao dịch (nếu có), nội dung chuyển khoản/người nhận, thời gian.
- Chống trùng: tạo hash từ (nguồn + số tiền + thời gian + nội dung) để một giao dịch không bị ghi 2 lần.
- Có danh mục "Chuyển nội bộ" (ví dụ nạp tiền từ ngân hàng vào MoMo sinh ra 2 thông báo) để tôi đánh dấu và không tính vào chi tiêu thực.
- Nếu parser không đọc được thông báo của app ngân hàng, vẫn lưu lại bản thô ở trạng thái "chưa parse được" để tôi gửi mẫu cho bạn sửa parser.

## 4. Nhập nhanh khi có giao dịch
- Khi phát hiện giao dịch mới, hiện notification (heads-up) của chính app, có số tiền, loại thu/chi, và nút hành động để mở màn hình nhập nhanh. Lưu ý Android 10+ chặn việc tự mở Activity từ nền, nên dùng notification + full-screen intent/action đúng cách.
- Màn hình nhập nhanh: hiển thị số tiền + nguồn, các chip danh mục để bấm 1 chạm (Ăn uống, Đi lại, Hóa đơn, Mua sắm, Giải trí, Sức khỏe, Lương, Chuyển nội bộ, Khác…), một ô ghi chú tùy chọn, nút Lưu. Danh mục có thể chỉnh sửa trong Cài đặt.
- Gợi ý danh mục tự động dựa trên lịch sử (cùng người nhận/cùng nội dung trước đó thì đề xuất lại danh mục cũ).
- Giao dịch chưa được phân loại nằm trong danh sách "Chờ phân loại" ở màn hình chính, kèm số lượng trên badge; nhắc lại nhẹ nhàng nếu để quá lâu.

## 5. Đồng bộ Google Sheet (dùng Google Apps Script Web App)
- Hãy viết cho tôi đoạn Google Apps Script hoàn chỉnh (doPost) để gắn vào Google Sheet của tôi, nhận JSON và thêm một dòng mới. Có kiểm tra secret token để người lạ không ghi được. Kèm hướng dẫn từng bước cách tạo script, deploy Web App và lấy URL (cho người chưa từng làm).
- Cột trong Sheet: ID giao dịch | Ngày giờ | Nguồn (TPBank/Techcombank/MoMo) | Loại (Thu/Chi) | Số tiền | Số dư sau GD | Danh mục | Ghi chú | Nội dung gốc.
- App lưu vào Room trước, sau đó WorkManager đẩy lên Sheet (retry có backoff khi mất mạng). Dùng ID giao dịch để script không ghi trùng dòng.
- Màn hình Cài đặt cho tôi dán URL Web App + token, có nút "Gửi thử 1 dòng".

## 6. Chạy nền ổn định (rất quan trọng)
- Màn hình hướng dẫn lần đầu (onboarding) dẫn tôi bật: quyền truy cập thông báo, quyền hiển thị thông báo (Android 13+), tắt tối ưu pin cho app, cho phép tự khởi động. Lưu ý app cài từ APK trên Android 13+ có thể cần bước "Cho phép cài đặt bị hạn chế" trước khi bật quyền đọc thông báo; hãy hướng dẫn rõ.
- Có chỉ báo trạng thái trên màn hình chính: đang lắng nghe / đã mất quyền, để tôi biết khi app ngừng hoạt động.

## 7. Màn hình chính
- Danh sách giao dịch gần đây (lọc theo nguồn, thu/chi, đã/chưa phân loại)
- Tổng thu/chi trong tháng, tổng theo danh mục (đơn giản)
- Có thể sửa danh mục/ghi chú của giao dịch cũ và đồng bộ lại lên Sheet
- Màn hình "Nhật ký thông báo thô" (chế độ debug) để tôi xem nội dung notification gốc nhận được từ từng app

## 8. Bảo mật & quyền riêng tư
- Không lưu số tài khoản đầy đủ, chỉ lưu những gì cần thiết (số tiền, nội dung, thời gian, nguồn)
- Chỉ dùng quyền cần thiết; không có analytics hay gửi dữ liệu đi đâu ngoài URL Apps Script của tôi
- Token lưu trong bộ nhớ mã hóa

## 9. Cách làm việc: chia thành các mốc, KHÔNG làm một lần
Sau mỗi mốc, hãy dừng lại, tóm tắt, hướng dẫn tôi build + cài + test, rồi chờ tôi phản hồi:
- Mốc 1: Khung dự án + NotificationListener + màn hình "Nhật ký thông báo thô" (để tôi thu thập mẫu notification thật từ TPBank/Techcombank/MoMo).
- Mốc 2: Parser cho từng ngân hàng (dựa trên mẫu thật tôi gửi) + lưu Room + chống trùng.
- Mốc 3: Notification nhắc + màn hình nhập nhanh + danh sách "Chờ phân loại".
- Mốc 4: Apps Script + đồng bộ Google Sheet bằng WorkManager.
- Mốc 5: Onboarding quyền/pin, màn hình chính, thống kê, hoàn thiện.

Cuối cùng hãy hướng dẫn tôi cách xuất file APK và cài lên điện thoại Android thật. Hãy bắt đầu với Mốc 1.