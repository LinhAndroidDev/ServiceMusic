# Chi tiết playlist

Ảnh bìa, tên và danh sách bài của một playlist. Từ đây phát bài, xoá bài, thêm bài, sửa hoặc xoá playlist.

## Mở từ đâu

- [Thư viện](library.md) → bấm một playlist (`action_libraryFragment_to_playlistDetailFragment`), kèm shared element cho ảnh bìa và tên.
- Tham số:
  - `playlistId` (String) — id playlist trong Firestore. Bắt buộc.
  - `playlistTitle` (String, mặc định "") — tên hiện ngay khi mở, trước khi Firestore trả về.
  - `playlistCoverUrl` (String, mặc định "") — ảnh bìa hiện ngay khi mở, dùng cho hiệu ứng chuyển cảnh.

## Giao diện

- Nút quay lại bên trái, nút menu playlist bên phải.
- Ảnh bìa (bo góc) và tên playlist ở giữa.
- Dòng phụ: "%d bài hát · Công khai" hoặc "%d bài hát · Riêng tư". Chưa có thông tin playlist thì "%d bài hát".
- Danh sách bài (`PagerNewReleaseAdapter`, kiểu `TYPE_NATIONAL`): ảnh, tên bài, ca sĩ, nút tuỳ chọn.

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Bấm quay lại | Về [Thư viện](library.md), shared element chạy ngược |
| Bấm một bài | Phát bài đó, hàng đợi là cả playlist theo thứ tự đang hiện, mở [trình phát](music-player.md) |
| Bấm nút tuỳ chọn của một bài | Mở `BottomSheetOptionMusic` có thêm mục "Xoá nhạc khỏi playlist này" |
| "Xoá nhạc khỏi playlist này" | Xoá bài khỏi playlist. Thành công báo "Đã xoá khỏi playlist" |
| Các mục khác trong sheet | "Tải về" / "Xóa khỏi Đã tải", "Thêm vào thư viện" / bỏ yêu thích, "Thêm vào playlist" |
| Bấm nút menu | Mở `BottomSheetPlaylistMenu` tiêu đề "Playlist" |
| Menu → "Thêm bài hát" | Mở màn [Thêm bài vào playlist](add-playlist-songs.md) (`action_playlistDetailFragment_to_addPlaylistSongsFragment`, truyền `playlistId`) |
| Menu → "Chỉnh sửa playlist" | Mở màn [Sửa playlist](edit-playlist.md) (`action_playlistDetailFragment_to_editPlaylistFragment`, truyền `playlistId`) |
| Menu → "Xoá playlist" | Dialog "Xoá playlist?" / "Playlist và các bài hát trong đó sẽ bị xoá khỏi tài khoản." với nút "Xoá" / "Huỷ" |
| Dialog xoá → "Xoá" | Xoá mọi bài rồi xoá playlist. Thành công báo "Đã xoá playlist" và quay về [Thư viện](library.md) |

## Dữ liệu

- ViewModel: `PlaylistDetailViewModel` — `playlistId` (đọc từ `SavedStateHandle`), `playlist` (tên, công khai, số bài, ảnh bìa), `songs`. Có `removeSong` và `deletePlaylist`.
- Nguồn: `PlaylistRepository`, Firestore `users/{uid}/playlists/{playlistId}` và collection con `songs`, nghe realtime. Bài sắp theo `order`, rồi theo `addedAt`.
- Ảnh bìa trên màn này lấy theo ảnh bài đầu tiên. Playlist chưa có bài thì dùng icon `ic_playlist`.
- Xoá bài: cập nhật `songCount` và đặt `coverUrl` theo bài đầu còn lại.
- Danh sách tự cập nhật khi quay về từ Thêm bài hoặc Sửa playlist.
- Kết quả lỗi hiển thị qua `MainActivity.showPlaylistMutation`.

## Shared element

- Tên transition: `playlist_cover_<id>` và `playlist_title_<id>` (`PlaylistSharedElement`), đặt giống nhau ở `item_user_playlist` và ở màn này.
- Màn hình hoãn hiệu ứng vào tối đa 400 ms, chờ ảnh bìa từ `playlistCoverUrl` tải xong rồi mới chạy (`android.R.transition.move`).

## Trường hợp đặc biệt

- **Trống:** "Chưa có bài hát trong playlist". Trạng thái này cũng hiện trong lúc chờ Firestore trả bài về.
- **Mất mạng:** xoá bài hoặc xoá playlist báo "Cần kết nối internet để thay đổi playlist".
- **Chưa đăng nhập:** playlist và danh sách bài trống. Thao tác ghi hiện dialog "Đăng nhập để dùng playlist".
- **Lỗi:** báo lỗi từ Firestore, không có thì "Không thể cập nhật playlist".

## File liên quan

- [`PlaylistDetailFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/playlist/PlaylistDetailFragment.kt)
- [`PlaylistDetailViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/playlist/PlaylistDetailViewModel.kt)
- [`PlaylistRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/playlist/PlaylistRepository.kt)
- [`UserPlaylist.kt`](../../app/src/main/java/com/example/serviceandroid/data/playlist/UserPlaylist.kt)
- [`BottomSheetPlaylistMenu.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetPlaylistMenu.kt)
- [`BottomSheetOptionMusic.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetOptionMusic.kt)
- [`DialogConfirm.kt`](../../app/src/main/java/com/example/serviceandroid/custom/DialogConfirm.kt)
- [`PlaylistSharedElement.kt`](../../app/src/main/java/com/example/serviceandroid/utils/PlaylistSharedElement.kt)
- [`PagerNewReleaseAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/PagerNewReleaseAdapter.kt)
- [`MainActivity.kt`](../../app/src/main/java/com/example/serviceandroid/MainActivity.kt) — `showPlaylistMutation`
- [`fragment_playlist_detail.xml`](../../app/src/main/res/layout/fragment_playlist_detail.xml)
- [`layout_bottom_sheet_playlist_menu.xml`](../../app/src/main/res/layout/layout_bottom_sheet_playlist_menu.xml)
- [`layout_bottom_sheet_option_music.xml`](../../app/src/main/res/layout/layout_bottom_sheet_option_music.xml)
