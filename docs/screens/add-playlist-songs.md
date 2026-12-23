# Thêm bài vào playlist

Gợi ý bài ngẫu nhiên và ô tìm kiếm để thêm bài vào một playlist. Bấm một bài là thêm ngay.

## Mở từ đâu

- [Chi tiết playlist](playlist-detail.md) → menu → "Thêm bài hát" (`action_playlistDetailFragment_to_addPlaylistSongsFragment`).
- Tham số: `playlistId` (String) — playlist sẽ nhận bài.

## Giao diện

- Nút quay lại, tiêu đề "Thêm bài hát vào playlist".
- Ô tìm kiếm, gợi ý "Tìm kiếm bài hát, nghệ sĩ...", nút xoá chữ hiện khi có chữ.
- Danh sách bài (`PagerNewReleaseAdapter`, kiểu `TYPE_NATIONAL`, ẩn nút tuỳ chọn): ảnh, tên bài, ca sĩ.

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Bấm quay lại | Về [Chi tiết playlist](playlist-detail.md) |
| Ô tìm kiếm trống | Hiện tối đa 20 bài ngẫu nhiên từ top catalog, bỏ các bài đã có trong playlist |
| Gõ từ khoá | Sau 350 ms, tìm trong catalog (bài mới + top) theo tên bài, ca sĩ, thể loại, không phân biệt dấu. Tối đa 20 kết quả. Bài đã có trong playlist hiện mờ |
| Bấm nút xoá chữ | Xoá từ khoá, quay về danh sách gợi ý |
| Bấm một bài chưa có trong playlist | Thêm bài vào playlist, báo "Đã thêm vào <tên playlist>". Ở chế độ gợi ý thì bài biến khỏi danh sách. Ở chế độ tìm kiếm thì bài chuyển sang mờ |
| Bấm một bài đã có trong playlist | Báo "Bài hát đã có trong playlist", không ghi |

## Dữ liệu

- ViewModel: `AddPlaylistSongsViewModel` — `uiState`: `query`, `songs`, `addedSongIds`, `isLoading`. Giữ thêm tên và ảnh bìa hiện tại của playlist.
- Bài đã có trong playlist: `PlaylistRepository.observeSongs(playlistId)`, realtime.
- Catalog: `SongRepository` (`getTopPlaylist`, `getLatestPlaylist`). Cache trống thì tải lại từ Firestore trước (`refreshTopPlaylist`, `refreshPlaylist`).
- Lọc từ khoá: `SearchCatalog.mergeSongs` và `SearchCatalog.filterSongs`.
- Thêm bài: `PlaylistRepository.addSong` ghi vào `users/{uid}/playlists/{playlistId}/songs/{songId}` với `order` = lớn nhất + 1, tăng `songCount`. Playlist chưa có ảnh bìa thì lấy ảnh bài vừa thêm.
- Kết quả hiển thị qua `MainActivity.showPlaylistMutation`.

## Trường hợp đặc biệt

- **Trống:** không có gợi ý hoặc không có kết quả thì hiện "Không có bài hát".
- **Mất mạng:** thêm bài báo "Cần kết nối internet để thay đổi playlist".
- **Chưa đăng nhập:** thêm bài hiện dialog "Đăng nhập để dùng playlist".
- **Lỗi:** báo lỗi từ Firestore, không có thì "Không thể cập nhật playlist".

## File liên quan

- [`AddPlaylistSongsFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/playlist/AddPlaylistSongsFragment.kt)
- [`AddPlaylistSongsViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/playlist/AddPlaylistSongsViewModel.kt)
- [`PlaylistRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/playlist/PlaylistRepository.kt)
- [`SongRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/repository/SongRepository.kt)
- [`SearchCatalog.kt`](../../app/src/main/java/com/example/serviceandroid/data/search/SearchCatalog.kt)
- [`PagerNewReleaseAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/PagerNewReleaseAdapter.kt)
- [`MainActivity.kt`](../../app/src/main/java/com/example/serviceandroid/MainActivity.kt) — `showPlaylistMutation`
- [`fragment_add_playlist_songs.xml`](../../app/src/main/res/layout/fragment_add_playlist_songs.xml)
- [`custom_search_view.xml`](../../app/src/main/res/layout/custom_search_view.xml)
