package ai.antigem.anime

/**
 * Toàn bộ chuỗi giao diện tiếng Việt cho Hệ thống Giao diện Anime & WebDevStudio.
 * Tập trung tại một nơi để giữ văn phong tự nhiên, nhất quán và không trộn tiếng Anh thừa.
 */
object AnimeStrings {

    // --- Tiêu đề chung ---
    const val SETTINGS_TITLE = "Xưởng Giao Diện"
    const val SETTINGS_SUBTITLE = "Tùy biến phong cách, sắc màu và chất liệu theo gu riêng"
    const val MODE_CUSTOM = "Tự thiết kế"
    const val BADGE_DEFAULT = "Mặc định"
    const val BADGE_ACTIVE = "Đang dùng"

    // --- Khung xem thử trực tiếp ---
    const val LIVE_PREVIEW_TITLE = "Xem thử trực tiếp"
    const val LIVE_PREVIEW_COLLAPSE = "Thu gọn"
    const val LIVE_PREVIEW_EXPAND = "Mở rộng"
    const val LIVE_PREVIEW_ASSISTANT = "Trợ lý AntiGem"
    const val LIVE_PREVIEW_SAMPLE_MSG = "Hội quán đã sẵn sàng. Mọi nét viền và chữ đều dịu mắt, sắc nét."
    const val LIVE_PREVIEW_SAMPLE_CODE = "val theme = AnimeGuild.blessing()"
    const val LIVE_PREVIEW_ACTION_PRIMARY = "Áp dụng"
    const val LIVE_PREVIEW_ACTION_SECONDARY = "Chi tiết"

    // --- 6 Style Engine ---
    const val SECTION_STYLE_ENGINE = "Phong cách kiến trúc"
    const val SECTION_STYLE_ENGINE_DESC = "Chọn nhanh một bố cục chuẩn hoặc tinh chỉnh lẻ bên dưới"

    const val STYLE_FANTASY_GUILD = "Hội Quán Giả Tưởng"
    const val STYLE_FANTASY_GUILD_DESC = "Thanh lịch, viền mảnh ánh vàng cổ điển, bo góc 12dp"

    const val STYLE_SEANIME_GLASS = "Kính Mờ Seanime"
    const val STYLE_SEANIME_GLASS_DESC = "Lớp kính trong trẻo, tôn trọn ảnh và GIF nền"

    const val STYLE_ZENLESS_STREET = "Phố Thị Zenless"
    const val STYLE_ZENLESS_STREET_DESC = "Viền đậm cá tính, hình khối sắc nét căng tràn"

    const val STYLE_PHANTOM_SLASH = "Nhát Cắt Phantom"
    const val STYLE_PHANTOM_SLASH_DESC = "Thẻ vát góc chéo mạnh mẽ, nhịp điệu tương phản"

    const val STYLE_HERMES_CONSOLE = "Bảng Điều Khiển Hermes"
    const val STYLE_HERMES_CONSOLE_DESC = "Viền mảnh kỹ thuật kết hợp chữ đều rộng"

    const val STYLE_DOKI_STUDIO = "Phòng Đọc Doki"
    const val STYLE_DOKI_STUDIO_DESC = "Bề mặt phẳng dịu mắt, tối ưu đọc mã nguồn lâu dài"

    // --- 6 Bảng màu Anime + Sáng Giấy Da + Hút màu động ---
    const val SECTION_PALETTE = "Bảng màu Anime"
    const val SECTION_PALETTE_DESC = "Phối chéo tự do với mọi phong cách kiến trúc"

    const val PALETTE_SUNSET_BLESSING = "Phước Lành Hoàng Hôn"
    const val PALETTE_SUNSET_BLESSING_SUB = "Re:Zero × KonoSuba · Tối cổ điển"

    const val PALETTE_PARCHMENT_LIGHT = "Sáng Giấy Da"
    const val PALETTE_PARCHMENT_LIGHT_SUB = "Re:Zero × KonoSuba · Sáng ấm áp"

    const val PALETTE_SILENT_GALAXY = "Ngân Hà Tĩnh Lặng"
    const val PALETTE_SILENT_GALAXY_SUB = "Frieren · Thanh tĩnh ngọc bích"

    const val PALETTE_NEON_NIGHT = "Phố Đêm Rực Rỡ"
    const val PALETTE_NEON_NIGHT_SUB = "Edgerunners · Vàng chanh & đỏ hồng"

