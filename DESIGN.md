# DESIGN — Hệ Thống Giao Diện Anime Modular Token & WebDevStudio

> Triết lý: **Mỗi bản thiết kế là một tác phẩm nghệ thuật có kỷ luật kỹ thuật.**
> Không dùng nền đen tuyệt đối `#000000`, không lạm dụng bóng phát sáng neon rẻ tiền, luôn giữ khoảng thở sạch, vùng chạm tối thiểu `48dp`, và kiểm soát độ tương phản chữ theo chuẩn WCAG 2.1 (`>= 4.5:1`).

---

## 1. Kiến trúc 2 Lớp Độc Lập + 5 Trục Mô-đun ("Full Topping")

Mọi thành phần giao diện Compose đọc duy nhất từ `LocalAnimeDesignTokens` (`@Immutable`), tách rời hoàn toàn **Hình thức (Style Engine)** và **Sắc thái (Bảng màu)** để người dùng phối chéo tự do hoặc tinh chỉnh sang chế độ **Tự thiết kế**.

### 1.1. Năm Trục Thiết Kế Độc Lập
| Trục | Giá trị | Ý nghĩa thị giác |
|---|---|---|
| **Chất liệu bề mặt** (`SurfaceMaterial`) | `FANTASY_GUILD` · `SEANIME_GLASS` · `DOKI_FLAT` · `ZENLESS_BLOCK` | Giấy da/ánh kim sâu · Kính mờ tôn ảnh nền · Phẳng dịu mắt đọc code · Khối đặc tương phản cao |
| **Hình khối** (`ShapeGeometry`) | `STANDARD` (12dp) · `SOFT` (18dp) · `SHARP` (4dp) · `PHANTOM_CUT` (vát góc) | Cân bằng · Mềm mại · Góc cạnh sắc · Vát chéo cá tính kiểu Persona |
| **Kiểu viền** (`BorderStyle`) | `GILDED_HAIRLINE` · `STREET_BOLD` · `TECH_HAIRLINE` · `BORDERLESS` | Viền mảnh ánh kim 1dp · Viền đậm streetwear 2.5dp · Viền kỹ thuật mảnh 1dp · Không viền |
| **Bộ chữ** (`TypographyStyle`) | `MODERN` · `FANTASY_SERIF` · `MONOSPACE` | Sans hiện đại · Tiêu đề Serif cổ điển + thân Sans · Monospace kỹ thuật |
| **Mật độ** (`LayoutDensity`) | `SPACIOUS` · `BALANCED` · `COMPACT` | Thoáng rộng · Cân bằng · Gọn chặt cho thao tác chuyên sâu |

### 1.2. Sáu Style Engine (Preset đặt lên 5 trục)
1. **`fantasy_guild` (Mặc định — Re:Zero × KonoSuba):** `FANTASY_GUILD` + `STANDARD (12dp)` + `GILDED_HAIRLINE (1dp)` + `FANTASY_SERIF` + `BALANCED`. Thanh lịch, viền mảnh ánh vàng cổ điển, chiều sâu ấm áp, tuyệt đối không neon rẻ tiền.
2. **`seanime_glass`:** `SEANIME_GLASS` + `SOFT (16dp)` + `TECH_HAIRLINE (1dp)` + `MODERN` + `SPACIOUS`. Kính mờ sạch, độ mờ thẻ thấp hơn để tôn ảnh/GIF nền.
3. **`zenless_street`:** `ZENLESS_BLOCK` + `SHARP (6dp)` + `STREET_BOLD (2.5dp)` + `MODERN` + `BALANCED`. Viền đậm, khối nét căng, năng lượng đường phố.
4. **`phantom_slash`:** `ZENLESS_BLOCK` + `PHANTOM_CUT (12dp)` + `STREET_BOLD (2dp)` + `MODERN` + `COMPACT`. Thẻ vát góc chéo sắc sảo.
5. **`hermes_console`:** `DOKI_FLAT` + `SHARP (4dp)` + `TECH_HAIRLINE (1dp)` + `MONOSPACE` + `COMPACT`. Tối giản kỹ thuật, bảng điều khiển thuần chất.
6. **`doki_studio`:** `DOKI_FLAT` + `STANDARD (12dp)` + `BORDERLESS (0dp)` + `MODERN` + `SPACIOUS`. Dịu mắt, phân tầng bằng sắc độ bề mặt, tối ưu đọc code dài.

> Khi người dùng thay đổi bất kỳ trục hoặc thanh trượt nào khác preset, hệ thống tự động chuyển sang **`custom` (Tự thiết kế)** và cho phép đặt tên lưu thành Preset riêng, Xuất/Nhập JSON, hoặc Xuất `theme.css`.

