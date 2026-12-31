# CHANGELOG - Lịch Việt Cá Nhân (LichVietAndroid)

## v2.5.3 (versionCode: 8) - 2026-12-31
- **Sửa lỗi**: Gỡ bỏ cờ `.setSilent(true)` trên thông báo tờ lịch màn hình khóa (`LockScreenCalendarHelper.kt`) — nguyên nhân khiến OxygenOS/ColorOS tự động đẩy thông báo vào nhóm *Im lặng (chỉ hiển thị trong ngăn thông báo)* và ẩn khỏi màn hình khóa dù đã bật quyền **Màn hình khóa**.
- Vẫn giữ tắt chuông và rung ở cấu hình kênh thông báo (`setSound(null, null)`, `enableVibration(false)`).

## v2.5.2 (versionCode: 7) - 2026-12-31
- **Cải tiến**: Nâng cấp `AppUpdater.kt` trả về `UpdateCheckResult` chi tiết khi bấm **Kiểm tra cập nhật (GitHub)** trong Cài đặt.
- Hiển thị rõ số phiên bản đang cài vs. phiên bản mới nhất trên GitHub, hoặc báo đúng mã lỗi (`HTTP 404` repo Private, `HTTP 403` vượt giới hạn API, lỗi mạng, thiếu file APK) thay vì im lặng báo đã mới nhất.

## v2.5.1 (versionCode: 6) - 2026-12-31
- **Sửa lỗi**: Khắc phục tình trạng **tờ lịch không hiển thị trên màn hình khóa** trên Android 14/15 (đặc biệt OnePlus/OxygenOS, ColorOS, Samsung).
- Đổi kênh thông báo màn hình khóa sang ID mới `lich_viet_lockscreen_calendar_v2` với mức `IMPORTANCE_DEFAULT` + `setSilent(true)` (không tiếng, không rung) và tự xóa kênh `IMPORTANCE_LOW` cũ.

## v2.5.0 (versionCode: 5) - 2026-12-31
- **Mới**: Tích hợp **tự động kiểm tra, thông báo và tải về cập nhật trực tiếp từ GitHub Releases** (`AppUpdater.kt`, `UpdateAvailableDialog`, `FileProvider`, quyền `REQUEST_INSTALL_PACKAGES`).
- Cập nhật workflow `.github/workflows/build-apk.yml` tự động đọc `versionName`, phát hành **GitHub Release** kèm file APK theo phiên bản (`LichVietCaNhan-v<ver>.apk`), và tự động khôi phục chữ ký cố định nếu cấu hình Secret `DEBUG_KEYSTORE_BASE64`.
- Tự kiểm tra bản mới khi mở app và qua `DailyNotificationWorker` chạy nền; thêm nút **Kiểm tra cập nhật (GitHub)** trong phần **Cài đặt**.
- Bật `buildConfig = true` và cập nhật nhãn phiên bản `v2.5.0`.

## v2.4.0 (versionCode: 4) - 2026-12-31
- **Mới**: Thêm **3 nút lật tờ lịch bằng tay** (`◀ Trước`, `Hôm nay`, `Sau ▶`) ngay trên tờ lịch mở rộng ở màn hình khóa.
- Bấm lật ngày trực tiếp trên màn hình khóa qua `BroadcastReceiver` nội bộ (không cần mở khóa máy), hiển thị nhãn độ lệch ngày (`+1n`, `-2n`) khi đang xem ngày khác và tự động quay về hôm nay khi sang 00:00 ngày mới hoặc khi bấm `Về hôm nay`.
- Chỉ hiển thị thời tiết thời gian thực khi đang xem đúng ngày hôm nay để tránh nhầm lẫn với các ngày khác.
- Cập nhật nhãn phiên bản `v2.4.0` trong hộp thoại Cài đặt.

## v2.3.0 (versionCode: 3) - 2026-12-30
- **Mới**: Thêm chức năng **hiển thị tờ lịch ngày trên màn hình khóa** (`LockScreenCalendarHelper`, `LockScreenCalendarReceiver`, kênh thông báo `CHANNEL_LOCKSCREEN` không phát tiếng/không rung, `VISIBILITY_PUBLIC`).
- Hỗ trợ 2 chế độ hiển thị: **thu gọn** (badge thứ/ngày + Dương lịch + Âm lịch/Tiết khí + thời tiết) và **mở rộng** (dạng tờ lịch xé truyền thống với ngày Dương lớn, Âm lịch, Can Chi, Tiết khí, Giờ tốt/ngày lễ/nhắc nhở đầu tiên).
- Tự động lật tờ lịch khi sang ngày mới (`DATE_CHANGED`, `TIME_SET`, `TIMEZONE_CHANGED`, `BOOT_COMPLETED`) và đồng bộ thời tiết từ bộ nhớ cache cục bộ (không tốn thêm pin/mạng).
- Thêm công tắc bật/tắt **Tờ lịch trên màn hình khóa** và nút **Cập nhật ngay** trong phần **Cài đặt**.
- Hiển thị thông tin phiên bản `v2.3.0` trong hộp thoại Cài đặt.

## v2.2.0 (2026-12-10)
- Tích hợp thời tiết thời gian thực từ Open-Meteo API (cache 30 phút), mặc định **Xã Vạn An, Nghệ An** kèm hộp thoại tìm kiếm/đổi vị trí (`WeatherLocationDialog`).
- Thiết kế lại icon lịch (Widget 1×1 & Header): Thứ / `DD-MM` Dương / `DD/MM AL` Âm.
- Ẩn header ngày lặp lại ở chế độ xem **Ngày** mặc định để tối ưu diện tích hiển thị tờ lịch.

## v2.1.0 (2026-12-09)
- Thêm tab **Phong thủy**: Xem ngày tốt theo mục đích & khoảng thời gian, con số hợp tuổi/ngày, kho bài **Văn khấn** truyền thống.
- Chuyển chế độ xem mặc định sang **Tờ lịch ngày**.

## v2.0.0
- Bản nâng cấp giao diện Chi tiết ngày, 24 Tiết khí, Giờ Hoàng Đạo, checklist trong ngày, widget 4×2 & 4×4, nhắc trước 1/3/7 ngày, báo thức quan trọng, Dark Mode, cỡ chữ lớn, khóa PIN/vân tay, tự động sao lưu JSON.
