# Bàn giao OpenCode · Khôi phục hành trình · 02/12/2026

## Cập nhật mới nhất: lưu hành trình và dọn cấu hình dự án

- `MainActivity` truyền `FileJourneyStore` vào `JourneyViewModel`; bản lưu JSON có phiên bản nằm trong `noBackupFilesDir/active-journey-v1.json`. Lưu tuyến hiện tại, bước đang xem, tiến độ, cạnh bị chặn, báo chặn/route trước để hoàn tác, mode và màn hình xác nhận/hướng dẫn/hoàn tất. Ghi nguyên tử và kiểm tra nội dung đã ghi trước khi trả về thao tác.
- Mở lại tải bản đồ trước, đối chiếu SHA-256/POI/chỉ số bước rồi khôi phục đúng tuyến, không gọi `findRoute` từ đầu. `SEARCHING` bị ngắt chuyển thành `ERROR` có hoàn tác, không tự bỏ cạnh chặn. Bản đồ thay đổi hoặc bản lưu không hợp lệ được loại bỏ và có thông báo chọn lại.
- `JourneyPersistenceTest`: 14 ca dùng file thật và ViewModel mới, bao gồm Bước trước rồi mở lại/báo chặn, CONFIRM_LOCATION, GUIDING, NO_ROUTE, ERROR, SEARCHING bị ngắt, hoàn tất, đặt lại, bản lưu hỏng, thay checksum, lỗi lưu, ghi dở. `PosixAtomicFileShadow` chỉ mô phỏng phép rename thay thế file của Android/Linux trên Windows; các thao tác AtomicFile khác vẫn chạy thật.
- `JourneyRestoreUiTest`: tải campus bất đồng bộ và khôi phục trực tiếp câu hướng dẫn đang nghe trong cây thông báo TalkBack. Không nhầm nhãn hero đã chủ động ẩn khỏi cây accessibility với nội dung mà TalkBack nhận.
- Xác minh cục bộ: 281 Android tests đạt, 34 Python tests đạt, lint 0 lỗi / 95 cảnh báo, assembleDebug thành công. APK tại `android/app/build/outputs/apk/debug/app-debug.apk`.
- Metadata gốc đổi sang Voice Navigator; gỡ npm workspace và các lệnh/dependency NestJS chưa có triển khai. `backend/README.md` giải thích thư mục dự phòng. CI tải báo cáo lint cả khi thành công.
- **Chưa kiểm chứng trên thiết bị thật:** ADB không có thiết bị kết nối. Cần thử force-stop/mở launcher, vuốt khỏi recents, khởi động lại điện thoại, đóng app trong pha xác nhận mốc; kiểm tra đúng bước, thông báo TalkBack một lần, micro không tự bật và Python runtime tải được. Cài APK bằng `adb install -r` để giữ dữ liệu; không gỡ app nếu muốn kiểm tra khôi phục.

Các mục bên dưới là lịch sử bàn giao ngày 01/12; số test và mô tả working tree trong phần này không đại diện trạng thái mới nhất.

## Lịch sử: báo đoạn bị chặn · 01/12/2026

Mở đúng workspace `D:\Trong\2. My project\android-ui-ux`. Mã đang làm đã lưu trên đĩa, cùng nhiều chỉnh sửa chưa commit có từ trước lượt này. Giữ nguyên working tree. Báo cáo nền về chỉ dẫn đi bộ nằm ở `docs/ra-soat-goc-di-bo-42-tuyen.md`.

## Ca đã xử lý lượt này: Bước trước → Báo đoạn bị chặn

Người dùng ở mốc N04, chuẩn bị đi E05 tới Tòa B, bấm **Bước trước** để nghe lại rồi bấm **Báo đoạn bị chặn**. App phải chặn E05 và tính tiếp từ N04, không được nhầm cạnh của bước đang xem lại.

