# Sửa playlist

Đổi tên, đổi chế độ công khai và kéo thả để sắp lại thứ tự bài trong playlist.

## Mở từ đâu

- [Chi tiết playlist](playlist-detail.md) → menu → "Chỉnh sửa playlist" (`action_playlistDetailFragment_to_editPlaylistFragment`).
- Tham số: `playlistId` (String) — playlist cần sửa.

## Giao diện

- Nút quay lại, tiêu đề "Chỉnh sửa playlist", nút "Lưu" bên phải.
- Ô tên playlist (gợi ý "Tên playlist").
- Hàng "Công khai" với công tắc.
- Danh sách bài (`EditPlaylistSongAdapter`): ảnh, tên bài, ca sĩ, tay nắm kéo bên phải. Dòng đang kéo hiện bóng đổ trên và dưới.

Tên và công tắc được điền một lần khi playlist tải xong. Thay đổi sau đó trên Firestore không ghi đè những gì người dùng đang gõ.

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Bấm quay lại | Về [Chi tiết playlist](playlist-detail.md). Tên và chế độ công khai chưa bấm "Lưu" thì bỏ |
| Nhấn giữ tay nắm của một bài rồi kéo lên / xuống | Đổi vị trí bài. Nhấn giữ ở chỗ khác trên dòng thì không kéo |
| Thả bài sau khi kéo | Lưu thứ tự mới lên Firestore ngay, không cần bấm "Lưu". Ảnh bìa playlist đổi theo bài đầu tiên |
| Bấm "Lưu" khi tên trống | Báo "Nhập tên playlist" |
| Bấm "Lưu" khi có tên | Lưu tên và chế độ công khai. Thành công báo "Đã lưu playlist" và quay về |

Màn này không có thao tác xoá bài. Xoá bài làm ở [Chi tiết playlist](playlist-detail.md) ("Xoá nhạc khỏi playlist này").

## Dữ liệu

- ViewModel: `EditPlaylistViewModel` — `playlist`, `songs` (realtime), `savePlaylist(title, isPublic)`, `persistOrder(songs)`.
- Nguồn: `PlaylistRepository`, Firestore `users/{uid}/playlists/{playlistId}` và collection con `songs`.
- Lưu thứ tự: `reorderSongs` ghi `order` = vị trí mới cho từng bài trong một batch, kèm `coverUrl` = ảnh bài đầu.
- Lưu tên: `updatePlaylist` ghi `title`, `isPublic`, `updatedAt`.
- Trong lúc đang kéo, dữ liệu mới từ Firestore không được đổ vào danh sách để khỏi làm nhảy dòng.
- Kết quả lỗi hiển thị qua `MainActivity.showPlaylistMutation`.

## Trường hợp đặc biệt

- **Mất mạng:** lưu tên hoặc thứ tự báo "Cần kết nối internet để thay đổi playlist". Lưu thứ tự lỗi thì danh sách vẫn giữ thứ tự vừa kéo trên màn hình.
- **Chưa đăng nhập:** tên và danh sách trống. Thao tác ghi hiện dialog "Đăng nhập để dùng playlist".
- **Lỗi:** báo lỗi từ Firestore, không có thì "Không thể cập nhật playlist".

## File liên quan

- [`EditPlaylistFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/playlist/EditPlaylistFragment.kt)
- [`EditPlaylistViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/playlist/EditPlaylistViewModel.kt)
- [`EditPlaylistSongAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/EditPlaylistSongAdapter.kt)
- [`PlaylistRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/playlist/PlaylistRepository.kt)
- [`MainActivity.kt`](../../app/src/main/java/com/example/serviceandroid/MainActivity.kt) — `showPlaylistMutation`
- [`fragment_edit_playlist.xml`](../../app/src/main/res/layout/fragment_edit_playlist.xml)
- [`item_edit_playlist_song.xml`](../../app/src/main/res/layout/item_edit_playlist_song.xml)
