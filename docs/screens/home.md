# Khám phá

Tab "Khám phá" (`HomeFragment`): banner quảng cáo, chủ đề & thể loại, bài mới phát hành có lọc Việt Nam / Quốc tế, và top 5 #zingchart.

## Mở từ đâu

- Tab "Khám phá" trên thanh tab (tab mặc định, `moveTo(R.id.homeFragment)`).
- [Splash](splash.md) tự chuyển tới sau khi tải quảng cáo xong.
- Tham số: Không có.

## Giao diện

Từ trên xuống, cả màn nằm trong `SwipeRefreshLayout` + `NestedScrollView`:

- **Header** — tiêu đề "Khám phá", nút micro, nút tìm kiếm.
- **Banner quảng cáo** — danh sách ngang, mỗi lần dừng đúng một banner ở giữa. Banner hai bên nhỏ và mờ hơn. Mỗi banner có ảnh, dòng cập nhật và mô tả. Dưới banner có chấm chỉ vị trí (chỉ hiện khi có hơn một banner).
- **"Chủ đề & thể loại"** — danh sách thẻ ngang: "BXH Nhạc Mới", "Top 100", các thể loại lấy từ Firestore, cuối cùng là thẻ "Xem tất cả".
- **"Mới phát hành"** — ba nút lọc "Tất cả" / "Việt Nam" / "Quốc Tế", bên dưới là ViewPager2, mỗi trang 3 bài (ảnh, tên bài, ca sĩ, nhãn "Hôm nay", nút tuỳ chọn).
- **Thẻ #zingchart** — nền đen, nhãn "Cập nhật", chữ "#zingchart" màu gradient, top 5 bài có số thứ tự, nút "Xem tất cả".
- **Thanh tiêu đề dính** — cuộn qua tiêu đề "Chủ đề & thể loại" thì một thanh tiêu đề hiện cố định ở trên cùng, đổi thành "Mới phát hành" khi cuộn tới mục đó.

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Kéo xuống để tải lại | Tải lại song song: bài mới, banner, thể loại, top bài. Xong thì vẽ lại các mục |
| Bấm nút tìm kiếm | Mở màn [Tìm kiếm](search.md) (`action_homeFragment_to_fragmentSearchSong`) |
| Bấm nút micro | Xin quyền `RECORD_AUDIO` nếu chưa có, rồi mở hộp thoại "Tìm kiếm bằng giọng nói" |
| Nói xong, nhận được câu | Mở màn [Tìm kiếm](search.md) với tham số `committedQuery` là câu vừa nói |
| Bấm "Huỷ" trong hộp thoại giọng nói | Đóng hộp thoại |
| Vuốt banner | Chuyển banner. Đang kéo thì dừng tự chạy, thả ra thì chạy lại. Banner tự chuyển mỗi 5 giây và lặp vô hạn |
| Bấm thẻ "BXH Nhạc Mới" | Mở [Bài hát theo chủ đề](category-songs.md) với `mode = LATEST` |
| Bấm thẻ "Top 100" | Mở [Bài hát theo chủ đề](category-songs.md) với `mode = TOP` |
| Bấm thẻ thể loại | Mở [Bài hát theo chủ đề](category-songs.md) với `mode = CATEGORY` và `categoryId` của thể loại |
| Bấm thẻ "Xem tất cả" trong Chủ đề | Không làm gì |
| Bấm "Tất cả" / "Việt Nam" / "Quốc Tế" | Lọc danh sách Mới phát hành, chia lại trang 3 bài |
| Vuốt ngang Mới phát hành | Sang trang 3 bài kế tiếp |
| Bấm một bài trong Mới phát hành | Hàng đợi phát = danh sách đang lọc. Phát bài đó và mở [trình phát](music-player.md) |
| Bấm một bài trong top 5 #zingchart | Hàng đợi phát = top 5. Phát bài đó và mở [trình phát](music-player.md) |
| Bấm "Xem tất cả" ở thẻ #zingchart | Mở [#zingchart](zingchart.md) (`action_homeFragment_to_zingchartFragment`) |
| Bấm nút tuỳ chọn (⋮) của một bài | Mở bottom sheet tuỳ chọn bài hát (`BottomSheetOptionMusic`), xem bảng dưới |

