# Quy tắc dự án ServiceMusic

Tổng quan dự án, cách chạy và kiến trúc: [README.md](README.md).

## Tài liệu màn hình (bắt buộc)

Mỗi màn hình có một file mô tả trong [`docs/screens/`](docs/screens/README.md).

- Sửa code làm đổi hành vi của một màn hình thì **cập nhật file tài liệu của màn hình đó trong cùng commit**. Đổi hành vi gồm: thao tác, điều hướng, tham số, nguồn dữ liệu, cách xử lý khi đang tải / trống / mất mạng / chưa đăng nhập / lỗi, hoặc đổi tên / di chuyển / xoá file nằm trong mục "File liên quan".
- Sửa code dùng chung (service, repository, adapter, custom view) thì tìm tên class trong `docs/screens/` và cập nhật mọi màn hình bị ảnh hưởng.
- Thêm màn hình thì tạo file theo mẫu trong [`docs/screens/README.md`](docs/screens/README.md) và thêm vào bảng ở đó. Xoá màn hình thì xoá file và dòng tương ứng.
- Không cần cập nhật khi chỉ đổi style, đổi tên biến nội bộ, hoặc refactor không đổi hành vi.
- Nhắc tới màn hình khác (nơi một nút dẫn tới, hoặc nơi mở ra màn này) thì luôn link tới file tài liệu của màn đó, và giữ hai chiều khớp nhau: A ghi "mở B" thì B ghi A trong "Mở từ đâu". Đổi điều hướng thì cập nhật cả sơ đồ điều hướng trong `docs/screens/README.md`. Chi tiết: mục "Liên kết giữa các màn hình" ở đó.
- Tài liệu chỉ mô tả điều code đang làm. Viết bằng tiếng Việt, câu ngắn, nhãn giao diện ghi đúng như trong `strings.xml`.
- Khi báo cáo xong một thay đổi, nêu rõ đã cập nhật file tài liệu nào, hoặc vì sao không cần.

## Lỗi đã biết

Danh sách lỗi chưa sửa nằm ở [`docs/known-issues.md`](docs/known-issues.md), mỗi lỗi có mã (ví dụ `R1`).

- Sửa một lỗi trong danh sách thì xoá dòng đó trong cùng commit và ghi mã lỗi trong commit message.
- Lỗi ghi "Chưa xác minh" thì đọc lại code để xác nhận trước khi sửa.
- Phát hiện lỗi mới mà chưa sửa ngay thì thêm vào file, đúng nhóm màn hình, với mã mới. Không dùng lại mã đã xoá.
- Cập nhật bảng "Tổng quan" khi thêm hoặc xoá lỗi.

## Tài liệu khác

Đổi cách cài đặt, cấu hình hay tính năng lớn thì cập nhật cả [README.md](README.md). Đổi backend Radio thì cập nhật [`supabase/README.md`](supabase/README.md).

## Quy ước code

- Ảnh tròn: dùng `ImageView` thường và để Coil (`CircleCropTransformation`) hoặc Glide (`circleCrop()`) cắt tròn. Không thêm lại thư viện `CircleImageView`: nó chỉ vẽ khung đầu của crossfade nên ảnh bị kẹt ở placeholder.
- Không đặt ảnh bài hát làm ảnh mặc định trong layout. Dùng placeholder xám (`bg_grey_corner_5`, `bg_grey_circle`). Ảnh chỉ cho bản xem trước dùng `tools:src`.
- App khoá màn hình dọc (`MainActivity`, `screenOrientation="portrait"`). Layout chỉ cần thiết kế cho chiều dọc.

## Bảo mật

- `local.properties` chứa `SUPABASE_URL` và `SUPABASE_ANON_KEY` và đã nằm trong `.gitignore`. Không commit file này, không in giá trị khoá ra log.
- App chỉ được dùng khoá Supabase publishable / anon. Không bao giờ đưa khoá secret / service_role, mật khẩu database hay `RADIO_CRON_SECRET` vào app, repo hay tài liệu.
- `supabase/cron.sql` trong repo chỉ giữ chữ giữ chỗ `<PROJECT_REF>` và `<CRON_SECRET>`. Giá trị thật chỉ điền trong SQL Editor.

## Build & kiểm thử

```bash
sh ./gradlew :app:assembleDebug
sh ./gradlew :app:testDebugUnitTest
```

`gradlew` có thể chưa có quyền chạy, nên gọi qua `sh`.