    const val PALETTE_CURSED_INK = "Mực Chú Thuật"
    const val PALETTE_CURSED_INK_SUB = "Jujutsu Kaisen · Lam sáng & tím sâu"

    const val PALETTE_TWILIGHT_LETTER = "Thư Tay Hoàng Hôn"
    const val PALETTE_TWILIGHT_LETTER_SUB = "Violet Evergarden · Vàng đồng & ngọc lam"

    const val PALETTE_PHANTOM_KNIGHT = "Hiệp Sĩ Bóng Đêm"
    const val PALETTE_PHANTOM_KNIGHT_SUB = "Persona 5 · Đỏ thẫm & trắng tuyết"

    const val DYNAMIC_PALETTE_TITLE = "Tự hút màu từ ảnh/GIF nền"
    const val DYNAMIC_PALETTE_DESC = "Tự phối sắc theo ảnh nền hiện tại; tự quay về bảng màu đã chọn nếu chưa có ảnh"

    // --- 5 Trục Thiết Kế Mô-đun ---
    const val SECTION_MODULAR_AXES = "5 Trục Thiết Kế Mô-đun"
    const val SECTION_MODULAR_AXES_DESC = "Chỉnh bất kỳ trục nào để chuyển sang chế độ Tự thiết kế"

    const val AXIS_MATERIAL = "Chất liệu bề mặt"
    const val MATERIAL_FANTASY = "Giả tưởng"
    const val MATERIAL_GLASS = "Kính mờ"
    const val MATERIAL_FLAT = "Phẳng dịu"
    const val MATERIAL_BLOCK = "Khối đậm"

    const val AXIS_SHAPE = "Hình khối"
    const val SHAPE_STANDARD = "Bo chuẩn"
    const val SHAPE_SOFT = "Bo mềm"
    const val SHAPE_SHARP = "Vuông sắc"
    const val SHAPE_PHANTOM_CUT = "Vát góc"

    const val AXIS_BORDER = "Kiểu viền"
    const val BORDER_GILDED = "Ánh kim"
    const val BORDER_BOLD = "Viền đậm"
    const val BORDER_TECH = "Mảnh kỹ thuật"
    const val BORDER_NONE = "Không viền"

    const val AXIS_TYPOGRAPHY = "Bộ chữ"
    const val FONT_MODERN = "Hiện đại"
    const val FONT_FANTASY_SERIF = "Fantasy Serif"
    const val FONT_MONOSPACE = "Monospace"

    const val AXIS_DENSITY = "Mật độ bố cục"
    const val DENSITY_SPACIOUS = "Thoáng"
    const val DENSITY_BALANCED = "Cân bằng"
    const val DENSITY_COMPACT = "Gọn"

    // --- Ảnh nền, thanh trượt & hiệu ứng ---
    const val SECTION_WALLPAPER = "Ảnh nền & Chất liệu"
    const val BTN_PICK_IMAGE = "Chọn ảnh tĩnh"
    const val BTN_PICK_GIF = "Chọn ảnh động GIF"
    const val BTN_CLEAR_WALLPAPER = "Gỡ nền"
    const val WALLPAPER_NONE = "Chưa chọn ảnh nền cục bộ"
    const val WALLPAPER_IMAGE_ACTIVE = "Đang dùng ảnh tĩnh cục bộ"
    const val WALLPAPER_GIF_ACTIVE = "Đang dùng ảnh động GIF cục bộ"

    const val SLIDER_SCRIM = "Độ tối lớp phủ"
    const val SLIDER_BLUR = "Độ mờ ảnh nền"
    const val SLIDER_SURFACE_OPACITY = "Độ mờ thẻ nội dung"
    const val SLIDER_CORNER_RADIUS = "Độ bo góc"
    const val SLIDER_BORDER_WIDTH = "Độ dày viền"
    const val SLIDER_FONT_SCALE = "Cỡ chữ giao diện"

    const val REDUCE_MOTION_TITLE = "Giảm hiệu ứng"
    const val REDUCE_MOTION_DESC = "Tắt chuyển động mượt và làm mờ nặng để tiết kiệm pin cho máy yếu"