- Đã thêm `android/app/src/test/java/com/hcmus/campusnav/state/JourneyViewModelBlockageTest.kt` với 7 ca: ca chính tái hiện đúng chuỗi `nextStep×5 → previousStep → reportBlockedSegment`, khẳng định sau Bước trước màn hình về cạnh E02 ≠ E05 nhưng `activeEdgeIndex` và lời gọi engine vẫn là **mốc N04, đích N10, tiền tố E01/E02, tập chặn {E05}**, E02 vẫn được đi, pha CONFIRM_LOCATION, nhảy tới câu đầu E06; kèm báo từ bước định hướng (GUIDING ngay, chặn E01), hai lần chặn liên tiếp (N08, {E05,E09}), hoàn tác, hết đường (NO_ROUTE giữ tuyến cũ), xem lại sau khi tới đích (không báo được), và kết quả đổi đường trả muộn sau hoàn tác không ghi đè.
- **Ca chính đã đạt ngay từ lần chạy đầu, không cần sửa production.** Trạng thái xem lại đã được tách khỏi tiến độ bằng `progressStepIndex` (thay đổi từ lượt trước) nên không còn chỗ nào dùng nhầm `currentStepIndex` khi báo chặn. Đã giữ kiểm thử làm chốt chặn hồi quy. (Lần chạy đầu chỉ có 1 ca thất bại do lỗi fixture E07 của chính tệp kiểm thử, đã sửa fixture.)
- Đã sửa chú thích lạc hậu trong `StepGuidanceScreen.kt`: thanh nút TalkBack giờ là Next/Previous/Repeat/Báo đoạn bị chặn, không còn nút đặt lại.

## Kiểm tra luồng tìm đường thật trên bản đồ khảo sát

Chạy bằng engine do bridge nạp (`data/surveyed/campus.surveyed.json`), script `scripts/check_blockage_n04_e05.py`:

- Tuyến gốc N01 → N10: N01 → N03 → N04 → N08 → N10, cạnh E01 → E02 → E05 → E09.
- Chặn E05 tại N04 với tiền tố đã đi [E01, E02]: tuyến mới **N01 → N03 → N04 → N08 → N10**, cạnh **E01 → E02 → E06 → E09**. E06 là lối song song với E05 và vẫn được xét (bản đồ có đủ hai lối N04 → N08: E05, E06; chặn cả hai → NO_ROUTE).
- Câu TalkBack đầu tiên của tuyến mới (bước câu đầu của E06): **“Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc xe lăn. Đi trên vỉa hè sát tường.”** Câu theo hướng đi vào từ E02: **“Bồn cây ở bên phải.”** Điểm nhập lại tuyến E09 từ E06 (chưa xác nhận hướng) giữ lời nhờ xác nhận hướng “Dừng lại và nhờ xác nhận hướng qua sân tới bồn cây trước tòa nhà trước khi đi tiếp.”
- Cặp chiều ngược: chặn E05 cũng loại E31 (reverse_of) — reroute N08 → N01 với tiền tố [E26] đi E26 → E32 → E28 → E27, không dùng E31. Tiền tố sai mốc nối (chỉ [E01]) ném `GraphIntegrityError`.

## Kiểm thử

- **Python lõi**: `python -m unittest discover -s tests` → 22/22 OK (thêm 4 ca `RerouteBlockageTest` trong `tests/test_guidance_integrity.py`: lối song song + tiền tố, cặp chiều ngược, hết đường, tiền tố sai mốc nối).
- **Android**: `.\gradlew.bat --offline :app:testDebugUnitTest` → **226/226 OK**. Đã cập nhật kỳ vọng cũ về nút đặt lại trong `StepGuidanceAccessibilityTest.kt` (nút “Đặt lại lộ trình” không còn; custom actions trên nút chính là “Đọc lại bước hiện tại” + “Báo đoạn bị chặn”; đặt lại chỉ còn qua biểu tượng đóng ở chế độ không TalkBack, mở hộp thoại xác nhận) và `VoiceNavigationFlowTest.kt` (custom action đổi thành `guidance_block_button`). Thêm ca UI: cụm nút vẫn hiển thị khi tắt touch exploration, nút “Báo đoạn bị chặn” gọi callback, trạng thái tạm dừng đổi sang “Tôi đang ở mốc này”/“Hoàn tác báo chặn” và đọc mốc trong live region.
- **Đối chiếu 42 tuyến khi chưa báo chặn**: SHA-256 của `json.dumps(routes, sort_keys=True).encode()` với hai vòng lặp trên `engine.campus.poi_ids()` (engine do bridge nạp, `find_route(a, z).to_dict()`) vẫn là **`2e5fe35347f8fc4480b96b454197501fd4ff16a92ed3d91c048d0be0a30b5d1d`** — khớp đúng mốc trước khi sửa lõi, 42/42 OK, 0 NO_ROUTE. Script: `scripts/check_42_routes_hash.py`.

