# Khung chính

`MainActivity` là khung bọc mọi màn hình: chứa `NavHostFragment`, thanh tab dưới, mini player và banner mạng. File này chỉ mô tả phần khung. Trình phát toàn màn hình xem [Trình phát nhạc](music-player.md).

## Mở từ đâu

- Mở app từ launcher. Activity duy nhất, `launchMode="singleTop"`, khoá màn hình dọc (`screenOrientation="portrait"` trong `AndroidManifest.xml`).
- Bấm notification phát nhạc: `MusicService` mở lại `MainActivity` với cờ `FLAG_ACTIVITY_SINGLE_TOP` (vào `onCreate` hoặc `onNewIntent`).
- Tham số (extra của intent, chỉ khi mở từ notification):
  - `EXTRA_OPEN_PLAYER_FROM_NOTIFICATION` (Boolean) — `true` thì mở [trình phát](music-player.md).
  - `EXTRA_NOTIFICATION_TARGET_SONG_ID` (String) — id bài cần mở. Trống thì lấy bài đang phát.

## Giao diện

Từ trên xuống:

- **Nội dung** — `NavHostFragment` với `main_nav.xml`, màn bắt đầu là Splash.
- **Banner mạng** — thẻ nổi nằm ngay trên mini player (hoặc trên thanh tab nếu mini player đang ẩn). Gồm icon wifi, dòng chính, dòng phụ và nút "Nhạc đã tải" (chỉ khi mất mạng).
- **Mini player** (`bottomPlay`) — ảnh bài, tên bài và ca sĩ (ViewPager2, mỗi trang một bài trong hàng đợi), nút yêu thích, play/pause, đóng, thanh tiến độ mỏng. Tên bài dài thì chạy vòng (`LoopingMarqueeText`).
- **Thanh tab** (`BottomNavigationView`, id `bottomBar`) — năm tab: "Thư viện", "Khám phá", "#zingchart", "Radio", "Cá nhân". Tab mặc định là "Khám phá".
- **Tab "Cá nhân"** — đã đăng nhập thì icon là ảnh Google của tài khoản, cắt tròn, không bị tô màu. Chưa đăng nhập thì là icon mặc định.

Hiện / ẩn theo màn hình:

