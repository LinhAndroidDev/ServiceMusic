# Đã tải

Danh sách bài đã tải xong về máy. Phát được khi không có mạng.

## Mở từ đâu

- [Thư viện](library.md) → mục "Đã tải" (`navigate(R.id.downloadedSongsFragment)`).
- Banner mất mạng của [Khung chính](main-shell.md) (`MainActivity`) → nút "Nhạc đã tải" (chỉ hiện khi offline). Đang ở màn này thì không mở thêm.
- Tham số: Không có.

## Giao diện

- Nút quay lại, tiêu đề "Đã tải".
- Dòng đếm: "%d bài hát . Đã lưu trên máy".
- Danh sách bài (`PagerNewReleaseAdapter`, kiểu `TYPE_NATIONAL`): ảnh, tên bài, ca sĩ, nút tuỳ chọn. Mới tải nhất ở trên.
- Nút "PHÁT NGẪU NHIÊN", hàng "Lọc" / sắp xếp và thẻ hướng dẫn lọc có trong layout nhưng luôn ẩn.

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Bấm quay lại | Về màn trước |
| Bấm một bài | Phát bài đó, hàng đợi là danh sách đang hiện, mở [trình phát](music-player.md) |
| Bấm nút tuỳ chọn của một bài | Mở `BottomSheetOptionMusic` (xem dưới) |

`BottomSheetOptionMusic` mở từ màn này:

| Mục | Kết quả |
|-----|---------|
| "Xóa khỏi Đã tải" | Huỷ việc tải nếu còn, xoá file audio và lyric, xoá dòng Room. Báo "Đã xoá bài hát khỏi Đã tải". Bài biến khỏi danh sách |
| "Thêm vào thư viện" / "Đã thêm vào thư viện" | Thêm vào yêu thích, hoặc hỏi xác nhận rồi bỏ yêu thích |
| "Thêm vào playlist" | Kiểm tra đăng nhập, rồi mở `BottomSheetPickPlaylist` |

## Dữ liệu

- ViewModel: `DownloadedSongsViewModel` — `songs` (bài có trạng thái `COMPLETED`), `count`.
- Nguồn: Room, bảng `downloaded_song` (`DownloadedSongDao`, `ORDER BY downloadedAt DESC`) qua `DownloadedSongRepository`.
- File lưu trong `filesDir/downloads/audio` và `filesDir/downloads/lyrics`.
- Tải bài: "Tải về" trong `BottomSheetOptionMusic` ở các màn khác → `DownloadScheduler.enqueue` → `SongDownloadWorker` (WorkManager, cần mạng, mỗi bài một unique work). Trạng thái: `QUEUED` → `DOWNLOADING` → `COMPLETED` hoặc `FAILED`. Lỗi thì thử lại tối đa 5 lần. Lyric tải kèm, lỗi lyric không làm hỏng bài.
- Chỉ bài `COMPLETED` hiện ở màn này.
- Khi phát, `MusicService` dùng file trên máy nếu còn, không có thì stream `audioUrl`.

## Trường hợp đặc biệt

- **Trống:** "Chưa có bài hát đã tải" và dòng phụ "Một số tính năng có thể tạm thời không khả dụng".
- **Mất mạng:** danh sách vẫn hiện (Room). Bài đã tải phát từ file trên máy.
- **Chưa đăng nhập:** không ảnh hưởng, dữ liệu nằm trên máy.

## File liên quan

- [`DownloadedSongsFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/downloaded/DownloadedSongsFragment.kt)
- [`DownloadedSongsViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/downloaded/DownloadedSongsViewModel.kt)
- [`DownloadedSongRepository.kt`](../../app/src/main/java/com/example/serviceandroid/database/repository/DownloadedSongRepository.kt)
- [`DownloadedSongDao.kt`](../../app/src/main/java/com/example/serviceandroid/database/dao/DownloadedSongDao.kt)
- [`DownloadedSongEntity.kt`](../../app/src/main/java/com/example/serviceandroid/database/DownloadedSongEntity.kt)
- [`DownloadStatus.kt`](../../app/src/main/java/com/example/serviceandroid/database/DownloadStatus.kt)
- [`DownloadScheduler.kt`](../../app/src/main/java/com/example/serviceandroid/download/DownloadScheduler.kt)
- [`SongDownloadWorker.kt`](../../app/src/main/java/com/example/serviceandroid/download/SongDownloadWorker.kt)
- [`BottomSheetOptionMusic.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetOptionMusic.kt)
- [`BottomSheetOptionMusicViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetOptionMusicViewModel.kt)
- [`PagerNewReleaseAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/PagerNewReleaseAdapter.kt)
- [`MainActivity.kt`](../../app/src/main/java/com/example/serviceandroid/MainActivity.kt) — `navigateToDownloadedSongs`
- [`fragment_downloaded_songs.xml`](../../app/src/main/res/layout/fragment_downloaded_songs.xml)
