# Quyết định sản phẩm sau independent review

Đối chiếu specification v1.3.1 với nhánh `feature/survey-map-scaling-integration` (từ `59480e7` và bản ổn định hóa sau independent review).

**Trạng thái phê duyệt PO:** **APPROVED** — PO đã chính thức xác nhận 10 định hướng sản phẩm dưới đây vào ngày `2026-12-02` và đồng bộ vào `docs/ui-ux-design-specification-v1.3.1.md` (bổ sung quyết định PO ngày `2026-12-02`).

## 1. Các quyết định sản phẩm đã được PO phê duyệt (APPROVED)

| Mã quyết định | Định hướng được PO phê duyệt | Hành vi áp dụng trên ứng dụng và đặc tả | Trạng thái |
| --- | --- | --- | --- |
| **POD-A1** | Giữ nút `Bước tiếp theo` / `Bước trước` trong mọi chế độ | Hai nút điều khiển bước luôn hiển thị ở màn `STEP_GUIDANCE` bình thường trong mọi chế độ (chạm thường, TalkBack, Switch Access, bàn phím ngoài). Khi reroute tạm dừng, các nút bước nhường chỗ cho hành động xác nhận mốc hoặc hoàn tác. | **APPROVED** |
| **POD-A1 / X4** | Giữ thao tác vuốt | Vuốt ngang đổi bước được giữ nguyên ở chế độ chạm thường (không bật dịch vụ trợ năng / touch exploration / bàn phím ngoài) và bị vô hiệu hóa khi có dịch vụ trợ năng, touch exploration hoặc bàn phím ngoài để tránh xung đột cử chỉ. | **APPROVED** |
| **POD-A8b** | Giữ “Bạn muốn xuất phát từ đâu?” | Tiêu đề chính của màn `ORIGIN_VOICE` (`where_are_you`) giữ nguyên “Bạn muốn xuất phát từ đâu?” từ commit `95a6375`, phù hợp ngữ cảnh pre-trip rehearsal; pane title giữ “Chọn điểm đi”. | **APPROVED** |
| **POD-CTA-REHEARSAL** | Giữ “Tập trước lộ trình” | Nút hành động chính trên `ROUTE_CONFIRMATION` (`start_navigation_action`) dùng nhãn “Tập trước lộ trình”. | **APPROVED** |
| **POD-A3** | Giữ “Bắt đầu hành trình khác” và “Thoát ứng dụng” | `JOURNEY_COMPLETE` giữ hai hành động độc lập từ `31e112c`/`59480e7`: “Bắt đầu hành trình khác” (reset tuyến về `ORIGIN_VOICE`) và “Thoát ứng dụng” (`finishAffinity()`), đồng thời giữ dòng tóm tắt số bước (`totalSteps > 0`) và dialog xác nhận reset khi nhấn Back theo N5. | **APPROVED** |
| **POD-REHEARSAL-EXT** | Giữ báo đoạn bị chặn, reroute và xem sơ đồ | Giữ nút “Xem sơ đồ” (sơ đồ mặt bằng tĩnh khuôn viên) và luồng “Báo đoạn bị chặn” / reroute / hoàn tác trong `STEP_GUIDANCE`; nút reset ở header luôn khả dụng kể cả ở mọi trạng thái tạm dừng reroute (`SEARCHING`, `CONFIRM_LOCATION`, `NO_ROUTE`, `ERROR`). | **APPROVED** |
| **POD-REHEARSAL-EXT** | Báo đoạn bị chặn là mô phỏng trong quá trình rehearsal, không phải phát hiện vật cản thực tế | Tính năng báo đoạn bị chặn phục vụ tập dượt kịch bản tuyến thay thế trước khi đi (kèm bước người dùng tự xác nhận mốc gần nhất), không sử dụng cảm biến và không tuyên bố phát hiện vật cản hay kiểm chứng an toàn ngoài thực địa. | **APPROVED** |
| **E / X2** | Không định vị GPS | Không sử dụng GPS, định vị thời gian thực, la bàn, theo dõi chuyển động hoặc ETA. | **APPROVED** |
| **E4 / X1** | Không có TTS độc lập | Không thêm `TextToSpeech` ở tầng ứng dụng hay `announceForAccessibility`; TalkBack là kênh đọc màn hình duy nhất. | **APPROVED** |
| **POD-N3** | Route failure recovery thông qua “Chọn lại lộ trình” | Khi lỗi tìm tuyến hoặc `NO_ROUTE` (trong lúc dữ liệu campus hợp lệ), giữ nguyên màn `ROUTE_CONFIRMATION`, không hiển thị nút retry lại cùng tuyến, khôi phục qua “Chọn lại lộ trình” để chọn điểm đến khác; retry `loadCampus()` chỉ áp dụng cho lỗi tải dữ liệu campus. | **APPROVED** |

