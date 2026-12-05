# Voice Navigator

Voice Navigator là ứng dụng Android giúp người khiếm thị và người thị lực kém nghe trước lộ trình đi bộ trong khuôn viên Trường Đại học Khoa học Tự nhiên, ĐHQG-HCM, tại cơ sở 227 Nguyễn Văn Cừ. Ứng dụng đọc chỉ dẫn tiếng Việt theo từng bước, từ hướng đứng ban đầu đến các mốc nhận biết điểm đến.

## Cách sử dụng

1. Chọn điểm xuất phát và điểm đến bằng giọng nói hoặc từ danh sách.
2. Xác nhận hai địa điểm rồi mở phần hướng dẫn.
3. Nghe từng bước và chủ động chuyển bước khi cần. Các chỉ dẫn mô tả hướng đi và mốc như mép vỉa hè, tường hoặc lối vào.

Giao diện hỗ trợ TalkBack. Ứng dụng tính tuyến ngay trên điện thoại. Người dùng tự xác định vị trí và tiến độ của mình.

## Phiên bản và dữ liệu

- Nhánh `main` chứa bản mẫu Android có thể chạy với bản đồ giả lập. [Dữ liệu giả lập](data/synthetic).
- Bản dùng dữ liệu thực địa nằm trên nhánh `feature/survey-map-scaling-integration`. Bản này có 7 địa điểm và 42 chiều tuyến. Khảo sát lần 2 cập nhật chỉ dẫn cho 34 chiều. Tám chiều còn lại tiếp tục dùng chỉ dẫn trước đó. [Mã nguồn bản khảo sát](https://github.com/trong256/Computational-thinking---Project-1/tree/feature/survey-map-scaling-integration) · [Bản cập nhật lần 2](https://github.com/trong256/Computational-thinking---Project-1/commit/c676ec1e3f8ab56f3051c4e7d2849d4f43a6a311).

## Cấu trúc dự án

| Thành phần | Vai trò |
| --- | --- |
| [Android](android) | Kotlin và Jetpack Compose cho giao diện chọn địa điểm, xác nhận tuyến và hướng dẫn từng bước. |
| [Cầu nối Android–Python](android/app/src/main/python/campus_nav_android_bridge.py) | Chạy lõi Python trên Android qua Chaquopy. |
| [Lõi định tuyến](src/campus_nav) | Đọc và kiểm tra dữ liệu bản đồ, tìm đường trên đồ thị có hướng. |
| [GitHub Actions](.github/workflows/android-debug-build.yml) | Chạy kiểm thử Android và dựng APK debug. |

## Dựng APK debug

Chuẩn bị JDK 17, Python 3.13, Android SDK Platform 37.0 và Build Tools 36.0.0. Trên Windows, chạy từ thư mục gốc của repo.

```powershell
cd android
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

APK được tạo tại `android/app/build/outputs/apk/debug/app-debug.apk`. [Tài liệu nền tảng Android](android/README.md).
