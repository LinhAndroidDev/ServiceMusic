# Trình phát nhạc

Player toàn màn hình: xem bài đang phát, điều khiển phát, xem thông tin ca sĩ và lyric. Khi đang nghe Radio live thì một số nút bị khoá.

## Mở từ đâu

- Không nằm trong `main_nav.xml`. `FragmentMusic` là một `BottomSheetDialogFragment` mở toàn màn hình qua `MusicPlayerLauncher.open(...)` (tag `FragmentMusic`).
- Bấm một bài trong danh sách: [Khám phá](home.md), [#zingchart](zingchart.md), [Tìm kiếm](search.md), [Ca sĩ](singer-detail.md) (cả nút "Phát nhạc"), [Thư viện](library.md), [Bài hát theo chủ đề](category-songs.md), [Yêu thích](favourite-songs.md), [Đã tải](downloaded-songs.md), [Nghe gần đây](recent-history.md), [Chi tiết playlist](playlist-detail.md). Thường màn gọi đã đặt hàng đợi và phát bài trước khi mở player.
- Bấm [mini player](main-shell.md), hoặc bấm vùng nội dung của notification (`MainActivity`).
- [Radio](radio.md): bấm kênh đang phát, hoặc "Mở trình phát" trong Lịch phát sóng.
- Player đang mở mà mở bài khác thì dùng lại player đó (`playSongIfNeeded`), không mở cái mới.
- Tham số:
  - `song_id` (String) — id bài cần hiện.
  - `preserve_playback` (Boolean) — được ghi vào arguments nhưng `FragmentMusic` không đọc. Việc "tiếp tục phát khi đang pause" dựa vào cờ mở-từ-mini-player trong `PlaybackStateHolder`.

Khi mở, màn hình tìm bài trong hàng đợi (`ensureQueueForSongId`):

- Bài khác bài đang phát: phát bài đó từ đầu.
- Đúng bài đang phát: không phát lại. Nếu mở từ [mini player](main-shell.md) / notification mà đang pause thì phát tiếp.

Khi player mở, `MainActivity` ẩn thanh tab, [mini player](main-shell.md) và banner mạng.

## Giao diện

- **Nền:** ảnh bài hát phóng to, làm mờ (blur chỉ có từ Android 12).
- **Thanh trên:** nút quay lại, dòng chữ "PHÁT TỪ" / "#zingchart" (chữ cố định trong layout), nút menu "Tùy chọn bài hát".
- **Ba vạch chỉ trang:** vạch của trang đang xem dài và sáng hơn, đổi dần theo lúc vuốt.
- **ViewPager 3 trang** (mở ở trang giữa):
  1. **Ca sĩ** — avatar, tên, tiểu sử. Bài có nhiều ca sĩ thì hiện tab tên từng ca sĩ thay cho dòng tên.
  2. **Bài hát** — ảnh bài tròn, xoay liên tục; tên bài, tên ca sĩ; icon chia sẻ (chưa có thao tác); nút trái tim.
  3. **Lyrics** — danh sách dòng lyric. Dòng đang hát được tô màu và cuộn lên thành dòng thứ hai từ trên.
- **Điều khiển dưới** (chung cho cả ba trang): thanh seek, thời gian hiện tại / tổng, shuffle, prev, play/pause, next, repeat.

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Vuốt ngang | Đổi trang Ca sĩ / Bài hát / Lyrics |
| Bấm play/pause | Phát tiếp hoặc tạm dừng |
| Bấm next | Bài kế trong hàng đợi. Ở bài cuối: repeat tất cả thì về bài đầu, không thì về 0:00 và dừng |
| Bấm prev | Bài trước. Ở bài đầu thì sang bài cuối |
| Kéo thanh seek | Chỉ đổi số giây đang hiện; thả tay mới seek |
| Bấm shuffle | Bật / tắt trộn bài. Bật thì icon màu tím |
| Bấm repeat | Xoay vòng: không lặp → lặp tất cả → lặp một bài → không lặp. Lưu vào SharedPreferences và báo cho `MusicService` |
| Bấm trái tim (chưa thích) | Thêm vào yêu thích, toast "Đã thêm vào bài hát yêu thích" |
| Bấm trái tim (đã thích) | Hỏi xác nhận (tiêu đề là tên bài). Đồng ý thì xoá, toast "Đã xoá khỏi bài hát yêu thích" |
| Chọn tab ca sĩ | Hiện avatar và tiểu sử của ca sĩ đó |
| Bấm một dòng lyric | Seek tới thời điểm của dòng đó |
| Bấm nút quay lại / nút Back | Đóng player |
| Kéo xuống ở vùng trống | Player trượt theo tay và mờ dần (xem dưới) |
| Bấm menu "Tùy chọn bài hát" | Mở bottom sheet tuỳ chọn của bài đang phát |

### Kéo xuống để đóng

- Chỉ bắt đầu khi đặt tay ở vùng không phải nút, thanh seek, tab hay danh sách dọc (lyric).
- Thả tay mà vẫn đang có đà đi xuống: đóng luôn.
- Không có đà: đóng nếu đã kéo quá 10% chiều cao, không hất lên và không kéo ngược lên quá 48dp so với điểm thấp nhất. Không thì trượt về chỗ cũ.

### Bottom sheet tuỳ chọn (`BottomSheetOptionMusic`)

Đầu sheet là ảnh, tên bài, tên ca sĩ. Mở từ player thì có thêm dòng "Hẹn giờ".

| Dòng | Kết quả |
|------|---------|
| "Hẹn giờ" | Đóng sheet, mở sheet "Hẹn giờ tắt". Icon và chữ màu tím khi đang hẹn giờ |
| "Tải về" | Đưa bài vào hàng tải (WorkManager), toast "Đã bắt đầu tải bài hát". Bài đã tải rồi thì toast "Bài hát đã được tải" |
| "Đang tải…" | Đang tải; dòng bị mờ và không bấm được |
| "Xóa khỏi Đã tải" | Huỷ tải và xoá bài khỏi máy, toast "Đã xoá bài hát khỏi Đã tải" |
| "Thêm vào thư viện" / "Đã thêm vào thư viện" | Thêm vào yêu thích, hoặc hỏi xác nhận rồi xoá (giống nút trái tim) |
| "Thêm vào playlist" | Cần đăng nhập. Mở sheet "Thêm vào playlist" (`BottomSheetPickPlaylist`) |

Các dòng còn lại ("Phát nội dung tương tự", "Thêm vào danh sách phát", "Phát kế tiếp", "Cài nhạc chờ & nhạc chuông", "Xem album", "Xem nghệ sĩ", "Chặn") chỉ hiển thị, chưa có thao tác.

Sheet "Thêm vào playlist": danh sách playlist của tài khoản và nút "Tạo playlist mới". Bấm một playlist thì thêm bài, toast "Đã thêm vào <tên playlist>" hoặc "Bài hát đã có trong playlist". "Tạo playlist mới" mở dialog tạo, tạo xong thì thêm bài vào playlist mới.

### Hẹn giờ tắt (`BottomSheetSleepTimer`, `DialogSleepTimerCustom`)

- Lựa chọn: "15 phút", "30 phút", "45 phút", "1 giờ", "Tới cuối bài", "Tuỳ chọn khác".
- Lựa chọn đang bật đổi chữ thành "Tắt hẹn giờ (Còn lại …)", cập nhật mỗi giây. Bấm lại thì tắt hẹn giờ.
- "Tuỳ chọn khác" mở dialog "Tuỳ chỉnh thời gian": chọn "Giờ" (0–11) và "Phút" (0–59), mặc định 15 phút. Dưới 1 phút thì toast "Chọn ít nhất 1 phút".
- Hết giờ: `MusicService` tạm dừng nhạc, toast "Đã tắt nhạc". "Tới cuối bài" thì dừng và về 0:00 khi bài hết.

### Chế độ Radio live

Khi đang nghe một kênh [Radio](radio.md) (`LiveRadioState` có chương trình, `PlaybackViewModel.isLive` = true), `applyLiveMode` khoá next, prev, shuffle, repeat (mờ còn 30%) và khoá thanh seek. `MusicService` cũng bỏ qua các lệnh này, kể cả seek khi bấm dòng lyric. Phát một bài khác ngoài kênh thì thoát chế độ live và các nút mở lại.

## Dữ liệu

- ViewModel: `PlaybackViewModel` (dùng chung với `MainActivity`) — trạng thái phát (`PlaybackStateHolder`), hẹn giờ, `isLive`. `FragmentMusic` không tự collect trạng thái phát; `MainActivity` gọi `onPlaybackStateChanged` mỗi lần trạng thái đổi.
- ViewModel: `FragmentMusicViewModel` — `isFavourite` của bài đang hiện, `SingerUiState` (đang tải, danh sách ca sĩ, tab đang chọn), kiểu repeat (SharedPreferences).
- Ca sĩ: đọc bài trên Firestore (`FirestoreMusicRepository.getSong`), rồi đọc từng ca sĩ theo `displaySingerIds`. Bài không có id ca sĩ thì chỉ hiện tên (`artistText`, hoặc tên ca sĩ của bài).
- Lyric: `SongLyricsLoader` đọc file lyric đã tải trên máy trước, không có thì tải `Song.lyricUrl`. Chỉ nhận dòng dạng `[mm:ss.xx] lời` (`LrcLineParser`).
- Yêu thích: `FavouriteSongRepository`. Thêm / xoá đi qua `MainActivity.requestAddFavourite` / `requestRemoveFavourite`.
- Tải bài: `DownloadScheduler` (WorkManager) và `DownloadedSongRepository` (Room).
- Playlist: `PlaylistRepository` (Firestore theo tài khoản).
- Phát nhạc: lệnh đi qua `MusicServiceConnector` tới `MusicService`.

## Trường hợp đặc biệt

- **Đang tải:** trang Ca sĩ hiện vòng xoay. Lyric đang tải thì danh sách lyric để trống.
- **Trống:** không có ca sĩ thì hiện "Chưa có thông tin ca sĩ". Ca sĩ không có tiểu sử thì hiện "Chưa có tiểu sử cho ca sĩ này". Không có lyric hoặc tải lỗi thì hiện "Chưa có lyrics cho bài hát".
- **Không tìm thấy bài:** `song_id` không có trong hàng đợi nào thì player không phát bài đó.
- **Mất mạng:** lyric vẫn hiện nếu bài đã tải. Đọc ca sĩ lỗi thì chỉ hiện tên ca sĩ của bài. Thêm / xoá yêu thích báo "Cần kết nối internet để thay đổi bài hát yêu thích"; playlist báo "Cần kết nối internet để thay đổi playlist".
- **Chưa đăng nhập:** bấm thích thì hiện dialog "Đăng nhập để yêu thích" ("Đăng nhập" / "Để sau"). "Thêm vào playlist" hiện dialog "Đăng nhập để dùng playlist". Đăng nhập xong thì làm tiếp thao tác.
- **Lỗi:** thêm / xoá yêu thích lỗi thì toast "Không thể cập nhật bài hát yêu thích"; playlist lỗi thì "Không thể cập nhật playlist".

## File liên quan

- [`FragmentMusic.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/music/FragmentMusic.kt)
- [`FragmentMusicViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/music/FragmentMusicViewModel.kt)
- [`MusicNowPlayingPagerAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/music/MusicNowPlayingPagerAdapter.kt)
- [`MusicPlayerLauncher.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/music/MusicPlayerLauncher.kt)
- [`SingerUiState.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/music/SingerUiState.kt)
- [`PlaybackViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/playback/PlaybackViewModel.kt)
- [`LiveRadioState.kt`](../../app/src/main/java/com/example/serviceandroid/playback/LiveRadioState.kt)
- [`SleepTimerState.kt`](../../app/src/main/java/com/example/serviceandroid/playback/SleepTimerState.kt)
- [`BottomSheetContentDragHelper.kt`](../../app/src/main/java/com/example/serviceandroid/utils/BottomSheetContentDragHelper.kt)
- [`BottomSheetOptionMusic.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetOptionMusic.kt), [`BottomSheetOptionMusicViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetOptionMusicViewModel.kt)
- [`BottomSheetPickPlaylist.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetPickPlaylist.kt), [`BottomSheetPickPlaylistViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetPickPlaylistViewModel.kt)
- [`BottomSheetSleepTimer.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetSleepTimer.kt), [`DialogSleepTimerCustom.kt`](../../app/src/main/java/com/example/serviceandroid/custom/DialogSleepTimerCustom.kt)
- [`SongLyricsLoader.kt`](../../app/src/main/java/com/example/serviceandroid/lyrics/SongLyricsLoader.kt), [`LrcLineParser.kt`](../../app/src/main/java/com/example/serviceandroid/lyrics/LrcLineParser.kt), [`LineLyricsAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/lyrics/LineLyricsAdapter.kt)
- [`MusicService.kt`](../../app/src/main/java/com/example/serviceandroid/service/MusicService.kt)
- [`fragment_music.xml`](../../app/src/main/res/layout/fragment_music.xml), [`include_music_transport_controls.xml`](../../app/src/main/res/layout/include_music_transport_controls.xml)
- [`item_music_singer_page.xml`](../../app/src/main/res/layout/item_music_singer_page.xml), [`item_music_player_page.xml`](../../app/src/main/res/layout/item_music_player_page.xml), [`item_music_lyrics_page.xml`](../../app/src/main/res/layout/item_music_lyrics_page.xml)
- [`layout_bottom_sheet_option_music.xml`](../../app/src/main/res/layout/layout_bottom_sheet_option_music.xml), [`layout_bottom_sheet_pick_playlist.xml`](../../app/src/main/res/layout/layout_bottom_sheet_pick_playlist.xml)
- [`layout_bottom_sheet_sleep_timer.xml`](../../app/src/main/res/layout/layout_bottom_sheet_sleep_timer.xml), [`layout_dialog_sleep_timer_custom.xml`](../../app/src/main/res/layout/layout_dialog_sleep_timer_custom.xml)
