# #zingchart

Tab "#zingchart" (`ZingChartFragment`): biểu đồ đường với avatar top 3 bài, một bài gợi ý, và danh sách top bài hát theo lượt nghe.

## Mở từ đâu

- Tab "#zingchart" trên thanh tab (`moveTo(R.id.zingchartFragment)`).
- Nút "Xem tất cả" ở thẻ #zingchart trên [Khám phá](home.md) (`action_homeFragment_to_zingchartFragment`).
- Tham số: Không có.

## Giao diện

Từ trên xuống, cả màn nằm trong `SwipeRefreshLayout`:

- **Header** — tiêu đề "#zingchart" màu gradient, nút micro và nút tìm kiếm màu trắng.
- **Giờ cập nhật** — `dd/MM/yyyy - HH:00` theo giờ máy, kèm icon play (không bấm được).
- **Biểu đồ** (`LineChart`, MPAndroidChart) — ba đường xanh dương, xanh lá, nâu. Trục X là 12 mốc giờ tính lùi từ giờ hiện tại. Không có trục Y, chú thích, lưới. Không zoom được.
- **Avatar trên chart** — `CustomLineChartRenderer` vẽ ảnh bài hạng 1, 2 hoặc 3 (bo tròn, viền màu của đường) trên một điểm cố định của đường đang chọn, kèm số hạng. Chỉ đường đang chọn có chấm tròn.
- **"Gợi ý"** — một bài chọn ngẫu nhiên trong danh sách top: ảnh, tên bài, ca sĩ, nút X.
- **Danh sách top** — toàn bộ danh sách top: số thứ tự, ảnh, tên bài, ca sĩ, nút tuỳ chọn.

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Kéo xuống để tải lại | `refreshTopSongs()` đọc lại top bài từ server. Xong thì cập nhật giờ và vẽ lại danh sách |
| Bấm nút tìm kiếm | Mở màn [Tìm kiếm](search.md) (`action_zingchartFragment_to_fragmentSearchSong`) |
| Bấm nút micro | Tìm bằng giọng nói như ở [Khám phá](home.md#thao-tác). Có kết quả thì mở [Tìm kiếm](search.md) với `committedQuery` |
| Không thao tác | Mỗi 5 giây chuyển sang đường kế tiếp (1 → 2 → 3 → 1). Avatar trượt tới điểm mới trong 0,8 giây |
| Bấm vào chart | Chuyển ngay sang đường kế tiếp và đếm lại 5 giây |
| Bấm dòng "Gợi ý" | Hàng đợi phát = danh sách top. Phát bài gợi ý và mở [trình phát](music-player.md) |
| Bấm nút X ở dòng "Gợi ý" | Ẩn dòng gợi ý (hiện lại khi màn được tạo lại) |
| Bấm một bài trong danh sách top | Hàng đợi phát = danh sách top. Phát bài đó và mở [trình phát](music-player.md) |
| Bấm nút tuỳ chọn (⋮) của một bài | Mở bottom sheet tuỳ chọn bài hát (`BottomSheetOptionMusic`). Các dòng giống [Khám phá](home.md#thao-tác) |

Vị trí avatar theo đường:

| Đường | Màu | Bài | Điểm (index) |
|-------|-----|-----|--------------|
| 1 | `blue1` | Bài hạng 1 | 4 |
| 2 | `green3` | Bài hạng 2 | 5 |
| 3 | `brown` | Bài hạng 3 | 8 |

## Dữ liệu

- ViewModel: `ZingChartViewModel` — `playlist` (top bài), `isRefreshing`.
- Nguồn: `SongRepository.getTopPlaylist()` (100 bài theo `views`). Cache này dùng chung với thẻ #zingchart trên Khám phá và được `MainActivity` tải sẵn khi mở app. Cache trống thì gọi `refreshTopPlaylist()`.
- Số liệu ba đường trên chart là dữ liệu mẫu cố định trong `ZingChartFragment` (`getOrBuildChartData`), không lấy từ Firestore. Chỉ avatar và số hạng lấy từ top bài.
- Avatar: tải bitmap bằng `loadSongThumbnailBitmap` (90 px). Chưa có ảnh thì dùng tạm ảnh cũ hoặc hình tròn `ic_circle`. `ChartAvatarState` giữ đường, điểm, màu và bitmap của avatar hiện tại.
- Bài gợi ý được nhớ theo id trong fragment, không đổi khi tải lại nếu bài còn trong danh sách.
- Phát nhạc: `PlaybackViewModel.playFromVisibleList` rồi `MusicPlayerLauncher.open`.

## Trường hợp đặc biệt

- **Đang tải:** không có vòng tải riêng. Chart vẽ ngay với avatar tạm. Danh sách trống cho tới khi có dữ liệu. Phần chart được dựng ở frame sau để chuyển tab mượt.
- **Trống:** danh sách top trống, dòng "Gợi ý" chưa có nội dung, avatar dùng hình tròn tạm.
- **Mất mạng:** Firestore đọc từ cache trên máy. Server trả về rỗng thì `SongRepository` giữ danh sách cũ.
- **Rời màn:** dừng bộ đếm 5 giây khi `onStop`, chạy lại khi `onResume`.
- **Chưa đăng nhập:** chỉ ảnh hưởng thao tác yêu thích / playlist trong bottom sheet.

## File liên quan

- [`ZingChartFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/zingchart/ZingChartFragment.kt)
- [`ZingChartViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/zingchart/ZingChartViewModel.kt)
- [`CustomLineChartRenderer.kt`](../../app/src/main/java/com/example/serviceandroid/custom/CustomLineChartRenderer.kt)
- [`ChartAvatarState.kt`](../../app/src/main/java/com/example/serviceandroid/custom/ChartAvatarState.kt)
- [`CustomXAxisFormatter.kt`](../../app/src/main/java/com/example/serviceandroid/custom/CustomXAxisFormatter.kt)
- [`PositionChart.kt`](../../app/src/main/java/com/example/serviceandroid/model/PositionChart.kt)
- [`DateUtils.kt`](../../app/src/main/java/com/example/serviceandroid/utils/DateUtils.kt)
- [`MediaImage.kt`](../../app/src/main/java/com/example/serviceandroid/utils/MediaImage.kt) — `loadSongThumbnailBitmap`
- [`PagerNewReleaseAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/PagerNewReleaseAdapter.kt)
- [`BottomSheetOptionMusic.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetOptionMusic.kt)
- [`VoiceSearch.kt`](../../app/src/main/java/com/example/serviceandroid/custom/VoiceSearch.kt)
- [`SongRepositoryImpl.kt`](../../app/src/main/java/com/example/serviceandroid/data/repository/SongRepositoryImpl.kt)
- [`fragment_zing_chart.xml`](../../app/src/main/res/layout/fragment_zing_chart.xml)
- [`layout_header.xml`](../../app/src/main/res/layout/layout_header.xml)
- [`item_pager_new_release.xml`](../../app/src/main/res/layout/item_pager_new_release.xml)