## 2. Ma trận chế độ tương tác `STEP_GUIDANCE` (TC-09, E3, POD-A1 và N1)

Commit `87fa56f` đưa vào điều kiện theo tín hiệu accessibility và bàn phím. Commit `59480e7` đưa Next/Previous ra màn hình hướng dẫn bình thường ở mọi chế độ. Khi reroute tạm dừng, các nút bước nhường chỗ cho hành động xác nhận hoặc hoàn tác theo luồng từ `31e112c`, trong khi nút reset ở header vẫn luôn tiếp cận được. Vuốt ngang để đổi bước vẫn phụ thuộc vào tín hiệu accessibility và bàn phím.

| Chế độ | Hành vi hiện tại (đã được phê duyệt theo POD-A1 & N1) | Ghi chú kiểm chứng |
| --- | --- | --- |
| Không có dịch vụ, touch exploration hoặc bàn phím ngoài | Next/Previous luôn hiện cùng cử chỉ vuốt và gợi ý vuốt (`swipe_navigation_hint`). Người dùng chạm có hai cách đổi bước. | Đã xác minh ở unit test Robolectric; cần xác nhận thao tác thực tế trên máy thật. |
| TalkBack với touch exploration | Next/Previous hiện, app nhường cử chỉ vuốt, gợi ý `talkback_navigation_hint`, reset ở header có `traversalIndex = 1f`. | Cần xác minh thứ tự quét và live region trên thiết bị TalkBack thật. |
| TalkBack không có touch exploration | Next/Previous hiện, vuốt của app tắt khi `AccessibilityManager` báo có dịch vụ, dùng gợi ý trợ năng chung. | Cần xác minh trên thiết bị thật. |
| Touch exploration từ dịch vụ khác | App bảo vệ cử chỉ thông qua tín hiệu touch exploration và dùng nhánh gợi ý tương ứng. | Cần xác minh trên thiết bị thật. |
| Dịch vụ đọc màn hình khác và Switch Access | Khi hệ thống báo accessibility bật, nút hiện và app nhường vuốt. Reset có nút chuẩn (`IconButton` focusable) để dịch vụ quét hoặc đọc. | Cần xác minh quét Switch Access trên thiết bị thật. |
| Bàn phím ngoài | Cấu hình bàn phím ngoài tắt vuốt của app. Nút bước và nút reset chuẩn đều nhận keyboard focus (`RequestFocus`). | Cần xác minh Tab/Enter/phím mũi tên và trả focus sau dialog trên thiết bị thật. |

**Giới hạn runtime cần kiểm chứng trên thiết bị thật (`UNVERIFIED_RUNTIME`):** Ứng dụng hiện dựa trên trạng thái chung của `AccessibilityManager`, touch exploration và cấu hình bàn phím ngoài, chưa nhận diện tách biệt từng dịch vụ (TalkBack / spoken feedback / Switch Access). Cần kiểm chứng trên thiết bị Android thật về thứ tự đọc/quét, tổ hợp dịch vụ, Tab/Enter, khôi phục focus sau khi đóng dialog và độ rõ của gợi ý.

## 3. Các đề xuất ngoài phạm vi đợt phê duyệt này (vẫn PENDING)

Các mục sau trong `docs/ui-ux-design-specification-v1.3.1.md` chưa nằm trong 10 quyết định được phê duyệt ngày `2026-12-02` và tiếp tục giữ trạng thái **PENDING**:

- `A4` (“Mở Cài đặt” khi từ chối quyền micro)
- `A5` (đóng gói font Be Vietnam Pro)
- `A6` (hiển thị dòng đếm số bước trên `ROUTE_CONFIRMATION`)
- `A7` (đổi giao diện mặc định sang light theme)
- `POD-A8-related` (chuẩn hóa các chuỗi không thuộc bảng A8 từ “hành trình” sang “lộ trình”)
- `POD-CAMPUS-EMPTY-EXIT` (nút thoát hiển thị ngoài system Back khi campus rỗng)
