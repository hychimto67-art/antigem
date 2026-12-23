package ai.antigem.anime

/**
 * Toàn bộ chuỗi giao diện tiếng Việt cho Hệ thống Anime Fantasy (Re:Zero × KonoSuba)
 * & Phòng Nghiên Cứu Ma Pháp (WebDevStudio).
 */
object AnimeStrings {

    // --- Tiêu đề chung ---
    const val SETTINGS_TITLE = "Xưởng Giao Diện Ma Pháp"
    const val SETTINGS_SUBTITLE = "Hội Quán Axel & Dinh Thự Băng — 100% tài nguyên cục bộ"
    const val MODE_CUSTOM = "Tự tinh chỉnh"
    const val BADGE_DEFAULT = "Mặc định"
    const val BADGE_LIGHT = "Bản Sáng"
    const val BADGE_ACTIVE = "Đang dùng"

    // --- Chuỗi Series ---
    const val SERIES_RE_ZERO = "Re:Zero"
    const val SERIES_KONOSUBA = "KonoSuba"
    const val SERIES_CUSTOM = "Tự chọn"

    // --- 8 Gói Nhân Vật Chủ Đạo + Tự Chọn ---
    const val SECTION_CHARACTERS = "Gói Nhân Vật Chủ Đạo"
    const val SECTION_CHARACTERS_DESC = "8 bảng sắc màu chế tác riêng theo Re:Zero × KonoSuba hoặc tự nạp nhân vật từ máy"

    const val CHAR_EMILIA_NAME = "Emilia"
    const val CHAR_EMILIA_TITLE = "Băng Tinh Linh"
    const val CHAR_EMILIA_RANK = "Bán Tinh Linh · Băng Thạch Anh"

    const val CHAR_REM_NAME = "Rem"
    const val CHAR_REM_TITLE = "Thanh Lam"
    const val CHAR_REM_RANK = "Hầu Gái Dinh Thự · Ánh Lam"

    const val CHAR_BEATRICE_NAME = "Beatrice"
    const val CHAR_BEATRICE_TITLE = "Thư Viện Cấm"
    const val CHAR_BEATRICE_RANK = "Thủ Thư Tinh Linh · Nhung Vàng Cổ"

    const val CHAR_SUBARU_NAME = "Subaru"
    const val CHAR_SUBARU_TITLE = "Ánh Trăng"
    const val CHAR_SUBARU_RANK = "Hiệp Sĩ Đêm Trăng · Hổ Phách"

    const val CHAR_MEGUMIN_NAME = "Megumin"
    const val CHAR_MEGUMIN_TITLE = "Hồng Ma Bộc Phá"
    const val CHAR_MEGUMIN_RANK = "Đại Pháp Sư · Hồng Ma Tộc"

    const val CHAR_AQUA_NAME = "Aqua"
    const val CHAR_AQUA_TITLE = "Thần Điện Nước"
    const val CHAR_AQUA_RANK = "Nữ Thần Thủy Nguyên · Thanh Bích"

    const val CHAR_DARKNESS_NAME = "Darkness"
    const val CHAR_DARKNESS_TITLE = "Giấy Da Hoàng Kim"
    const val CHAR_DARKNESS_RANK = "Thập Tự Hiệp Sĩ · Bản Sáng Giấy Da"

    const val CHAR_KAZUMA_NAME = "Kazuma"
    const val CHAR_KAZUMA_TITLE = "Hội Quán Axel"
    const val CHAR_KAZUMA_RANK = "Mạo Hiểm Giả · Hội Quán Mặc Định"

    const val CHAR_CUSTOM_NAME = "Nhân Vật Của Bạn"
    const val CHAR_CUSTOM_TITLE = "Tự Nạp PNG/GIF"
    const val CHAR_CUSTOM_RANK = "Tách nền cục bộ · Tự hút bảng màu"

