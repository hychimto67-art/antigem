# CLEANUP NOTES — Dọn bỏ hệ thống Chibi cũ (dành cho @coder)

Theo thiết kế mới trong `DESIGN.md`, toàn bộ tính năng Chibi đã được loại bỏ để giữ không gian làm việc gọn gàng và tập trung. `@coder` vui lòng dọn các tệp và tham chiếu sau khi nối hệ thống UI mới:

## 1. Xóa hoàn toàn các tệp Chibi cũ
- `app/src/main/java/ai/antigem/ui/anime/ChibiOverlay.kt`
- `app/src/main/java/ai/antigem/ui/anime/ChibiStateCoordinator.kt`

## 2. Gỡ tham chiếu Chibi khỏi các tệp hiện có
- `app/src/main/java/ai/antigem/MainActivity.kt`: gỡ `ChibiOverlay`, `ChibiStateCoordinator` và các import liên quan trong root `Box`.
- `app/src/main/java/ai/antigem/theme/AnimeThemeEngine.kt`: gỡ các field/pref liên quan tới Chibi (`chibiEnabled`, quick actions của Chibi) hoặc chuyển sang cài đặt `AnimeThemeRepositoryContract` mới.
- `app/src/main/java/ai/antigem/ui/settings/AnimeStudioPage.kt`: thay thế bằng `AnimeThemeSettingsScreen` mới trong `ai.antigem.ui.settings.anime`.
- `app/src/main/assets/i18n/en.json`: gỡ các khóa i18n cũ liên quan đến `chibi_*` sau khi hoàn tất gỡ khỏi UI (đảm bảo `generateStrings` không báo lỗi tham chiếu).

## 3. Điểm nối hợp đồng mới cho @coder
- Triển khai `AnimeThemeRepositoryContract` + `AnimeThemeActions` (`ai.antigem.anime.contract.AnimeThemeContract`) để lưu cấu hình, chạy SAF picker ảnh/GIF/JSON, xuất `theme.css`, và hút bảng màu động trên `Dispatchers.IO`.
- Triển khai `WebDevStateProvider` + `WebDevActions` (`ai.antigem.anime.contract.WebDevContract`) và truyền `WebView` thật vào slot `webViewPreviewContent` của `WebDevStudioScreen`.
