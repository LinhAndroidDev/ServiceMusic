# Lỗi đã biết

Danh sách lỗi và điểm chưa ổn trong code, ghi nhận khi viết [tài liệu màn hình](screens/README.md). Chưa lỗi nào trong danh sách được sửa.

## Cách dùng file này

- **Sửa xong một lỗi:** xoá dòng đó trong cùng commit sửa lỗi, và ghi mã lỗi trong commit message (ví dụ `fix(radio): R1 cancel sleep timer on station switch`). Nhớ cập nhật cả tài liệu màn hình nếu hành vi thay đổi.
- **Phát hiện lỗi mới:** thêm một dòng vào đúng nhóm màn hình, dùng mã tiếp theo của nhóm đó. Không dùng lại mã đã xoá.
- **Quyết định giữ nguyên** (là chủ ý, không phải lỗi): xoá dòng, hoặc chuyển sang mục [Giới hạn đã chấp nhận](#giới-hạn-đã-chấp-nhận) kèm lý do.

**Mức độ**

| Mức | Ý nghĩa |
|-----|---------|
| Cao | Người dùng gặp sai hành vi rõ ràng: nhạc tắt bất ngờ, mất hoặc ẩn dữ liệu, hiện sai nội dung, điều hướng sai |
| Trung bình | Sai trong trường hợp cụ thể, hoặc nút / mục có trên giao diện nhưng bấm không có tác dụng |
| Thấp | Chất lượng code, hiệu năng, chữ viết cứng, khó bảo trì. Người dùng hầu như không thấy |

**Xác minh**

- **Đã xác minh:** đã đọc lại code và thấy đúng như mô tả.
- **Chưa xác minh:** ghi nhận khi đọc code để viết tài liệu, chưa kiểm tra lại. Kiểm tra trước khi sửa.

## Tổng quan

| Nhóm | Cao | Trung bình | Thấp |
|------|-----|------------|------|
| [Dùng chung](#dùng-chung) | 2 | 4 | 3 |
| [Splash](#splash) | 0 | 1 | 1 |
| [Khám phá](#khám-phá) | 2 | 4 | 3 |
| [Bài hát theo chủ đề](#bài-hát-theo-chủ-đề) | 0 | 2 | 0 |
| [#zingchart](#zingchart) | 1 | 4 | 1 |
| [Tìm kiếm](#tìm-kiếm) | 1 | 1 | 0 |
| [Ca sĩ](#ca-sĩ) | 0 | 1 | 0 |
| [Cá nhân](#cá-nhân) | 0 | 3 | 1 |
| [Trình phát nhạc](#trình-phát-nhạc) | 0 | 4 | 0 |
| [Radio](#radio) | 1 | 3 | 0 |
| [Thư viện](#thư-viện) | 0 | 1 | 1 |
| [Bài hát yêu thích](#bài-hát-yêu-thích) | 0 | 1 | 2 |
| [Bài đã tải](#bài-đã-tải) | 0 | 1 | 1 |
| [Nghe gần đây](#nghe-gần-đây) | 0 | 1 | 0 |
| [Thêm nghệ sĩ](#thêm-nghệ-sĩ) | 0 | 1 | 0 |
| [Playlist](#playlist) | 0 | 4 | 0 |

Đường dẫn trong bảng tính từ `app/src/main/`. Code Kotlin nằm trong `java/com/example/serviceandroid/`, viết tắt là `…/`.

## Dùng chung

| Mã | Mức | Mô tả | Vị trí | Xác minh |
|----|-----|-------|--------|----------|
| G1 | Cao | Hộp thoại "Đồng bộ lịch sử nghe?" chỉ hiện nếu đăng nhập khi `ProfileViewModel` đang sống, vì nó nghe `authState` ở đó. Đăng nhập từ hộp thoại đăng nhập ở màn khác (`MainActivity.signInWithGoogleThen`) thì không hiện. Lịch sử nghe trên máy bị ẩn (danh sách chuyển sang Firestore) và không được đồng bộ | `…/fragment/profile/ProfileViewModel.kt`, `…/MainActivity.kt` | Đã xác minh |
| G2 | Cao | Sau khi tạo playlist mới trong sheet chọn playlist, sheet vẫn mở. `dismiss()` nằm trong `DialogCreatePlaylist().apply { }` nên đóng hộp thoại tạo, không đóng sheet | `…/custom/BottomSheetPickPlaylist.kt` (`showCreatePlaylist`) | Đã xác minh |
| G3 | Trung bình | Menu tuỳ chọn bài hát có 7 mục không có hành động: "Phát nội dung tương tự", "Thêm vào danh sách phát", "Phát kế tiếp", "Cài nhạc chờ & nhạc chuông", "Xem album", "Xem nghệ sĩ", "Chặn". "Thêm vào danh sách phát" còn trùng ý với "Thêm vào playlist" | `…/custom/BottomSheetOptionMusic.kt`, `res/layout/layout_bottom_sheet_option_music.xml` | Chưa xác minh |
| G4 | Trung bình | Nhãn "Hôm nay" (`release_today`) viết cứng trong layout, hiện trên mọi bài ở "Mới phát hành", danh sách chủ đề, danh sách bài của Ca sĩ và kết quả Tìm kiếm, không phải ngày phát hành thật | `res/layout/item_pager_new_release.xml`, `SearchSongAdapter`, `SearchPreviewAdapter` | Chưa xác minh |
| G5 | Trung bình | Bỏ yêu thích từ mini player hoặc menu bài hát hiện câu mặc định "Xoá bài hát khỏi thư viện?", nói về thư viện chứ không phải yêu thích | `…/custom/DialogConfirm.kt` và nơi gọi | Chưa xác minh |
| G6 | Trung bình | `windowSoftInputMode="adjustResize\|adjustPan"` kết hợp hai chế độ mâu thuẫn nhau | `AndroidManifest.xml` | Chưa xác minh |
| G7 | Thấp | Nút debug ẩn `startMusic` ("start Music") vẫn còn trong layout, có xử lý click nhưng luôn `gone` | `res/layout/activity_main.xml` | Chưa xác minh |
| G8 | Thấp | `BottomSheetOptionMusic` collect flow bằng `lifecycleScope` thay vì `viewLifecycleOwner` (trừ trạng thái tải) | `…/custom/BottomSheetOptionMusic.kt` | Chưa xác minh |
| G9 | Thấp | Nhiều màn có `isLoading` / `errorMessage` trong UI state nhưng fragment không đọc: `HomeViewModel`, `ZingChartViewModel` (isLoading), `CategorySongsUiState`, `RecentHistoryUiState` (errorMessage) | Các ViewModel tương ứng | Chưa xác minh |

## Splash

| Mã | Mức | Mô tả | Vị trí | Xác minh |
|----|-----|-------|--------|----------|
| S1 | Trung bình | Không có thời gian chờ tối đa khi tải quảng cáo: Splash đứng chờ đến khi AdMob trả lời | `…/fragment/SplashFragment.kt`, `…/ads/` | Chưa xác minh |
| S2 | Thấp | View binding giữ trong `by lazy`, sống lâu hơn view của fragment | `…/fragment/SplashFragment.kt` | Chưa xác minh |

## Khám phá

| Mã | Mức | Mô tả | Vị trí | Xác minh |
|----|-----|-------|--------|----------|
| H1 | Cao | "Mới phát hành" mất bài cuối khi số bài ≥ 4 và chia 3 dư 1: nhóm cuối chỉ có một bài không được lưu vào map | `…/fragment/home/HomeFragment.kt` (`songsToHashMap`) | Đã xác minh |
| H2 | Cao | Mọi trang của pager "Mới phát hành" dùng chung một adapter bên trong (`adapterSong`). Với `offscreenPageLimit = 3`, các trang có thể hiện trùng bài | `…/adapter/PagerNewReleaseAdapter.kt` (`PagerNationalAdapter`) | Chưa xác minh |
| H3 | Trung bình | Thẻ "Xem tất cả" ở "Chủ đề & thể loại" bấm không có tác dụng (`TopicAdapter` bỏ qua, `openTopic` return sớm) | `…/adapter/TopicAdapter.kt`, `…/fragment/home/HomeFragment.kt` | Chưa xác minh |
| H4 | Trung bình | Ngày cạnh chữ "Cập nhật" trên thẻ #zingchart luôn trống: TextView không có id, không được gán | Layout của Home | Chưa xác minh |
| H5 | Trung bình | Kéo để tải lại xoá cache quảng cáo trước khi đọc server. Kết quả rỗng (mất mạng, không có cache Firestore) thì banner biến mất | `…/fragment/home/HomeViewModel.kt` | Chưa xác minh |
| H6 | Trung bình | Kéo để tải lại không đọc lại chủ đề: `getCategories()` luôn trả `categoryCache` trong bộ nhớ sau lần đầu | `…/data/firestore/FirestoreMusicRepository.kt` | Chưa xác minh |
| H7 | Thấp | "Mới phát hành" và "Chủ đề & thể loại" viết cứng trong Kotlin, không dùng string resource | `…/fragment/home/HomeFragment.kt` (`stickHeader`) | Chưa xác minh |
| H8 | Thấp | Sau `playFromVisibleList`, Home và #zingchart mở trình phát với `preservePlayback = false`, còn Chủ đề dùng `true`. Có thể là chủ ý | `HomeFragment`, `ZingChartFragment`, `CategorySongsFragment` | Chưa xác minh |
| H9 | Thấp | Không có chỉ báo đang tải ngoài vòng xoay kéo để tải lại (xem G9) | `…/fragment/home/HomeFragment.kt` | Chưa xác minh |

## Bài hát theo chủ đề

| Mã | Mức | Mô tả | Vị trí | Xác minh |
|----|-----|-------|--------|----------|
| C1 | Trung bình | Chủ đề "Top 100" chỉ tải 50 bài (`getTopSongs()` dùng giới hạn mặc định 50) | `…/fragment/category/CategorySongsViewModel.kt` | Chưa xác minh |
| C2 | Trung bình | Tải lỗi trông giống danh sách trống: `errorMessage` không được gán, không được hiện | `…/fragment/category/CategorySongsViewModel.kt` | Chưa xác minh |

## #zingchart

| Mã | Mức | Mô tả | Vị trí | Xác minh |
|----|-----|-------|--------|----------|
| Z1 | Cao | Mở #zingchart từ "Xem tất cả" ở Khám phá thì thanh tab vẫn ở "Khám phá". Bấm Back hiện "Nhấn thêm lần nữa để thoát" thay vì quay lại Khám phá, vì `zingchartFragment` được coi là gốc của tab | `…/MainActivity.kt`, `res/navigation/main_nav.xml` | Chưa xác minh |
| Z2 | Trung bình | Ba đường biểu đồ là số liệu mẫu viết cứng ("Sample Data"), không phải thống kê thật. Chỉ avatar và thứ hạng lấy từ top bài | `…/fragment/zingchart/ZingChartFragment.kt` | Chưa xác minh |
| Z3 | Trung bình | Trục X ngược: giờ hiện tại ở bên trái, giờ cũ hơn ở bên phải (`getLast12Hours` đặt "bây giờ" ở index 0) | `…/fragment/zingchart/ZingChartFragment.kt` | Chưa xác minh |
| Z4 | Trung bình | Khi view được tạo lại, avatar có thể nằm sai đường hoặc sai ảnh cho đến lần chuyển 5 giây tiếp theo | `…/fragment/zingchart/ZingChartFragment.kt` (`setupChart`, `positionChart`) | Chưa xác minh |
| Z5 | Trung bình | Khi chuyển đường, ảnh bìa bài trước được dùng làm placeholder nên nháy ảnh cũ ở điểm mới | `…/fragment/zingchart/ZingChartFragment.kt` | Chưa xác minh |
| Z6 | Thấp | `CustomLineChartRenderer` cắt, scale và tạo bitmap mới mỗi lần vẽ, kể cả từng khung của animation 0,8 giây | `…/custom/CustomLineChartRenderer.kt` | Chưa xác minh |

## Tìm kiếm

| Mã | Mức | Mô tả | Vị trí | Xác minh |
|----|-----|-------|--------|----------|
| SE1 | Cao | `committedQuery` (từ khoá từ tìm bằng giọng nói) được áp lại mỗi lần view tạo lại. Tìm bằng giọng nói, gõ từ khoá khác, mở Ca sĩ rồi quay lại thì ô tìm bị đặt về từ khoá giọng nói và từ khoá đó được lưu lịch sử lần nữa | `…/fragment/FragmentSearchSong.kt` (`initView`) | Đã xác minh |
| SE2 | Trung bình | Gõ từ khoá không có kết quả thì chỉ hiện danh sách trống. Chuỗi "Không tìm thấy kết quả" (`search_empty_title`, `search_empty_subtitle`) không được dùng | `…/fragment/FragmentSearchSong.kt`, `res/values/strings.xml` | Chưa xác minh |

## Ca sĩ

| Mã | Mức | Mô tả | Vị trí | Xác minh |
|----|-----|-------|--------|----------|
| SI1 | Trung bình | "%d bài hát" đếm số bài đã tải, mà `getSongsBySinger` tải tối đa 50. Ca sĩ hơn 50 bài vẫn hiện 50 | `…/fragment/singer/SingerDetailViewModel.kt` | Chưa xác minh |

## Cá nhân

| Mã | Mức | Mô tả | Vị trí | Xác minh |
|----|-----|-------|--------|----------|
| P1 | Trung bình | Nút đăng nhập ở Cá nhân không kiểm tra mạng trước (khác `MainActivity.signInWithGoogleThen`). Mất mạng chỉ thấy toast lỗi chung | `…/fragment/profile/ProfileFragment.kt` | Chưa xác minh |
| P2 | Trung bình | Nhiều mục không có hành động: icon cài đặt và thông báo ở header, các thẻ gói, mọi dòng trong "Dịch vụ" và "Cá nhân". Chuỗi `profile_personal_section` không được dùng | `res/layout/fragment_profile.xml`, `…/fragment/profile/ProfileFragment.kt` | Chưa xác minh |
| P3 | Trung bình | Nhãn thương hiệu trên thẻ gói luôn trống: `UpdateAccountAdapter` chỉ đổi màu `textZingMP3`, không gán chữ; layout có `android:text=""` | `…/adapter/UpdateAccountAdapter.kt` | Chưa xác minh |
| P4 | Thấp | `renderUser` gọi `updateProfileTabAvatar` mỗi lần `uiState` đổi (kể cả đang tải, lỗi), mỗi lần lại tải ảnh Glide cho icon tab | `…/fragment/profile/ProfileFragment.kt` | Chưa xác minh |

## Trình phát nhạc

| Mã | Mức | Mô tả | Vị trí | Xác minh |
|----|-----|-------|--------|----------|
| M1 | Trung bình | Dòng trên cùng luôn là "PHÁT TỪ" / "#zingchart", dù mở trình phát từ màn nào | `res/layout/fragment_music.xml` | Chưa xác minh |
| M2 | Trung bình | `ARG_PRESERVE_PLAYBACK` được ghi vào arguments nhưng không được đọc. Việc giữ bài đang phát khi mở chỉ dựa vào cờ "mở từ mini player" của `PlaybackStateHolder`, mà `MusicPlayerLauncher.open` không đặt cờ này khi tạo trình phát mới | `…/fragment/music/FragmentMusic.kt`, `…/fragment/music/MusicPlayerLauncher.kt` | Chưa xác minh |
| M3 | Trung bình | Icon chia sẻ trên trang trình phát không có xử lý click | `res/layout/item_music_player_page.xml` | Chưa xác minh |
| M4 | Trung bình | Khi đang nghe radio live, bấm một dòng lyric vẫn gửi lệnh seek. `MusicService.seekToInternal` lặng lẽ bỏ qua, người dùng không được báo gì | `…/fragment/music/FragmentMusic.kt`, `…/service/MusicService.kt` | Chưa xác minh |

## Radio

| Mã | Mức | Mô tả | Vị trí | Xác minh |
|----|-----|-------|--------|----------|
| R1 | Cao | Kênh "Ngủ ngon" bật hẹn giờ tắt 30 phút. Chuyển sang kênh khác không huỷ hẹn giờ, nên nhạc tắt giữa chừng | `…/playback/RadioSession.kt` (`play`) | Đã xác minh |
| R2 | Trung bình | Khi kênh đang phát là kênh tâm trạng: dòng "Đang phát" không hiện, quay lại màn hình thì băng chuyền mở ở kênh đầu | `…/fragment/radio/RadioFragment.kt` | Chưa xác minh |
| R3 | Trung bình | Equalizer trên thẻ tâm trạng vẫn chuyển động khi đang pause (`RadioAdapter` thì chỉ chuyển động khi đang phát) | `…/adapter/MoodAndActivityAdapter.kt` | Chưa xác minh |
| R4 | Trung bình | Nút trong sheet "Lịch phát sóng" ("Mở trình phát" / "Nghe kênh này") chỉ tính một lần khi mở sheet, không cập nhật khi trạng thái đổi | `…/fragment/radio/RadioScheduleViewModel.kt` | Chưa xác minh |

## Thư viện

| Mã | Mức | Mô tả | Vị trí | Xác minh |
|----|-----|-------|--------|----------|
| L1 | Trung bình | Mục "Upload" và "MV" không có xử lý click | `…/fragment/library/LibraryFragment.kt` | Chưa xác minh |
| L2 | Thấp | Tạo `LibraryAdapter` mới mỗi khi một con số thay đổi. Mở Yêu thích / Đã tải / Nghệ sĩ bằng id destination nên các action tương ứng trong nav graph không được dùng | `…/fragment/library/LibraryFragment.kt` | Chưa xác minh |

## Bài hát yêu thích

| Mã | Mức | Mô tả | Vị trí | Xác minh |
|----|-----|-------|--------|----------|
| F1 | Trung bình | Nút "PHÁT NGẪU NHIÊN" và dòng "Lọc" chưa có hành động | `…/fragment/favourite_song/FavouriteSongFragment.kt` | Chưa xác minh |
| F2 | Thấp | Nghe cập nhật danh sách theo lifecycle của fragment thay vì của view, và gán lại adapter mỗi lần cập nhật. Listener có thể dồn lại mỗi lần view tạo lại | `…/fragment/favourite_song/FavouriteSongFragment.kt` | Chưa xác minh |
| F3 | Thấp | Comment trong `applyCurrentArrangement` nói dữ liệu ở Room, thực tế yêu thích lấy từ Firestore | `…/fragment/favourite_song/FragmentFavouriteSongViewModel.kt` | Chưa xác minh |

## Bài đã tải

| Mã | Mức | Mô tả | Vị trí | Xác minh |
|----|-----|-------|--------|----------|
| D1 | Trung bình | Trạng thái trống dùng chữ của banner mất mạng ("Một số tính năng có thể tạm thời không khả dụng"), không liên quan tới bài đã tải | `…/fragment/downloaded/DownloadedSongsFragment.kt` | Chưa xác minh |
| D2 | Thấp | `DownloadedSongsViewModel.deleteSong` không được gọi ở đâu: chưa có cách xoá bài đã tải trên màn này | `…/fragment/downloaded/DownloadedSongsViewModel.kt` | Chưa xác minh |

## Nghe gần đây

| Mã | Mức | Mô tả | Vị trí | Xác minh |
|----|-----|-------|--------|----------|
| RH1 | Trung bình | `RecentHistoryUiState.errorMessage` không được hiện, nên tải lỗi trông giống danh sách trống | `…/fragment/library/RecentHistoryFragment.kt` | Chưa xác minh |

## Thêm nghệ sĩ

| Mã | Mức | Mô tả | Vị trí | Xác minh |
|----|-----|-------|--------|----------|
| A1 | Trung bình | Không chọn sẵn các ca sĩ đã quan tâm. Chọn lại một ca sĩ đã quan tâm thì ghi đè `createdAt`, ca sĩ đó nhảy lên đầu danh sách | `…/fragment/library/AddArtistViewModel.kt` | Chưa xác minh |

## Playlist

| Mã | Mức | Mô tả | Vị trí | Xác minh |
|----|-----|-------|--------|----------|
| PL1 | Trung bình | Chi tiết playlist hiện "Chưa có bài hát trong playlist" trong lúc đang tải, vì không có trạng thái đang tải | `…/fragment/playlist/PlaylistDetailFragment.kt` | Chưa xác minh |
| PL2 | Trung bình | Thêm bài vào playlist: `bindAddedState` chỉ đổi độ mờ của các dòng đang hiện, adapter không reset. Cuộn danh sách thì dòng tái sử dụng có thể mờ sai | `…/fragment/playlist/AddPlaylistSongsFragment.kt` | Chưa xác minh |
| PL3 | Trung bình | Thêm bài khi tên playlist chưa tải xong thì toast "Đã tạo playlist" thay vì "Đã thêm vào …" | `…/fragment/playlist/AddPlaylistSongsFragment.kt` | Chưa xác minh |
| PL4 | Trung bình | Sửa playlist: lưu thứ tự mới thất bại thì màn hình vẫn hiện thứ tự vừa kéo, dù chưa được lưu | `…/fragment/playlist/EditPlaylistViewModel.kt` | Chưa xác minh |

## Giới hạn đã chấp nhận

Hành vi biết là chưa hoàn hảo nhưng đang giữ nguyên có chủ ý.

| Mô tả | Lý do |
|-------|-------|
| Radio: đang nghe một kênh khi server đổi lịch kênh đó (cron hằng ngày) thì tiếp tục theo lịch cũ cho đến khi vào lại kênh | Lịch chỉ đổi khi danh sách bài của kênh đổi, rất ít khi xảy ra. Đổi giữa chừng sẽ làm bài đang nghe bị cắt |