    // --- Thẻ Hội Mạo Hiểm Giả & Xem Thử Trực Tiếp ---
    const val LIVE_PREVIEW_TITLE = "Xem thử trực tiếp"
    const val LIVE_PREVIEW_COLLAPSE = "Thu gọn"
    const val LIVE_PREVIEW_EXPAND = "Mở rộng"
    const val GUILD_CARD_HEADER = "THẺ HỘI MẠO HIỂM GIẢ"
    const val GUILD_PORTRAIT_EMPTY = "Chọn ảnh\nPNG / GIF"
    const val GUILD_CHAT_WELCOME_TITLE = "Chào mừng trở lại Hội Quán"
    const val GUILD_CHAT_WELCOME_SUB = "Sẵn sàng nhận nhiệm vụ viết mã, phân tích hay xây trang web ma pháp."
    const val LIVE_PREVIEW_ASSISTANT = "Thủ Thư AntiGem"
    const val LIVE_PREVIEW_SAMPLE_MSG = "Hội quán đã thắp đèn. Viền vàng cổ điển và nét chữ đều dịu mắt, sắc nét."
    const val LIVE_PREVIEW_SAMPLE_CODE = "val pact = AdventurerGuild.seal(character)"
    const val LIVE_PREVIEW_ACTION_PRIMARY = "Áp dụng"
    const val LIVE_PREVIEW_ACTION_SECONDARY = "Chi tiết"

    // --- 3 Biến Thể Khung Fantasy ---
    const val SECTION_FRAME_VARIANT = "Biến Thể Khung Fantasy"
    const val SECTION_FRAME_VARIANT_DESC = "Ba chất liệu chế tác tinh xảo, bo mượt 60fps bằng drawWithCache"

    const val FRAME_AXEL_GUILD = "Hội Quán Axel"
    const val FRAME_AXEL_GUILD_TAG = "KonoSuba"
    const val FRAME_AXEL_GUILD_DESC = "Viền kép ánh vàng cổ điển 1dp, họa tiết góc hội quán, gỗ tối ấm áp"

    const val FRAME_ICE_MANSION = "Dinh Thự Băng"
    const val FRAME_ICE_MANSION_TAG = "Re:Zero"
    const val FRAME_ICE_MANSION_DESC = "Mặt kính sâu ánh pha lê, họa tiết góc tinh thể sắc nét và thanh tao"

    const val FRAME_SEANIME_GLASS = "Kính Mờ Tôn Tranh"
    const val FRAME_SEANIME_GLASS_TAG = "Seanime"
    const val FRAME_SEANIME_GLASS_DESC = "Kính tối trong trẻo tối giản, viền siêu mảnh tôn trọn ảnh nền và nhân vật"

    // --- Nhân Vật Chính Nền (CharacterBackdropLayer) ---
    const val SECTION_CHARACTER_BACKDROP = "Nhân Vật Chính Nền"
    const val SECTION_CHARACTER_BACKDROP_DESC = "Hiển thị ảnh PNG/WebP/GIF thật từ máy ở góc dưới, tự mờ khi gõ phím hay mở WebDevStudio"
    const val BACKDROP_TOGGLE_TITLE = "Hiển thị nhân vật nền"
    const val BACKDROP_TOGGLE_DESC = "Lồng ảnh nhân vật tách nền kèm mặt nạ chuyển sắc mượt vào góc màn hình"
    const val BTN_PICK_CHARACTER_ART = "Chọn ảnh nhân vật (PNG/WebP/GIF)"
    const val BTN_CLEAR_CHARACTER_ART = "Gỡ ảnh nhân vật"
    const val CHARACTER_ART_ACTIVE = "Đã nạp ảnh nhân vật cục bộ"
    const val CHARACTER_ART_EMPTY = "Chưa nạp ảnh nhân vật — bấm chọn ảnh tách nền từ máy"
    const val SLIDER_CHARACTER_OPACITY = "Độ đậm nhân vật"
    const val SLIDER_CHARACTER_SCALE = "Thu phóng nhân vật"
    const val CHARACTER_SIDE_LABEL = "Vị trí góc hiển thị"
    const val CHARACTER_SIDE_RIGHT = "Góc phải dưới"
    const val CHARACTER_SIDE_LEFT = "Góc trái dưới"

    // --- Lớp Hạt Ma Pháp Canvas ---
    const val SECTION_PARTICLES = "Lớp Hạt Ma Pháp"
    const val SECTION_PARTICLES_DESC = "Hiệu ứng Canvas cực nhẹ, tự dừng khi mở bàn phím hoặc WebView"
    const val PARTICLES_TOGGLE_TITLE = "Bật hạt ma pháp nền"
    const val PARTICLES_TOGGLE_DESC = "Hiển thị hiệu ứng đặc trưng theo nhân vật đang chọn ở mức 60fps tiết kiệm pin"
    const val PARTICLE_AUTO = "Theo nhân vật"
    const val PARTICLE_NONE = "Tắt"
    const val PARTICLE_SNOW = "Tinh thể tuyết"
    const val PARTICLE_EMBERS = "Tàn lửa Bộc Phá"
    const val PARTICLE_BUBBLES = "Bọt nước sáng"
    const val PARTICLE_GOLD_DUST = "Bụi vàng cổ thư"

