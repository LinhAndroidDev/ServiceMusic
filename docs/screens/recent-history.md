# Nghe gần đây

Danh sách đầy đủ các bài đã nghe gần đây, bài mới nghe nhất ở trên.

## Mở từ đâu

- [Thư viện](library.md) → thẻ "Xem tất cả" cuối hàng "Nghe gần đây" (`action_libraryFragment_to_recentHistoryFragment`). Thẻ này chỉ có khi lịch sử có hơn 5 bài.
- Tham số: Không có.

## Giao diện

- Nút quay lại, tiêu đề "Nghe gần đây".
- Dòng đếm: "%d bài hát".
- Danh sách bài (`PagerNewReleaseAdapter`, kiểu `TYPE_NATIONAL`): ảnh, tên bài, ca sĩ, nút tuỳ chọn. Tối đa 100 bài.

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Bấm quay lại | Về [Thư viện](library.md) |
| Bấm một bài | Phát bài đó, hàng đợi là cả danh sách đang hiện, mở [trình phát](music-player.md) |
| Bấm nút tuỳ chọn của một bài | Mở `BottomSheetOptionMusic`: "Tải về" / "Xóa khỏi Đã tải", "Thêm vào thư viện" / bỏ yêu thích, "Thêm vào playlist" |

## Dữ liệu

- ViewModel: `RecentHistoryViewModel` — `uiState`: `songs` (tối đa 100), `previewSongs` (5 bài đầu, dùng ở Thư viện), `showSeeAll`, `isLoading`.
- Nguồn: `RecentHistoryRepository`, đổi theo trạng thái đăng nhập:
  - Chưa đăng nhập: Room, bảng `recent_song` (`RecentSongDao`), sắp theo `lastPlayedAt`. Giữ tối đa 100 bài.
  - Đã đăng nhập: Firestore `users/{uid}/recentSongs`, sắp theo `lastPlayedAt`, nghe realtime.
- Ghi lịch sử: `MusicService` gọi `recordSong` mỗi khi một bài mới bắt đầu phát. Mỗi lần ghi tăng `playCount`.
- Vừa đăng nhập mà máy còn lịch sử local thì màn Cá nhân hỏi "Đồng bộ lịch sử nghe?". "Đồng bộ" đẩy lịch sử lên Firestore rồi xoá bản local. "Không đồng bộ" xoá bản local.

## Trường hợp đặc biệt

- **Đang tải:** không có vòng xoay. Trạng thái trống bị ẩn cho tới khi có dữ liệu.
- **Trống:** "Chưa có bài hát đã nghe gần đây".
- **Lỗi:** lỗi đọc dữ liệu thì hiện như danh sách trống.
- **Chưa đăng nhập:** vẫn dùng được, đọc lịch sử trên máy.

## File liên quan

- [`RecentHistoryFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/library/RecentHistoryFragment.kt)
- [`RecentHistoryViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/library/RecentHistoryViewModel.kt)
- [`RecentHistoryRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/recent/RecentHistoryRepository.kt)
- [`RecentSongDao.kt`](../../app/src/main/java/com/example/serviceandroid/database/dao/RecentSongDao.kt)
- [`RecentSongEntity.kt`](../../app/src/main/java/com/example/serviceandroid/database/RecentSongEntity.kt)
- [`MusicService.kt`](../../app/src/main/java/com/example/serviceandroid/service/MusicService.kt) — `recordSong`
- [`ProfileViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/profile/ProfileViewModel.kt) — đồng bộ lịch sử local
- [`BottomSheetOptionMusic.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetOptionMusic.kt)
- [`PagerNewReleaseAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/PagerNewReleaseAdapter.kt)
- [`fragment_recent_history.xml`](../../app/src/main/res/layout/fragment_recent_history.xml)
