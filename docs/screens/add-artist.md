# Thêm nghệ sĩ

Lưới tất cả ca sĩ trong catalog. Người dùng chọn nhiều ca sĩ rồi bấm "Hoàn thành" để quan tâm cùng lúc.

## Mở từ đâu

- [Nghệ sĩ quan tâm](followed-singers.md) → nút "Thêm nghệ sĩ" (`action_followedSingersFragment_to_addArtistFragment`), chỉ khi đã đăng nhập. Màn trượt từ dưới lên, đóng thì trượt xuống.
- Tham số: Không có.

## Giao diện

- Nút đóng, tiêu đề "Thêm nghệ sĩ".
- Ô tìm kiếm, gợi ý "Tìm kiếm nghệ sĩ", nút xoá chữ hiện khi có chữ.
- Lưới 3 cột (`AddArtistGridAdapter`): avatar tròn và tên. Ca sĩ đang chọn có viền quanh avatar và dấu tích.
- Nút "Hoàn thành" ở dưới.
- Thanh dưới và mini player bị ẩn khi ở màn này (`MainActivity`).

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Bấm nút đóng | Về [Nghệ sĩ quan tâm](followed-singers.md), không lưu gì |
| Gõ vào ô tìm kiếm | Lọc lưới theo tên ca sĩ, không phân biệt dấu (`VietnameseFold.matches`). Lựa chọn đã chọn vẫn giữ |
| Bấm nút xoá chữ | Xoá từ khoá, hiện lại toàn bộ ca sĩ |
| Bấm một ca sĩ | Chọn / bỏ chọn. Không đổi được khi đang lưu |
| Bấm "Hoàn thành" khi chưa chọn ai | Báo "Chọn 1 nghệ sĩ mà bạn quan tâm yêu thích trở lên" |
| Bấm "Hoàn thành" khi đã chọn | Quan tâm lần lượt từng ca sĩ. Xong hết thì báo "Đã quan tâm" và quay về |

## Dữ liệu

- ViewModel: `AddArtistViewModel` — `uiState`: `query`, `singers` (đã lọc), `selectedIds`, `isLoading`, `isSaving`.
- Nguồn danh sách: `FirestoreMusicRepository.getSingers()`, collection `singers` sắp theo `name`. Tải một lần khi mở màn. Lỗi mạng thì thử đọc cache Firestore.
- Ghi: `FollowedSingerRepository.follow()` cho từng ca sĩ, vào `users/{uid}/followedSingers/{singerId}`.
- Màn không đánh dấu sẵn các ca sĩ đã quan tâm. Chọn lại một ca sĩ đã quan tâm thì ghi đè, `createdAt` được đặt lại.

## Trường hợp đặc biệt

- **Trống:** không có ca sĩ (hoặc không khớp từ khoá) thì hiện "Không có nghệ sĩ".
- **Đang lưu:** nút "Hoàn thành" bị khoá.
- **Mất mạng:** báo "Cần kết nối internet để thay đổi nghệ sĩ quan tâm", ở lại màn hình.
- **Chưa đăng nhập:** báo "Bạn cần đăng nhập Google để lưu nghệ sĩ quan tâm theo tài khoản."
- **Lỗi:** báo lỗi từ Firestore, không có thì "Không thể cập nhật nghệ sĩ quan tâm". Ca sĩ đã lưu trước lỗi vẫn được giữ.

## File liên quan

- [`AddArtistFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/library/AddArtistFragment.kt)
- [`AddArtistViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/library/AddArtistViewModel.kt)
- [`AddArtistGridAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/AddArtistGridAdapter.kt)
- [`FollowedSingerRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/artist/FollowedSingerRepository.kt)
- [`FirestoreMusicRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/firestore/FirestoreMusicRepository.kt)
- [`VietnameseFold.kt`](../../app/src/main/java/com/example/serviceandroid/utils/VietnameseFold.kt)
- [`MainActivity.kt`](../../app/src/main/java/com/example/serviceandroid/MainActivity.kt) — ẩn thanh dưới cho `addArtistFragment`
- [`fragment_add_artist.xml`](../../app/src/main/res/layout/fragment_add_artist.xml)
- [`item_add_artist.xml`](../../app/src/main/res/layout/item_add_artist.xml)
- [`custom_search_view.xml`](../../app/src/main/res/layout/custom_search_view.xml)