Bottom sheet tuỳ chọn bài hát (dùng chung với [Bài hát theo chủ đề](category-songs.md) và [#zingchart](zingchart.md)). Đầu sheet là ảnh, tên bài, ca sĩ.

| Dòng | Kết quả |
|------|---------|
| "Tải về" | Đưa bài vào hàng tải, toast "Đã bắt đầu tải bài hát" (hoặc "Bài hát đã được tải"). Đang tải thì dòng hiện "Đang tải…" và không bấm được |
| "Xóa khỏi Đã tải" (bài đã tải) | Huỷ việc tải và xoá bài khỏi Đã tải, toast "Đã xoá bài hát khỏi Đã tải" |
| "Thêm vào thư viện" | Thêm vào yêu thích qua `MainActivity.requestAddFavourite` (cần đăng nhập và mạng) |
| "Đã thêm vào thư viện" | Đóng sheet, mở hộp thoại xác nhận xoá. Xoá xong toast "Đã xoá khỏi bài hát yêu thích" |
| "Thêm vào playlist" | Đóng sheet. Chưa đăng nhập thì hỏi "Đăng nhập để dùng playlist", đã đăng nhập thì mở sheet chọn playlist (`BottomSheetPickPlaylist`) |

Các dòng còn lại trong sheet ("Phát nội dung tương tự", "Phát kế tiếp", "Xem nghệ sĩ"...) chưa gắn xử lý.

## Dữ liệu

- ViewModel: `HomeViewModel` — `playlist` (bài mới), `topSongs`, `advertisements`, `topics`, `isRefreshing`.
- Bài mới: `SongRepository.getLatestPlaylist()`. Cache trống thì `refreshPlaylist()` lấy 100 bài mới nhất theo `createdAt` từ server.
- Top bài: `SongRepository.getTopPlaylist()`. Cache trống thì `refreshTopPlaylist()` lấy 100 bài theo `views`. Cache này dùng chung với #zingchart.
- Banner: `FirestoreMusicRepository.getAdvertisements()` (collection `advertisements`, xếp theo `createdAt` tăng dần), cache trong bộ nhớ. Kéo để tải lại thì xoá cache và đọc từ server.
- Chủ đề: hai thẻ cố định ("BXH Nhạc Mới", "Top 100") + `getCategories()` + thẻ "Xem tất cả". Thể loại được cache trong bộ nhớ sau lần đọc đầu.
- Lọc quốc gia (`Song.checkMusicNational`): "Việt Nam" là bài có `categoryName` chứa "Việt" hoặc "Viet". "Quốc Tế" là bài có `categoryName` không trống và không chứa hai từ đó.
- Phát nhạc: `PlaybackViewModel.playFromVisibleList` rồi `MusicPlayerLauncher.open`.

## Trường hợp đặc biệt

- **Đang tải:** không có vòng tải riêng. Các mục trống cho tới khi có dữ liệu. Chỉ khi kéo để tải lại mới có vòng xoay của `SwipeRefreshLayout`.
- **Trống:** không có banner thì ẩn banner và chấm vị trí. Không có thể loại thì chỉ còn hai thẻ cố định và thẻ "Xem tất cả". Danh sách bài trống thì không vẽ lại mục đó.
- **Mất mạng:** Firestore đọc từ cache trên máy. Tải lại thất bại mà server trả về rỗng thì `SongRepository` giữ danh sách cũ.
- **Không có quyền micro:** toast "Cần quyền micro để tìm kiếm bằng giọng nói".
- **Giọng nói lỗi:** hộp thoại hiện "Không nghe rõ. Thử nói lại", "Cần kết nối mạng để nhận dạng giọng nói" hoặc "Thiết bị không hỗ trợ nhận dạng giọng nói".
- **Chưa đăng nhập:** chỉ ảnh hưởng thao tác yêu thích / playlist trong bottom sheet (xem [Khung chính](main-shell.md)).

## File liên quan

- [`HomeFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/home/HomeFragment.kt)
- [`HomeViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/home/HomeViewModel.kt)
- [`AdvertisementAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/AdvertisementAdapter.kt)
- [`TopicAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/TopicAdapter.kt)
- [`PagerNewReleaseAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/PagerNewReleaseAdapter.kt) — gồm `PagerNationalAdapter`
- [`BottomSheetOptionMusic.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetOptionMusic.kt)
- [`VoiceSearch.kt`](../../app/src/main/java/com/example/serviceandroid/custom/VoiceSearch.kt)
- [`VoiceSearchDialog.kt`](../../app/src/main/java/com/example/serviceandroid/custom/VoiceSearchDialog.kt)
- [`SongRepositoryImpl.kt`](../../app/src/main/java/com/example/serviceandroid/data/repository/SongRepositoryImpl.kt)
- [`FirestoreMusicRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/firestore/FirestoreMusicRepository.kt)
- [`Song.kt`](../../app/src/main/java/com/example/serviceandroid/model/Song.kt) — `checkMusicNational`
- [`Topic.kt`](../../app/src/main/java/com/example/serviceandroid/model/Topic.kt)
- [`fragment_home.xml`](../../app/src/main/res/layout/fragment_home.xml)
- [`layout_header.xml`](../../app/src/main/res/layout/layout_header.xml)
- [`item_advertisement.xml`](../../app/src/main/res/layout/item_advertisement.xml)
- [`item_topic.xml`](../../app/src/main/res/layout/item_topic.xml)
- [`pager_new_release.xml`](../../app/src/main/res/layout/pager_new_release.xml)
- [`item_pager_new_release.xml`](../../app/src/main/res/layout/item_pager_new_release.xml)
- [`layout_bottom_sheet_option_music.xml`](../../app/src/main/res/layout/layout_bottom_sheet_option_music.xml)
