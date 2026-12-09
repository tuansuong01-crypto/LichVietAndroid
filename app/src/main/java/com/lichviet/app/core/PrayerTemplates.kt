package com.lichviet.app.core

data class PrayerTemplate(
    val id: String,
    val category: String,
    val icon: String,
    val title: String,
    val occasion: String,
    val content: String
)

object PrayerTemplates {
    val items = listOf(
        PrayerTemplate(
            id = "p-mong1-ram",
            category = "Hàng tháng",
            icon = "🌕",
            title = "Văn khấn Mùng 1 & Ngày Rằm (Gia tiên & Thần linh)",
            occasion = "Cúng ngày mùng 1 và ngày 15 Âm lịch hàng tháng",
            content = """Nam mô A Di Đà Phật! (3 lần)

Con lạy chín phương Trời, mười phương Chư Phật, Chư Phật mười phương.
Con kính lạy Hoàng Thiên Hậu Thổ chư vị Tôn thần.
Con kính lạy ngài Bản cảnh Thành Hoàng, ngài Bản xứ Thổ địa, ngài Bản gia Táo quân cùng chư vị Tôn thần.
Con kính lạy Tổ tiên, Hiển khảo, Hiển tỷ, chư vị Hương linh (nếu bố mẹ còn sống thì bỏ Hiển khảo, Hiển tỷ).

Tín chủ (chúng) con là: [Họ và tên]
Ngụ tại: [Địa chỉ gia đình]

Hôm nay là ngày ... tháng ... năm ... (Âm lịch), gặp tiết [Mùng 1 / Ngày Rằm], tín chủ con thành tâm sửa biện hương hoa, lễ vật, trà quả thắp nén tâm hương dâng lên trước án.

Chúng con kính mời ngài Bản cảnh Thành Hoàng, chư vị Đại Vương, ngài Bản xứ Thần linh Thổ địa, ngài Bản gia Táo quân, Ngũ phương, Long Mạch, Tài Thần cúi xin thương xót tín chủ, giáng lâm trước án, chứng giám lòng thành, thụ hưởng lễ vật.

Chúng con kính mời các cụ Tổ khảo, Tổ tỷ, chư vị Hương linh gia tiên nội ngoại họ ... cúi xin thương xót con cháu, linh thiêng hiện về chứng giám tâm thành, thụ hưởng lễ vật, phù hộ độ trì cho toàn gia chúng con luôn mạnh khỏe, bình an, vạn sự tốt lành, công việc hanh thông, gia đạo thuận hòa.

Chúng con lễ bạc tâm thành, trước án kính lễ, cúi xin được phù hộ độ trì.
Nam mô A Di Đà Phật! (3 lần)"""
        ),
        PrayerTemplate(
            id = "p-ong-tao",
            category = "Lễ Tết",
            icon = "🐟",
            title = "Văn khấn Ông Công Ông Táo (23 tháng Chạp)",
            occasion = "Cúng tiễn Táo Quân chầu trời ngày 23/12 Âm lịch",
            content = """Nam mô A Di Đà Phật! (3 lần)

Con lạy chín phương Trời, mười phương Chư Phật, Chư Phật mười phương.
Con kính lạy ngài Đông Trù Tư Mệnh Táo Phủ Thần Quân.

Tín chủ (chúng) con là: [Họ và tên]
Ngụ tại: [Địa chỉ gia đình]

Hôm nay ngày 23 tháng Chạp năm ..., tín chủ con thành tâm sắp sửa hương hoa phẩm vật, xiêm hài áo mũ kính dâng Tôn thần. Thắp nén tâm hương tín chủ con thành tâm kính bái.

Chúng con kính mời ngài Đông Trù Tư Mệnh Táo Phủ Thần Quân hiển linh trước án thụ hưởng lễ vật. Cúi xin Tôn thần gia ân xá tội cho mọi lỗi lầm trong năm qua gia chủ chúng con đã mắc phải.

Xin Tôn thần ban phước lộc, phù hộ toàn gia chúng con, già trẻ gái trai được bình an, mạnh khỏe, công việc thuận lợi, năm mới an khang thịnh vượng.

Chúng con lễ bạc tâm thành, kính lễ trước án, cúi xin chứng giám.
Nam mô A Di Đà Phật! (3 lần)"""
        ),
        PrayerTemplate(
            id = "p-giao-thua",
            category = "Lễ Tết",
            icon = "🧧",
            title = "Văn khấn Đêm Giao Thừa (Trong nhà)",
            occasion = "Cúng Giao thừa đón năm mới Âm lịch",
            content = """Nam mô A Di Đà Phật! (3 lần)

Con kính lạy chín phương Trời, mười phương Chư Phật, Chư Phật mười phương.
Con kính lạy Hoàng Thiên Hậu Thổ chư vị Tôn thần.
Con kính lạy ngài Đương niên Thái Tuế chí đức Tôn thần.
Con kính lạy các ngài Ngũ phương, Ngũ thổ, Long mạch, Tài thần, Bản gia Táo quân.
Con kính lạy chư vị Tổ tiên nội ngoại gia tiên họ ...

Hôm nay là phút Giao thừa năm cũ qua đi, năm mới ... tới. Tín chủ con là: [Họ và tên], ngụ tại: [Địa chỉ].

Nhân phút thiêng liêng giao thừa, chúng con thành tâm sửa biện hương hoa lễ vật dâng lên trước án, kính mời chư vị Tôn thần và gia tiên nội ngoại về thụ hưởng lễ vật.

Nguyện cầu cho năm mới toàn gia bình an vô sự, sức khỏe dồi dào, tài lộc hanh thông, vạn sự cát tường như ý.

Nam mô A Di Đà Phật! (3 lần)"""
        ),
        PrayerTemplate(
            id = "p-khai-truong",
            category = "Công việc",
            icon = "🏮",
            title = "Văn khấn Khai trương / Mở hàng đầu năm",
            occasion = "Cúng khai trương cửa hàng, công ty hoặc mở hàng đầu xuân",
            content = """Nam mô A Di Đà Phật! (3 lần)

Con lạy chín phương Trời, mười phương Chư Phật, Chư Phật mười phương.
Con kính lạy quan Đương Niên Hành Khiển Thái Tuế chí đức Tôn thần.
Con kính lạy các ngài Bản cảnh Thành Hoàng, Bản xứ Thổ địa, Thần Tài, Táo quân, chư vị Tôn thần cai quản khu vực này.

Tín chủ con là: [Họ và tên]
Địa chỉ kinh doanh: [Địa chỉ cửa hàng / công ty]

Hôm nay là ngày lành tháng tốt, ngày ... tháng ... năm ..., tín chủ con thành tâm sắm sửa lễ vật, hương hoa trà quả thắp nén tâm hương dâng lên trước án, kính xin làm lễ Khai trương / Mở hàng.

Cúi xin chư vị Tôn thần chứng giám lòng thành, thụ hưởng lễ vật, phù hộ độ trì cho công việc kinh doanh buôn bán của chúng con được hanh thông, thuận buồm xuôi gió, khách hàng tấp nập, tài lộc dồi dào, gặp nhiều quý nhân phù trợ.

Tín chủ con lễ bạc tâm thành, trước án kính lễ, cúi xin được phù hộ độ trì.
Nam mô A Di Đà Phật! (3 lần)"""
        ),
        PrayerTemplate(
            id = "p-nhap-trach",
            category = "Nhà cửa",
            icon = "🏠",
            title = "Văn khấn Nhập trạch / Về nhà mới",
            occasion = "Lễ dọn về nhà mới, văn phòng mới",
            content = """Nam mô A Di Đà Phật! (3 lần)

Con kính lạy Hoàng Thiên Hậu Thổ chư vị Tôn thần.
Con kính lạy các ngài Thần linh, Thổ địa, Long mạch, Táo quân cai quản trong xứ này.
Con kính lạy chư vị Hương linh gia tiên nội ngoại.

Tín chủ con là: [Họ và tên]
Hôm nay ngày ... tháng ... năm ..., gia đình chúng con chuyển về cư ngụ tại ngôi nhà mới ở: [Địa chỉ nhà mới].

Chúng con thành tâm sắm sửa hương hoa, lễ vật, trầu cau, trà quả kính dâng chư vị Tôn thần xin phép được nhập trạch, an vị bát hương và lập bàn thờ gia tiên.

Cúi xin chư vị Tôn thần và gia tiên chứng giám lòng thành, ban ân phù hộ cho ngôi nhà mới được vượng khí bình an, gia đình hòa thuận, làm ăn tấn tới, mọi sự hanh thông.

Nam mô A Di Đà Phật! (3 lần)"""
        ),
        PrayerTemplate(
            id = "p-dong-tho",
            category = "Nhà cửa",
            icon = "🏗️",
            title = "Văn khấn Động thổ / Sửa chữa nhà",
            occasion = "Cúng xin phép khởi công xây dựng hoặc sửa chữa nhà cửa",
            content = """Nam mô A Di Đà Phật! (3 lần)

Con lạy chín phương Trời, mười phương Chư Phật.
Con kính lạy Hoàng Thiên Hậu Thổ chư vị Tôn thần.
Con kính lạy quan Đương niên, ngài Bản cảnh Thành Hoàng, Bản xứ Thổ địa, Định phúc Táo quân, các ngài Địa chúa Long mạch Tôn thần.

Tín chủ con là: [Họ và tên]
Ngụ tại: [Địa chỉ công trình]

Hôm nay ngày ... tháng ... năm ..., tín chủ con thành tâm sắm lễ vật dâng lên trước án, kính xin phép chư vị Tôn thần cho chúng con được động thổ [xây dựng / sửa chữa] ngôi nhà tại địa chỉ trên.

Cúi xin các ngài chứng giám lòng thành, phù hộ cho công trình thi công được an toàn, thuận lợi, thợ thuyền bình an, sớm hoàn thành viên mãn.

Nam mô A Di Đà Phật! (3 lần)"""
        ),
        PrayerTemplate(
            id = "p-gio-gia-tien",
            category = "Gia đình",
            icon = "🕯️",
            title = "Văn khấn Ngày Giỗ / Cúng Gia tiên",
            occasion = "Cúng giỗ ông bà, cha mẹ, người thân trong gia đình",
            content = """Nam mô A Di Đà Phật! (3 lần)

Con kính lạy chín phương Trời, mười phương Chư Phật.
Con kính lạy Đức Hoàng Thiên Hậu Thổ chư vị Tôn thần.
Con kính lạy ngài Bản xứ Thổ địa, Táo quân và chư vị Tôn thần.
Con kính lạy Tổ tiên nội ngoại, đặc biệt kính mời hương linh [Vai vế & Họ tên người được cúng giỗ].

Hôm nay ngày ... tháng ... năm ... (Âm lịch), chính ngày kỵ nhật (ngày giỗ) của [Vai vế & Họ tên].
Tín chủ con là: [Họ và tên], cùng toàn thể con cháu trong gia đình, thành tâm sửa biện cơm canh lễ vật, hương hoa trà quả dâng lên trước án.

Kính mời hương linh [Vai vế & Họ tên] cùng chư vị Tổ tiên nội ngoại về chứng giám tấm lòng hiếu thảo của con cháu, thụ hưởng lễ vật và phù hộ độ trì cho con cháu đời đời bình an, mạnh khỏe, đoàn kết, hưng thịnh.

Nam mô A Di Đà Phật! (3 lần)"""
        )
    )
}