    // --- Màu nhấn tự chọn & Kiểm tra tương phản ---
    const val SECTION_CUSTOM_ACCENT = "Màu nhấn tự chọn (HEX)"
    const val CUSTOM_ACCENT_HINT = "Ví dụ: #E6B86A"
    const val CUSTOM_ACCENT_CLEAR = "Dùng màu của bảng"
    const val CUSTOM_ACCENT_INVALID = "Mã màu chưa hợp lệ (nhập dạng #RRGGBB)"
    const val CONTRAST_OK_PREFIX = "Độ tương phản tốt"
    const val CONTRAST_WARN_TITLE = "Cảnh báo khó đọc"
    const val CONTRAST_WARN_BODY = "Độ tương phản thấp hơn chuẩn 4.5:1. Hãy chọn tông sáng hơn hoặc đậm hơn để chữ rõ nét."

    // --- Preset cá nhân & Xuất nhập ---
    const val SECTION_PRESETS = "Preset cá nhân & Chia sẻ"
    const val BTN_SAVE_PRESET = "Lưu preset riêng"
    const val BTN_EXPORT_JSON = "Xuất JSON"
    const val BTN_IMPORT_JSON = "Nhập JSON"
    const val BTN_EXPORT_CSS = "Xuất theme.css cho web"
    const val BTN_RESET_FANTASY = "Đặt lại mặc định Fantasy"
    const val PRESETS_EMPTY = "Chưa có preset cá nhân nào được lưu"
    const val DIALOG_SAVE_PRESET_TITLE = "Đặt tên preset riêng"
    const val DIALOG_SAVE_PRESET_HINT = "Ví dụ: Hội Quán Đêm Mưa"
    const val BTN_SAVE = "Lưu"
    const val BTN_CANCEL = "Hủy"
    const val BTN_DELETE = "Xóa"

    // --- WebDevStudio ---
    const val WEBDEV_TITLE = "Xưởng Web Di Động"
    const val WEBDEV_NO_PROJECT = "Chưa chọn tệp HTML hoặc thư mục dự án"
    const val WEBDEV_PICK_HTML = "Chọn tệp .html"
    const val WEBDEV_PICK_FOLDER = "Chọn thư mục"
    const val WEBDEV_SERVER_RUNNING = "Đang chạy cục bộ"
    const val WEBDEV_SERVER_STOPPED = "Đang dừng"

    const val WEBDEV_TAB_PREVIEW = "Xem trước"
    const val WEBDEV_TAB_SOURCE = "Mã nguồn"
    const val WEBDEV_TAB_ERRORS = "Nhật ký lỗi"

    const val WEBDEV_VP_MOBILE = "Điện thoại 390"
    const val WEBDEV_VP_TABLET = "Tablet 768"
    const val WEBDEV_VP_DESKTOP = "Desktop 1280"
    const val WEBDEV_VP_FULL = "Toàn màn"

    const val WEBDEV_ROTATE_PORTRAIT = "Dọc"
    const val WEBDEV_ROTATE_LANDSCAPE = "Ngang"
    const val WEBDEV_GRID_LABEL = "Lưới căn lề"
    const val WEBDEV_HARD_RELOAD = "Reload cứng"
    const val WEBDEV_ERUDA = "Eruda DevTools"
    const val WEBDEV_COPY_ERRORS_AI = "Copy báo lỗi cho AI"
    const val WEBDEV_CLEAR_ERRORS = "Xóa nhật ký"
    const val WEBDEV_NO_ERRORS_TITLE = "Không có lỗi nào"
    const val WEBDEV_NO_ERRORS_DESC = "Mọi kịch bản JS, kiểu CSS và yêu cầu mạng đều đang ổn định."
    const val WEBDEV_NO_SOURCE_TITLE = "Chưa có mã nguồn để hiển thị"
    const val WEBDEV_NO_SOURCE_DESC = "Hãy chọn một tệp .html lẻ hoặc thư mục dự án ở thanh trên."
    const val WEBDEV_PREVIEW_PLACEHOLDER = "Khung xem trước sẽ hiển thị tại đây khi kết nối WebView"

    const val WEBDEV_ERR_JS = "Lỗi JS"
    const val WEBDEV_ERR_CSS = "Lỗi CSS"
    const val WEBDEV_ERR_NETWORK = "Lỗi mạng"
    const val WEBDEV_ZOOM_OUT = "Thu nhỏ"
    const val WEBDEV_ZOOM_IN = "Phóng to"
    const val WEBDEV_LINE_PREFIX = "Dòng"
}
