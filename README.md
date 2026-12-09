# Lịch Việt Cá Nhân v2.0 (Android — Kotlin + Jetpack Compose)

Ứng dụng lịch cá nhân Android ngoại tuyến (offline) hiển thị song song **Dương lịch & Âm lịch Việt Nam (UTC+7)** với đầy đủ các tính năng nâng cao:

- **3 chế độ xem:** Tháng, Tuần và **Chi tiết theo ngày** (Can Chi, 24 Tiết khí, Giờ Hoàng Đạo, ngày lễ, nhắc nhở, Checklist việc cần làm theo ngày).
- **Nhắc nhở Dương lịch & Âm lịch thông minh:** Nhắc trước 1/3/7 ngày, tự động dời ngày 30 sang 29 khi gặp tháng Âm thiếu, tùy chọn tháng nhuận, lặp linh hoạt (hàng ngày, hàng tuần, 2 tuần/lần, T2-4-6, hàng tháng, ngày làm việc cuối tháng, hàng năm), phân loại màu sắc, tìm kiếm nhanh và chuông báo thức riêng cho việc quan trọng.
- **3 Widget màn hình chính:** Icon ngày động 1×1 (chuẩn 54dp), Widget 4×2 (hôm nay + nhắc nhở), Widget 4×4 (lịch tháng + lễ sắp tới).
- **Giao diện & Bảo mật:** Chủ đề tự động theo mùa/lễ/Tết, Chế độ Nền tối (Dark Mode), cỡ chữ lớn cho người lớn tuổi, khóa ứng dụng bằng PIN/vân tay, tự động sao lưu cục bộ `.json` và nhập/xuất `.ics` / `.json`.
- **Công cụ tra cứu:** Chuyển đổi Âm ↔ Dương, đếm số ngày giữa 2 mốc, đếm ngược sự kiện, lịch nghỉ lễ chính thức theo năm.

## Biên dịch thành APK
- **GitHub Actions:** Đẩy thư mục `LichVietAndroid` lên nhánh `main` → vào tab **Actions** tải `LichVietCaNhan-debug-apk`.
- **Android Studio:** Mở thư mục `LichVietAndroid` → **Build → Build APK(s)**.
- **PowerShell:** Đặt `build_apk.ps1` vào thư mục này và chạy `powershell -ExecutionPolicy Bypass -File .\build_apk.ps1`.
