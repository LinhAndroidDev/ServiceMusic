# Splash

Màn khởi động. Hiện logo trong lúc tải quảng cáo App Open (AdMob), rồi chuyển sang [Khám phá](home.md). Tải được quảng cáo thì hiện quảng cáo toàn màn hình đè lên Khám phá.

## Mở từ đâu

- `startDestination` của `main_nav.xml`: màn đầu tiên khi mở app.
- Tham số: Không có.

## Giao diện

- Nền màu splash, vầng sáng (`splashGlow`) sau logo.
- Logo nốt nhạc trong khối tròn (`splashMark`).
- Tên app "Music App" và dòng phụ "Nghe nhạc mọi lúc".
- Hiệu ứng vào: logo hiện dần và phóng to nhẹ, tên app trượt lên, dòng phụ hiện sau (khoảng 0,4–0,7 giây).
- Thanh tab, mini player và banner mạng đều ẩn trên màn này (xem [Khung chính](main-shell.md)).

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Không cần thao tác | Tự chuyển sang [Khám phá](home.md) khi có kết quả tải quảng cáo |
| Back | Không làm gì (`MainActivity` bỏ qua back ở Splash) |
| Đóng quảng cáo | Quảng cáo tắt, người dùng đang ở [Khám phá](home.md) |

Luồng chạy:

1. `onViewCreated` chạy hiệu ứng vào và gọi `AppOpenAdController.load`.
2. Có kết quả (tải được hoặc lỗi): điều hướng tới `homeFragment`, xoá Splash khỏi back stack (`popUpTo splashFragment inclusive`), không có animation chuyển màn.
3. Nếu tải được: chờ giao dịch điều hướng xong rồi gọi `showIfAvailable` để hiện quảng cáo đè lên [Khám phá](home.md).

## Dữ liệu

- ViewModel: Không có. Fragment dùng trực tiếp `AppOpenAdController` (singleton, inject bằng Hilt).
- `AppOpenAdController`:
  - Tải một quảng cáo App Open và chỉ hiện một lần trong mỗi lần chạy app (`hasShown`).
  - Tải lỗi một lần thì không thử lại trong lần chạy đó (`loadFailed`).
  - Nhiều lời gọi `load` cùng lúc chỉ tạo một request, các callback được gọi chung khi có kết quả.
  - Bản debug (`FLAG_DEBUGGABLE`) dùng đơn vị quảng cáo thử của Google. Bản release dùng đơn vị thật.
- SDK quảng cáo khởi tạo trong `MyApplication` (`MobileAds.initialize`).

## Trường hợp đặc biệt

- **Đang tải:** giữ màn Splash cho tới khi AdMob trả kết quả. Code không đặt thời gian chờ tối đa.
- **Tải quảng cáo lỗi / mất mạng:** vào [Khám phá](home.md) luôn, không hiện quảng cáo.
- **Quảng cáo hiện lỗi:** bỏ qua, người dùng ở lại [Khám phá](home.md).
- **Fragment đã bị gỡ trước khi có kết quả:** không điều hướng, không hiện quảng cáo.

## File liên quan

- [`SplashFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/SplashFragment.kt)
- [`AppOpenAdController.kt`](../../app/src/main/java/com/example/serviceandroid/ads/AppOpenAdController.kt)
- [`MyApplication.kt`](../../app/src/main/java/com/example/serviceandroid/helper/MyApplication.kt)
- [`MainActivity.kt`](../../app/src/main/java/com/example/serviceandroid/MainActivity.kt) — ẩn thanh tab, mini player, banner; chặn back
- [`fragment_splash.xml`](../../app/src/main/res/layout/fragment_splash.xml)
- [`main_nav.xml`](../../app/src/main/res/navigation/main_nav.xml)