## Phần đã sửa (từ lượt trước, giữ nguyên)

- `JourneyState.kt` tách chỉ số đang xem và bước tiến xa nhất. `edgeStarts()` nhóm các câu của cùng cạnh. ViewModel lưu tập cạnh đã báo, trạng thái tìm đường, ảnh chụp tuyến để hoàn tác và mã yêu cầu để loại kết quả muộn.
- `CampusNavApp.kt`, `StepGuidanceScreen.kt` và `strings.xml` nối nút cố định với ViewModel, giữ Bước tiếp theo là nút chính, bổ sung nhãn TalkBack, thông báo hết đường, xác nhận mốc và hoàn tác. Nút đóng ở đầu màn hình khi tắt TalkBack vẫn dùng luồng đặt lại cũ.
- `NavigationEngine.kt`, `PythonNavigationEngine.kt`, `NavigationModels.kt` và `android/app/src/main/python/campus_nav_android_bridge.py` truyền mốc nối, đích, danh sách cạnh đã đi, tập cạnh chặn và tên các nút trung gian.
- `src/campus_nav/routing.py` tìm phần còn lại từ mốc nối bằng Dijkstra, với cạnh đi vào làm ngữ cảnh. Lõi ghép tiền tố đã đi trước khi sinh chỉ dẫn. Android chọn chỉ số câu đầu của cạnh mới. `models.py` và `loader.py` đọc `metadata.reverse_of`; loader bổ sung bốn cặp chiều khảo sát cũ theo định danh bộ dữ liệu. Lượt này không ghi vào JSON khảo sát.

## Kết quả đã quan sát

- **Trước khi sửa lõi**, đã tính 42 cặp POI có hướng trên dữ liệu khảo sát. SHA-256 là `2e5fe35347f8fc4480b96b454197501fd4ff16a92ed3d91c048d0be0a30b5d1d` (đã đối chiếu lại sau sửa: khớp, xem trên).
- **Sau sửa**, đã mô phỏng trực tiếp trên engine do bridge nạp cho N01 → N10, N10 → N13, N11 → N10 và N02 → N10, lần lượt chặn từng cạnh riêng lẻ. Ví dụ thật từ Cổng phụ trái đến Tòa B ban đầu đi E01 → E02 → E05 → E09. Tại **Đầu bồn cây trái (N04)**, chặn E05, phần còn lại là **E06 → E09**. E06 là lối song song với E05. Câu hướng dẫn đầu của lõi là “Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc xe lăn. Đi trên vỉa hè sát tường.” Đây là văn bản đầu ra, chưa nghe trên thiết bị.
- **Android** đã chạy thành công `:app:compileDebugKotlin`, `:app:compileDebugUnitTestKotlin` và toàn bộ `:app:testDebugUnitTest` (226/226). Chưa chạy trên thiết bị thật: âm thanh TalkBack, tiêu điểm sau khi cụm nút dựng lại, số lần đọc thông báo đổi đường, rung.

## Việc còn lại

1. Chưa kiểm chứng trên thiết bị: thao tác Bước trước → Báo đoạn bị chặn với TalkBack thật, tiêu điểm sau khi cụm nút chuyển sang trạng thái tạm dừng và sau khi hoàn tác, số lần đọc thông báo “Đã đổi đường đến …”, xác nhận mốc bằng giọng/nút, và rung ở bước cuối. Các hành vi này mới được kiểm bằng Robolectric, chưa nghe/đọc thực tế.
2. “Xoay màn hình” giữa các pha chặn mới chỉ được bảo toàn ở tầng ViewModel (state lưu tuyến cũ, tập chặn, requestId); chưa có ca UI xoay màn hình cho màn hình hướng dẫn ở cả hai chế độ TalkBack.
3. Cân nhắc trải nghiệm: ở chế độ TalkBack, màn hình hướng dẫn không còn nút đặt lại (thoát bằng phím Back hệ thống → xác nhận tuyến → Chọn lại). Nếu muốn, bổ sung thao tác đặt lại tường minh cho TalkBack trong lượt sau.