    // --- Trục Tinh Chỉnh Chất Liệu Fantasy ---
    const val SECTION_MODULAR_AXES = "Tinh Chỉnh Chất Liệu & Bố Cục"
    const val SECTION_MODULAR_AXES_DESC = "Giữ chất RPG cổ điển, tùy biến sâu viền, bộ chữ và mật độ hiển thị"

    const val AXIS_MATERIAL = "Chất liệu thẻ"
    const val MATERIAL_AXEL = "Hội quán tối"
    const val MATERIAL_ICE = "Kính dinh thự"
    const val MATERIAL_GLASS = "Kính tôn tranh"
    const val MATERIAL_PARCHMENT = "Giấy da sáng"

    const val AXIS_SHAPE = "Độ bo hình khối"
    const val SHAPE_STANDARD = "Chuẩn 12dp"
    const val SHAPE_SOFT = "Mềm mại"
    const val SHAPE_CRISP = "Sắc gọn"

    const val AXIS_BORDER = "Kiểu viền khung"
    const val BORDER_GILDED = "Viền kép ánh vàng"
    const val BORDER_CRYSTAL = "Viền pha lê mảnh"
    const val BORDER_GLASS = "Viền kính mờ"
    const val BORDER_NONE = "Không viền"

    const val AXIS_TYPOGRAPHY = "Phối bộ chữ"
    const val FONT_FANTASY_SERIF = "Serif Fantasy + Sans"
    const val FONT_MODERN = "Sans Hiện Đại"
    const val FONT_MONOSPACE = "Đơn Cách Cổ Thư"

    const val AXIS_DENSITY = "Mật độ bố cục"
    const val DENSITY_SPACIOUS = "Thoáng"
    const val DENSITY_BALANCED = "Cân bằng"
    const val DENSITY_COMPACT = "Gọn"

    // --- Ảnh nền bối cảnh & thanh trượt ---
    const val SECTION_WALLPAPER = "Ảnh Nền Bối Cảnh & Tự Hút Màu"
    const val BTN_PICK_IMAGE = "Chọn ảnh nền tĩnh"
    const val BTN_PICK_GIF = "Chọn ảnh nền GIF"
    const val BTN_CLEAR_WALLPAPER = "Gỡ ảnh nền"
    const val WALLPAPER_NONE = "Chưa chọn ảnh nền bối cảnh"
    const val WALLPAPER_IMAGE_ACTIVE = "Đang dùng ảnh nền tĩnh cục bộ"
    const val WALLPAPER_GIF_ACTIVE = "Đang dùng ảnh nền GIF cục bộ"

    const val DYNAMIC_PALETTE_TITLE = "Tự hút màu từ ảnh nền / nhân vật"
    const val DYNAMIC_PALETTE_DESC = "Tự trích bảng sắc đạt chuẩn tương phản 4.5:1 từ ảnh cục bộ bạn đã chọn"

    const val SLIDER_SCRIM = "Độ tối lớp phủ nền"
    const val SLIDER_BLUR = "Độ mờ ảnh nền"
    const val SLIDER_SURFACE_OPACITY = "Độ mờ thẻ nội dung"
    const val SLIDER_CORNER_RADIUS = "Độ bo góc"
    const val SLIDER_BORDER_WIDTH = "Độ dày viền"
    const val SLIDER_FONT_SCALE = "Cỡ chữ giao diện"

    const val REDUCE_MOTION_TITLE = "Giảm hiệu ứng chuyển động"
    const val REDUCE_MOTION_DESC = "Tắt hạt ma pháp, làm mờ nặng và ảnh GIF để tiết kiệm pin cho máy yếu"

