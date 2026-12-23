# Bài hát theo chủ đề

Danh sách bài hát của một chủ đề trên Khám phá: "BXH Nhạc Mới", "Top 100" hoặc một thể loại.

## Mở từ đâu

- Bấm một thẻ trong mục "Chủ đề & thể loại" ở [Khám phá](home.md), qua action `action_homeFragment_to_categorySongsFragment` (Safe Args).
- Tham số:
  - `title` (String) — tên chủ đề, hiện làm tiêu đề màn.
  - `mode` (String) — tên của `CategorySongsMode`: `LATEST`, `TOP` hoặc `CATEGORY`. Giá trị lạ thì coi là `CATEGORY`.
  - `categoryId` (String, mặc định `""`) — id thể loại, chỉ dùng khi `mode = CATEGORY`.

| Thẻ trên [Khám phá](home.md) | `mode` | `categoryId` |
|-------------------|--------|--------------|
| "BXH Nhạc Mới" | `LATEST` | `""` |
| "Top 100" | `TOP` | `""` |
| Thẻ thể loại | `CATEGORY` | id của thể loại |

## Giao diện

Từ trên xuống, cả màn cuộn trong `NestedScrollView`:

- Nút quay lại.
- Tiêu đề (`title`).
- Số bài: "%d bài hát".
- Vòng tải (`ProgressBar`) khi đang tải.
- Danh sách bài dọc: ảnh, tên bài, ca sĩ, nhãn "Hôm nay", nút tuỳ chọn.
- Khi không có bài: icon và dòng "Chưa có bài hát thuộc thể loại này".
- Khoảng trống cuối danh sách để không bị mini player che.

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Bấm nút quay lại | `popBackStack()`, về [Khám phá](home.md) |
| Bấm một bài | Hàng đợi phát = toàn bộ danh sách đang hiện. Phát bài đó và mở [trình phát](music-player.md) với `preservePlayback = true` |
| Bấm nút tuỳ chọn (⋮) của một bài | Mở bottom sheet tuỳ chọn bài hát (`BottomSheetOptionMusic`). Các dòng giống [Khám phá](home.md#thao-tác). Bỏ yêu thích dùng hộp thoại xác nhận mặc định của sheet |

Màn này không có kéo để tải lại.

## Dữ liệu

- ViewModel: `CategorySongsViewModel` — đọc tham số từ `SavedStateHandle`, giữ `uiState` gồm `songs` và `isLoading`. Tải một lần trong `init`.
- Nguồn: `FirestoreMusicRepository`, không qua cache của `SongRepository`:
  - `LATEST` → `getLatestSongs()`: 50 bài mới nhất theo `createdAt`.
  - `TOP` → `getTopSongs()`: 50 bài nhiều lượt nghe nhất theo `views`.
  - `CATEGORY` → `getSongsByCategory(categoryId)`: tối đa 50 bài có `categoryId` khớp. `categoryId` trống thì trả về danh sách rỗng.

## Trường hợp đặc biệt

- **Đang tải:** hiện vòng tải, ẩn danh sách và dòng trống. Dòng số bài hiện "0 bài hát".
- **Trống:** ẩn danh sách, hiện "Chưa có bài hát thuộc thể loại này".
- **Lỗi:** lỗi khi đọc được nuốt và trả về danh sách rỗng, nên hiện giống trường hợp trống. Không có thông báo lỗi riêng.
- **Mất mạng:** Firestore đọc từ cache trên máy. Cache không có thì hiện trống.
- **Chưa đăng nhập:** chỉ ảnh hưởng thao tác yêu thích / playlist trong bottom sheet.

## File liên quan

- [`CategorySongsFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/category/CategorySongsFragment.kt)
- [`CategorySongsViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/category/CategorySongsViewModel.kt) — gồm `CategorySongsMode`, `CategorySongsUiState`
- [`PagerNewReleaseAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/PagerNewReleaseAdapter.kt)
- [`BottomSheetOptionMusic.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetOptionMusic.kt)
- [`FirestoreMusicRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/firestore/FirestoreMusicRepository.kt)
- [`HomeFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/home/HomeFragment.kt) — `openTopic`, nơi truyền tham số
- [`fragment_category_songs.xml`](../../app/src/main/res/layout/fragment_category_songs.xml)
- [`item_pager_new_release.xml`](../../app/src/main/res/layout/item_pager_new_release.xml)
- [`main_nav.xml`](../../app/src/main/res/navigation/main_nav.xml)
