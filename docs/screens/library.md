# Thư viện

Tab "Thư viện": lối vào bài yêu thích, bài đã tải, nghệ sĩ quan tâm, xem nhanh bài nghe gần đây và danh sách playlist của tài khoản.

## Mở từ đâu

- Tab "Thư viện" trên thanh dưới (`R.id.nav_library` → `libraryFragment`).
- Tham số: Không có.

## Giao diện

- **Header**: tiêu đề "Thư viện", nút tìm kiếm, nút micro.
- **Hàng mục thư viện** (cuộn ngang, `LibraryAdapter`): "Bài hát yêu thích", "Đã tải", "Nghệ sĩ", "Upload", "MV". Ba mục đầu có số đếm. Số bằng 0 thì ẩn số.
- **"Nghe gần đây"**: tối đa 5 bài cuộn ngang. Có hơn 5 bài thì cuối hàng có thẻ "Xem tất cả".
- **"Playlist"**: nút tạo playlist bên phải tiêu đề, bên dưới là danh sách playlist. Mỗi dòng có ảnh bìa, tên, và dòng phụ "%d bài hát · Công khai" hoặc "%d bài hát · Riêng tư".

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Bấm nút tìm kiếm | Mở màn [Tìm kiếm](search.md) (`action_libraryFragment_to_fragmentSearchSong`) |
| Bấm micro | Tìm bằng giọng nói (`VoiceSearch`), có kết quả thì mở [Tìm kiếm](search.md) với từ khoá đó |
| Bấm "Bài hát yêu thích" | Mở màn [Bài hát yêu thích](favourite-songs.md) (`navigate(R.id.favouriteSongFragment)`) |
| Bấm "Đã tải" | Mở màn [Bài đã tải](downloaded-songs.md) (`navigate(R.id.downloadedSongsFragment)`) |
| Bấm "Nghệ sĩ" | Mở màn [Nghệ sĩ quan tâm](followed-singers.md) (`navigate(R.id.followedSingersFragment)`) |
| Bấm "Upload" / "MV" | Không làm gì (chưa gắn xử lý) |
| Bấm một bài ở "Nghe gần đây" | Phát bài đó, hàng đợi là 5 bài đang hiện, mở [trình phát](music-player.md) (`MusicPlayerLauncher`) |
| Bấm "Xem tất cả" | Mở màn [Nghe gần đây](recent-history.md) (`action_libraryFragment_to_recentHistoryFragment`) |
| Bấm một playlist | Mở [Chi tiết playlist](playlist-detail.md) với `playlistId`, `playlistTitle`, `playlistCoverUrl`. Ảnh bìa và tên chạy hiệu ứng shared element |
| Bấm nút tạo playlist | Chưa đăng nhập thì hỏi đăng nhập trước. Đã đăng nhập thì mở dialog "Tạo playlist" |
| Dialog "Tạo playlist": nhập tên, bật/tắt "Công khai", bấm "Tạo" | Tên trống thì báo "Nhập tên playlist". Có tên thì tạo playlist, thành công báo "Đã tạo playlist" |
| Dialog "Tạo playlist": bấm "Huỷ" | Đóng dialog |

Dialog "Tạo playlist" tự focus ô tên và mở bàn phím. Công tắc "Công khai" bật sẵn.

## Dữ liệu

- `FragmentFavouriteSongViewModel` (dùng chung với màn Yêu thích, scope activity) — `favouriteCount`.
- `DownloadedSongsViewModel` — `count`: số bài tải xong trong Room.
- `FollowedSingerRepository.observeFollowed()` (inject thẳng vào fragment) — số nghệ sĩ quan tâm.
- `RecentHistoryViewModel` — `previewSongs` (5 bài đầu), `showSeeAll`, `isLoading`.
- `PlaylistViewModel` — `playlists`, và `createPlaylist(title, isPublic)`.
- Nguồn playlist: `PlaylistRepository`, Firestore `users/{uid}/playlists`, sắp theo `createdAt` mới nhất trước, nghe realtime.
- Kết quả ghi playlist hiển thị qua `MainActivity.showPlaylistMutation`.

## Trường hợp đặc biệt

- **Đang tải:** phần "Nghe gần đây" hiện vòng xoay (`recentHistoryProgress`).
- **Trống:** "Chưa có bài hát đã nghe gần đây" và "Chưa có playlist".
- **Mất mạng:** tạo playlist báo "Cần kết nối internet để thay đổi playlist".
- **Chưa đăng nhập:** danh sách playlist, số yêu thích và số nghệ sĩ đều trống / bằng 0. Bấm tạo playlist thì hiện dialog "Đăng nhập để dùng playlist" với nút "Đăng nhập" / "Để sau". Đăng nhập xong thì mở luôn dialog tạo playlist.
- **Quay lại từ [Chi tiết playlist](playlist-detail.md):** màn hình hoãn hiệu ứng vào tối đa 500 ms, cuộn tới playlist vừa mở rồi mới chạy shared element ngược.

## File liên quan

- [`LibraryFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/library/LibraryFragment.kt)
- [`PlaylistViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/library/PlaylistViewModel.kt)
- [`RecentHistoryViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/library/RecentHistoryViewModel.kt)
- [`FragmentFavouriteSongViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/favourite_song/FragmentFavouriteSongViewModel.kt)
- [`DownloadedSongsViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/downloaded/DownloadedSongsViewModel.kt)
- [`DialogCreatePlaylist.kt`](../../app/src/main/java/com/example/serviceandroid/custom/DialogCreatePlaylist.kt)
- [`VoiceSearch.kt`](../../app/src/main/java/com/example/serviceandroid/custom/VoiceSearch.kt)
- [`LibraryAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/LibraryAdapter.kt)
- [`ListenRecentAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/ListenRecentAdapter.kt)
- [`UserPlaylistAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/UserPlaylistAdapter.kt)
- [`PlaylistRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/playlist/PlaylistRepository.kt)
- [`FollowedSingerRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/artist/FollowedSingerRepository.kt)
- [`MainActivity.kt`](../../app/src/main/java/com/example/serviceandroid/MainActivity.kt) — `ensureSignedInForPlaylist`, `showPlaylistMutation`
- [`fragment_library.xml`](../../app/src/main/res/layout/fragment_library.xml)
- [`layout_dialog_create_playlist.xml`](../../app/src/main/res/layout/layout_dialog_create_playlist.xml)
- [`item_user_playlist.xml`](../../app/src/main/res/layout/item_user_playlist.xml)