    // --- Màu nhấn tự chọn & Kiểm tra tương phản ---
    const val SECTION_CUSTOM_ACCENT = "Màu Nhấn Tự Chọn (HEX)"
    const val CUSTOM_ACCENT_HINT = "Ví dụ: #E5B96B"
    const val CUSTOM_ACCENT_CLEAR = "Dùng màu nhân vật"
    const val CUSTOM_ACCENT_INVALID = "Mã màu chưa hợp lệ (nhập dạng #RRGGBB)"
    const val CONTRAST_OK_PREFIX = "Độ tương phản"
    const val CONTRAST_WARN_TITLE = "Cảnh báo khó đọc"
    const val CONTRAST_WARN_BODY = "Độ tương phản thấp hơn chuẩn 4.5:1. Hãy chọn tông sáng hơn hoặc đậm hơn để chữ luôn sắc nét."

    // --- Preset cá nhân & Xuất nhập ---
    const val SECTION_PRESETS = "Sổ Lưu Preset & Chia Sẻ"
    const val BTN_SAVE_PRESET = "Lưu cấu hình riêng"
    const val BTN_EXPORT_JSON = "Xuất JSON"
    const val BTN_IMPORT_JSON = "Nhập JSON"
    const val BTN_EXPORT_CSS = "Xuất theme.css cho web"
    const val BTN_RESET_FANTASY = "Về mặc định Hội Quán Axel"
    const val PRESETS_EMPTY = "Chưa có preset cá nhân nào được lưu"
    const val DIALOG_SAVE_PRESET_TITLE = "Đặt tên preset ma pháp"
    const val DIALOG_SAVE_PRESET_HINT = "Ví dụ: Thư Viện Đêm Tuyết"
    const val BTN_SAVE = "Lưu"
    const val BTN_CANCEL = "Hủy"
    const val BTN_DELETE = "Xóa"

    // --- WebDevStudio: Phòng Nghiên Cứu Ma Pháp ---
    const val WEBDEV_TITLE = "Phòng Nghiên Cứu Ma Pháp"
    const val WEBDEV_SUBTITLE_IDLE = "Chưa chọn tệp HTML hoặc thư mục dự án"
    const val WEBDEV_PICK_HTML = "Chọn tệp .html"
    const val WEBDEV_PICK_FOLDER = "Chọn thư mục"
    const val WEBDEV_SERVER_RUNNING = "Đang chạy cục bộ"
    const val WEBDEV_SERVER_STOPPED = "Đang dừng"

    const val WEBDEV_TAB_PREVIEW = "Xem trước"
    const val WEBDEV_TAB_SOURCE = "Mã nguồn"
    const val WEBDEV_TAB_ERRORS = "Nhật ký lỗi"

    const val WEBDEV_VP_MOBILE = "390"
    const val WEBDEV_VP_TABLET = "768"
    const val WEBDEV_VP_DESKTOP = "1280"
    const val WEBDEV_VP_FULL = "Toàn màn"

    const val WEBDEV_ROTATE_PORTRAIT = "Dọc"
    const val WEBDEV_ROTATE_LANDSCAPE = "Ngang"
    const val WEBDEV_GRID_LABEL = "Lưới"
    const val WEBDEV_HARD_RELOAD = "Reload cứng"
    const val WEBDEV_ERUDA = "Eruda"
    const val WEBDEV_COPY_ERRORS_AI = "Copy báo lỗi cho AI"
    const val WEBDEV_CLEAR_ERRORS = "Xóa nhật ký"
    const val WEBDEV_NO_ERRORS_TITLE = "Trận pháp ổn định — Không có lỗi"
    const val WEBDEV_NO_ERRORS_DESC = "Mọi kịch bản JS, kiểu CSS và yêu cầu mạng trong trang đều đang thông suốt."
    const val WEBDEV_NO_SOURCE_TITLE = "Chưa có cổ thư mã nguồn"
    const val WEBDEV_NO_SOURCE_DESC = "Hãy chọn một tệp .html lẻ hoặc thư mục dự án ở thanh trên để kiểm tra."
    const val WEBDEV_PREVIEW_PLACEHOLDER = "Gương chiếu WebView sẽ hiển thị tại đây khi mở tệp hoặc thư mục dự án"

    const val WEBDEV_ERR_JS = "Lỗi JS"
    const val WEBDEV_ERR_CSS = "Lỗi CSS"
    const val WEBDEV_ERR_NETWORK = "Lỗi mạng"
    const val WEBDEV_ZOOM_OUT = "Thu nhỏ"
    const val WEBDEV_ZOOM_IN = "Phóng to"
    const val WEBDEV_LINE_PREFIX = "Dòng"
}
