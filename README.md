# Computational-thinking---Project-1

## Voice Navigator — nghe trước đường đi trong khuôn viên HCMUS

Ứng dụng Android giúp người dùng chọn hai địa điểm tại cơ sở 227 Nguyễn Văn Cừ và nghe trước đường đi bằng tiếng Việt. Mỗi tuyến bắt đầu bằng hướng đứng, tiếp theo là hành động và mốc dọc đường, cuối cùng là dấu hiệu nhận biết đích. Người dùng chủ động chọn điểm xuất phát. Ứng dụng không đo vị trí để phát hiện đi lệch hoặc tự xác nhận đã đến nơi.

### Dữ liệu khảo sát hiện tại

Bản đồ khảo sát mặc định có 19 nút, 46 cạnh có hướng và 7 điểm chọn được. Có 39 cạnh đủ điều kiện tính tuyến và 42 cặp điểm khác nhau có tuyến. Khoảng cách vật lý của 46 cạnh chưa được đo. Ví dụ ngắn để kiểm tra ứng dụng là **Tòa I → Tòa C**, gồm một đoạn di chuyển và ba bước nghe.

### Các phần chính

| Thành phần | Nơi đọc | Vai trò |
|---|---|---|
| Giao diện Android | [Kotlin và Jetpack Compose](android/app/src/main/java/com/hcmus/campusnav) | Nhập bằng giọng nói hoặc danh sách, xác nhận địa điểm, quản lý trạng thái hành trình, cung cấp nội dung cho TalkBack. |
| Cầu nối Android–Python | [Mô-đun Python](android/app/src/main/python/campus_nav_android_bridge.py) | Nhận yêu cầu lấy địa điểm, tìm đích khả dụng hoặc tính tuyến. Chaquopy chạy Python trên máy. |
| Lõi tính tuyến | [campus_nav](src/campus_nav) | Đọc và kiểm tra dữ liệu, tìm đường có hướng, sinh các bước tiếng Việt. |
| Dữ liệu | [Khảo sát](data/surveyed) · [Giả lập](data/synthetic) | Android dùng bộ khảo sát mặc định. Bộ giả lập phục vụ các kịch bản kiểm thử riêng. |
| Kiểm thử | [Python](tests) · [Android](android/app/src/test/java/com/hcmus/campusnav) | Kiểm tra tính tuyến, tính toàn vẹn của chỉ dẫn, hành vi giao diện và trạng thái. |
| Đóng gói | [Gradle](android/app/build.gradle.kts) · [GitHub Actions](.github/workflows/android-debug-build.yml) | Đưa mã Python và JSON vào APK, chạy kiểm thử, lint và kiểm tra nội dung gói. |

### Kiểm tra và chạy trên Windows

Từ thư mục chứa README này, chạy kiểm thử lõi qua cùng giao diện Python mà Android gọi. Dùng Python 3.13 để khớp phiên bản được nhúng.

```powershell
python -B -m unittest discover -s tests
```

Để dựng bản Android, chuẩn bị JDK 17, Android SDK Platform 37, Build Tools theo workflow và Python 3.13. Dùng Gradle Wrapper đi kèm dự án. Các lệnh sau chạy từ thư mục chứa README này.

```powershell
cd android
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

APK debug có đường dẫn `android/app/build/outputs/apk/debug/app-debug.apk` tính từ thư mục README. Với điện thoại đã bật gỡ lỗi USB và kết nối ADB, chạy lệnh sau từ thư mục `android`.

```powershell
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Chọn **Tòa I** làm điểm đi và **Tòa C** làm đích, xác nhận rồi nghe đến dấu hiệu cửa hành lang Tòa C. Có thể chọn từ danh sách khi thiếu quyền micro hoặc dịch vụ nhận dạng tiếng Việt. Lõi tính tuyến chạy cục bộ. Khả năng nhận dạng giọng nói ngoại tuyến phụ thuộc dịch vụ trên điện thoại.

### Tiếp tục hành trình sau khi đóng ứng dụng

Ứng dụng tự lưu tuyến đang dùng, bước đang nghe, bước đã tiến tới, các đoạn bị chặn và trạng thái đổi đường vào bộ nhớ riêng trên điện thoại. Khi mở lại, app tải bản đồ rồi khôi phục màn hình xác nhận, hướng dẫn hoặc hoàn tất tương ứng. Không tính lại tuyến từ điểm xuất phát. Bấm **Bước trước** chỉ đổi bước đang nghe; tiến độ để báo đoạn bị chặn vẫn được giữ riêng.

Bản lưu dùng JSON có phiên bản và thay file nguyên tử qua `AtomicFile`, nằm trong `noBackupFilesDir/active-journey-v1.json`. Mỗi thay đổi hành trình được ghi xong trước khi thao tác trả về; không đợi `onDestroy`. Chỉ lưu trạng thái định tuyến, không lưu âm thanh hay phiên micro. `rememberSaveable` vẫn giữ trạng thái giao diện khi Activity được tạo lại; dữ liệu trên đĩa phục vụ cả trường hợp đóng hẳn app.

- Đang chờ xác nhận mốc: mở lại vẫn chờ xác nhận đúng mốc.
- App bị đóng khi đang tìm đường tránh: mở lại giữ tuyến và đoạn chặn, tạm dừng hướng dẫn ở trạng thái lỗi có nút hoàn tác; không kẹt ở trạng thái đang tìm đường.
- Đặt lại, đổi điểm hoặc chọn lại lộ trình: xóa bản lưu tuyến cũ.
- Bản đồ đổi SHA-256, bản lưu hỏng hoặc bước không hợp lệ: không áp chỉ số bước cũ lên tuyến mới; hiển thị thông báo chọn lại hành trình.
- Xóa dữ liệu ứng dụng hoặc gỡ cài đặt sẽ xóa hành trình đã lưu.

Các kiểm thử khôi phục dùng file và ViewModel mới, cùng ca giao diện khởi động khi bản đồ tải bất đồng bộ. Đây chưa phải bằng chứng thử process death, TalkBack hoặc SpeechRecognizer trên điện thoại thật.

### Trạng thái backend

Android và Python là các thành phần đang hoạt động. `package.json` gốc chỉ cung cấp lệnh trợ giúp; `backend/` là thư mục dự phòng, không có dịch vụ NestJS triển khai và không nằm trong npm workspaces. Không cần cài Node dependencies hay chạy server để dùng app. Xem [ghi chú backend](backend/README.md).

### Đọc tài liệu theo mục đích

- [README nền tảng Android](android/README.md) ghi lại lý do chọn Chaquopy và các phương án từng được cân nhắc. Các đoạn nói chỉ có dữ liệu giả lập thuộc giai đoạn đầu.
- [Đặc tả giao diện v1.3.1](docs/ui-ux-design-specification-v1.3.1.md) mô tả quyết định thiết kế. [Hướng dẫn kiểm tra TalkBack](docs/talkback-phase-2-independent-review.md) dùng để chuẩn bị thử trên máy thật.
- [Báo cáo sửa chỉ dẫn](docs/PHASE_3A_GUIDANCE_INTEGRITY_REPORT.md) giải thích lỗi mất mốc, hướng rẽ mâu thuẫn và giới hạn độ dài câu. Số liệu bản đồ hiện tại nằm trong [dữ liệu đóng gói](data/surveyed/campus.surveyed.json).