---

## 2. Sáu Bảng Màu Anime + Sáng Giấy Da + Hút Màu Động

| ID | Tên tiếng Việt | Cảm hứng | Nền (`background`) | Thẻ (`surface`) | Chữ (`onSurface`) | Nhấn (`accent`) | Phụ (`secondary`) | Lỗi (`error`) |
|---|---|---|---|---|---|---|---|---|
| `sunset_blessing` | **Phước Lành Hoàng Hôn** *(Mặc định)* | Re:Zero × KonoSuba | `#12101E` | `#1C1830` | `#ECEAF6` | `#E6B86A` | `#5CC8FF` | `#E05A6D` |
| `parchment_light` | **Sáng Giấy Da** *(Biến thể sáng)* | Re:Zero × KonoSuba | `#F6EFE2` | `#EFE5D3` | `#2B2118` | `#B87D2B` | `#2E6F95` | `#C0394D` |
| `silent_galaxy` | **Ngân Hà Tĩnh Lặng** | Frieren | `#0F1619` | `#172227` | `#EBF4F2` | `#72D6B8` | `#94C5E8` | `#E06C75` |
| `neon_night` | **Phố Đêm Rực Rỡ** | Cyberpunk Edgerunners | `#0D0E15` | `#171926` | `#F3F4F8` | `#F3E600` | `#FF2A6D` | `#FF4D6D` |
| `cursed_ink` | **Mực Chú Thuật** | Jujutsu Kaisen | `#0B0C14` | `#141624` | `#EAEFF7` | `#38BDF8` | `#A855F7` | `#F43F5E` |
| `twilight_letter` | **Thư Tay Hoàng Hôn** | Violet Evergarden | `#141C2B` | `#1E293D` | `#F0EDE6` | `#D4AF6A` | `#5FB3A2` | `#D96B6B` |
| `phantom_knight` | **Hiệp Sĩ Bóng Đêm** | Persona 5 | `#0A0A0D` | `#16161C` | `#F8FAFC` | `#E60012` | `#CBD5E1` | `#FF3B47` |

- **Chế độ Tự hút màu từ ảnh/GIF nền:** Ghi đè màu nhấn/bề mặt bằng bảng màu trích xuất cục bộ (nếu chưa có ảnh sẽ tự fallback an toàn về bảng màu đang chọn).
- **Kiểm tra độ tương phản trực tiếp:** Khi người dùng nhập mã HEX màu nhấn, hệ thống tính tỷ lệ tương phản WCAG 2.1 với chữ/nền và hiện cảnh báo ngay nếu `< 4.5:1`.

---

## 3. Hiệu Năng 60fps & Quy Chuẩn UX

- **CompositionLocal phân tách:** State `@Immutable` cấp qua `LocalAnimeDesignTokens`. Màn Cài đặt ghim **Khung xem thử trực tiếp (Live Mini-Preview)** trên đầu màn hình, dùng chính `AnimeTheme` cục bộ cho khối xem thử để kéo slider 60fps không gây recompose toàn app.
- **Công tắc Giảm hiệu ứng:** Tắt animation chuyển cảnh/blur nặng cho máy yếu hoặc tiết kiệm pin.
- **Vùng chạm tối thiểu `48dp`** trên mọi nút, chip, công tắc và thanh công cụ WebDevStudio; khoảng cách giữa các mục chạm `>= 8dp`.
- **Loại bỏ hoàn toàn Chibi:** Không còn mascot/overlay Chibi để giữ không gian làm việc gọn gàng, nghệ thuật và không che khuất nội dung.

---

## 4. Kiến Trúc Giao Diện WebDevStudio

- **Đồng bộ hoàn toàn với Style Engine + Bảng màu hiện hành.**
- **Thanh trạng thái gọn trên cùng:** Tên tệp `.html` hoặc thư mục đang chạy, nút chọn nhanh tệp/thư mục, huy hiệu đếm lỗi đỏ (JS/CSS/Mạng) và nút 1 chạm **"Copy báo lỗi cho AI"**.
- **3 Tab chuyển nhanh:** `Xem trước` · `Mã nguồn` · `Nhật ký lỗi`.
- **Thanh công cụ 1 tay phía dưới (thumb-zone, nút `>= 48dp`):**
  - Chuyển khung xem: `Điện thoại 390` · `Tablet 768` · `Desktop 1280` · `Toàn màn`.
  - Xoay ngang/dọc, bật/tắt **Lưới căn lề** (grid overlay), thanh zoom (`50%–200%`), **Reload cứng**, bật/tắt **Eruda DevTools**.