| Điều kiện | Thanh tab | Mini player | Banner mạng |
|-----------|-----------|-------------|-------------|
| Splash | Ẩn | Ẩn | Ẩn |
| Thêm nghệ sĩ (`addArtistFragment`) | Ẩn | Ẩn | Được hiện |
| Trình phát `FragmentMusic` đang mở | Ẩn | Ẩn | Ẩn |
| Màn khác | Hiện | Hiện khi đã có bài phát (`hasActivePlayer`) | Được hiện |

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Bấm một tab | Chuyển sang [Thư viện](library.md), [Khám phá](home.md), [#zingchart](zingchart.md), [Radio](radio.md) hoặc [Cá nhân](profile.md) bằng `moveTo`: tab đã có trong back stack thì quay về đó, không thì mở mới và giữ trạng thái tab cũ |
| Bấm lại tab đang chọn | Về màn gốc của tab đó |
| Bấm mini player hoặc vùng tên bài | Mở [trình phát](music-player.md) qua `MusicPlayerLauncher.open(..., preservePlayback = true)`, không phát lại từ đầu |
| Vuốt ngang vùng tên bài trên mini player | Phát bài ở vị trí đó trong hàng đợi |
| Bấm play/pause | Tạm dừng hoặc phát tiếp. Bài đã chạy hết thì phát lại từ đầu |
| Bấm nút đóng (X) | Dừng phát, tắt `MusicService`, mini player ẩn |
| Bấm tim, bài chưa yêu thích | Thêm vào yêu thích, toast "Đã thêm vào bài hát yêu thích" |
| Bấm tim, bài đã yêu thích | Hộp thoại xác nhận (tên bài, "Xoá" / "Huỷ"). Xoá xong toast "Đã xoá khỏi bài hát yêu thích" |
| Bấm "Nhạc đã tải" trên banner mất mạng | Mở màn [Bài đã tải](downloaded-songs.md) |
| Bấm notification phát nhạc | Mở [trình phát](music-player.md) với bài trong notification. Trình phát đang mở thì bỏ qua |
| Back khi [trình phát](music-player.md) đang mở | Đóng trình phát |
| Back ở màn gốc của một tab | Lần đầu hiện toast "Nhấn thêm lần nữa để thoát". Bấm lại trong 2 giây thì thoát app |
| Back ở [Splash](splash.md) | Không làm gì |
| Back ở màn con | Quay lại màn trước |

## Dữ liệu

- ViewModel: `PlaybackViewModel` (theo activity, dùng chung với các fragment) — `playbackState` (bài đang phát, vị trí hàng đợi, đang phát hay dừng, vị trí, thời lượng), `miniPlayerIsFavourite`.
- Mini player lấy danh sách trang từ hàng đợi phát `SongRepository.getPlaylist()`. Hàng đợi đổi (ví dụ phát từ Home rồi từ #zingchart) thì adapter được nạp lại cho khớp bài đang phát.
- Trạng thái yêu thích của bài đang phát: `PlaybackViewModel` ghép `playbackState` với `FavouriteSongRepository.observeAllRecords()`.
- Mạng: `NetworkMonitor` (singleton) theo dõi mạng mặc định, chỉ coi là có mạng khi có `INTERNET` và `VALIDATED`.
- Avatar tab "Cá nhân": `AuthRepository.currentUser()`, tải bằng Glide (`showProfileAvatar`). `ProfileFragment` gọi `updateProfileTabAvatar` khi đăng nhập / đăng xuất.
- Khi mở app, nếu cache top bài hát còn trống thì gọi `SongRepository.refreshTopPlaylist()`.
- `MainActivity` cũng có các hàm dùng chung cho fragment: `requestAddFavourite`, `requestRemoveFavourite`, `ensureSignedInForPlaylist`, `ensureSignedInForArtist`, `addSongToPlaylist`, `createPlaylistAndAddSong`, `showPlaylistMutation`.

## Trường hợp đặc biệt

- **Chưa phát bài nào:** mini player ẩn.
- **Mất mạng:** sau khoảng 0,4 giây vẫn mất mạng thì hiện banner "Không có kết nối mạng" / "Một số tính năng có thể tạm thời không khả dụng" và nút "Nhạc đã tải". Lần đầu banner mất mạng hiện trong phiên, app chờ thêm 2 giây (có mạng lại trong lúc chờ thì không hiện).
- **Có mạng lại:** banner "Đã kết nối lại" / "Kết nối internet đã được khôi phục" hiện khoảng 2,5 giây rồi trượt xuống ẩn.
- **Chưa đăng nhập:** bấm tim trên mini player mở hộp thoại "Đăng nhập để yêu thích" ("Đăng nhập" / "Để sau"). Đăng nhập Google xong thì tự thêm bài vào yêu thích. Không có mạng thì báo "Cần kết nối internet để thay đổi bài hát yêu thích".
- **Ghi yêu thích khi mất mạng:** toast "Cần kết nối internet để thay đổi bài hát yêu thích".
- **Notification khi chưa có bài trong hàng đợi:** không tìm thấy bài thì không mở [trình phát](music-player.md).
- **Thoát app:** khi activity kết thúc thật (không phải xoay / đổi cấu hình) thì tắt `MusicService`, nhạc dừng.
- **Xoay máy:** app luôn giữ màn hình dọc.

## File liên quan

- [`MainActivity.kt`](../../app/src/main/java/com/example/serviceandroid/MainActivity.kt)
- [`BaseActivity.kt`](../../app/src/main/java/com/example/serviceandroid/base/BaseActivity.kt)
- [`MusicPlayerLauncher.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/music/MusicPlayerLauncher.kt)
- [`PlaybackViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/playback/PlaybackViewModel.kt)
- [`InformationSongAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/InformationSongAdapter.kt)
- [`LoopingMarqueeText.kt`](../../app/src/main/java/com/example/serviceandroid/custom/LoopingMarqueeText.kt)
- [`BottomNavigationProfileAvatar.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomNavigationProfileAvatar.kt)
- [`DialogConfirm.kt`](../../app/src/main/java/com/example/serviceandroid/custom/DialogConfirm.kt)
- [`NetworkMonitor.kt`](../../app/src/main/java/com/example/serviceandroid/utils/NetworkMonitor.kt)
- [`NetworkUiState.kt`](../../app/src/main/java/com/example/serviceandroid/utils/NetworkUiState.kt)
- [`Utils.kt`](../../app/src/main/java/com/example/serviceandroid/utils/Utils.kt) — `NavController.moveTo`
- [`MusicService.kt`](../../app/src/main/java/com/example/serviceandroid/service/MusicService.kt) — intent mở trình phát từ notification
- [`activity_main.xml`](../../app/src/main/res/layout/activity_main.xml)
- [`layout_network_banner.xml`](../../app/src/main/res/layout/layout_network_banner.xml)
- [`item_infomation_song.xml`](../../app/src/main/res/layout/item_infomation_song.xml)
- [`menu_bottom_navigation.xml`](../../app/src/main/res/menu/menu_bottom_navigation.xml)
- [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml)
