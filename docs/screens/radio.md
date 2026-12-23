# Radio

Tab nghe các kênh radio "live": mọi máy nghe cùng một kênh sẽ nghe cùng bài, cùng giây. Màn hình có băng chuyền kênh, các kênh tâm trạng và lịch phát sóng của từng kênh.

## Mở từ đâu

- Tab **Radio** trên thanh dưới (`bottomBar`, `MainActivity` gọi `navController.moveTo(R.id.radioFragment)`).
- Destination `radioFragment` trong `main_nav.xml`.
- Tham số: Không có.

Mở tab không bao giờ tự phát nhạc.

## Giao diện

Cả màn hình cuộn dọc. Từ trên xuống:

- **Nền:** ảnh bìa của kênh đang ở giữa, phủ phía sau header. Chưa có ảnh thì là màu placeholder.
- **Header:** tiêu đề "Radio", nút tìm kiếm, nút micro.
- **Băng chuyền kênh** (`ArcLayoutManager`): ảnh kênh tròn xếp theo cung tròn, kênh giữa nằm ở đỉnh. Cuộn vô hạn hai chiều (`RadioAdapter` báo số item gấp 1000 lần). `PagerSnapHelper` làm mỗi lần vuốt sang đúng một kênh. Chỉ có một kênh thì không lặp.
  - Kênh ở giữa có lớp phủ với nút ▶.
  - Kênh đang phát: nhãn "LIVE", equalizer (chỉ chuyển động khi đang phát, đứng yên khi pause).
  - Kênh đang tải: vòng xoay thay cho ▶ / equalizer.
  - Kênh có `badgeUrl` thì có thêm ảnh nhỏ tròn ở góc dưới.
- **Tên và mô tả kênh giữa:** mờ đi rồi hiện chữ mới khi đổi kênh.
- **Dòng "Đang phát: <tên bài> - <ca sĩ>":** chỉ hiện khi kênh giữa là kênh đang phát (kể cả khi pause).
- **Nút "Lịch Phát Sóng".**
- **"Tâm trạng & hoạt động":** danh sách ngang các kênh tâm trạng. Mỗi thẻ có ảnh, số bài, nhãn "RADIO", tên kênh. Kênh đang phát thì thay nhãn "RADIO" bằng equalizer; đang tải thì hiện vòng xoay.

### Đổi kênh ở header

- Ảnh nền đổi bằng crossfade (khoảng 300ms) từ ảnh cũ sang ảnh mới.
- Ảnh nền dùng khoá cache riêng (`radio_header:<url>`), vì các màn khác cache ảnh nhỏ của cùng URL.
- Quay lại màn hình (view được tạo lại): mở đúng ở kênh đang phát. Nếu ảnh bìa của kênh đó còn trong bộ nhớ thì hiện ngay, không fade lại. Kênh đang phát là kênh tâm trạng, hoặc chưa phát gì, thì mở ở kênh đầu.

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Bấm kênh ở giữa (chưa phát) | Phát kênh đó: vào giữa bài đang lên sóng |
| Bấm kênh ở giữa (đang phát) | Mở [trình phát](music-player.md) |
| Bấm kênh bên cạnh | Cuộn kênh đó vào giữa, rồi tự phát (như vuốt) |
| Vuốt sang kênh khác | Khi băng chuyền dừng ở kênh mới: tự phát bài đang lên sóng của kênh đó, không mở [trình phát](music-player.md) |
| Vuốt trở lại kênh đang phát | Không phát lại; huỷ kênh khác đang tải dở |
| Vuốt sang kênh mới khi kênh trước còn đang tải | Huỷ kênh đang tải, tải kênh mới |
| Bấm thẻ tâm trạng | Chưa phát thì phát kênh đó; đang phát thì mở [trình phát](music-player.md) |
| Bấm "Lịch Phát Sóng" | Mở bottom sheet lịch của kênh ở giữa |
| Bấm nút tìm kiếm | Mở màn [Tìm kiếm](search.md) (`action_radioFragment_to_fragmentSearchSong`) |
| Bấm nút micro | Xin quyền `RECORD_AUDIO` nếu chưa có, mở dialog tìm bằng giọng nói. Từ chối quyền thì toast "Cần quyền micro để tìm kiếm bằng giọng nói". Có kết quả thì mở [Tìm kiếm](search.md) với từ khoá đó (`committedQuery`) |

Kênh có `sleepTimerMinutes` > 0 thì phát kênh đó sẽ tự hẹn giờ tắt (kênh "Ngủ ngon" tạo trên máy là 30 phút).

### Bottom sheet "Lịch phát sóng" (`BottomSheetRadioSchedule`)

- Tiêu đề "Lịch phát sóng · <tên kênh>".
- Danh sách tối đa 15 bài (không quá 2 vòng của kênh): giờ bắt đầu, ảnh, tên bài, ca sĩ. Dòng đầu là bài đang lên sóng, có nhãn "ĐANG PHÁT".
- Giờ bắt đầu tính theo đồng hồ live (`LiveClock`), hiện theo định dạng giờ ngắn của máy.
- Nút dưới: "Mở trình phát" nếu đang nghe kênh này, không thì "Nghe kênh này".

| Thao tác | Kết quả |
|----------|---------|
| Bấm "Nghe kênh này" | Đóng sheet, phát kênh |
| Bấm "Mở trình phát" | Đóng sheet, mở [trình phát](music-player.md) |

Sheet trả kết quả về `RadioFragment` qua Fragment Result (`radio_schedule_play_station`), rồi xử lý như bấm kênh.

### Khi đang phát kênh

Trình phát chuyển sang chế độ live: khoá next / prev / seek / shuffle / repeat (xem [Trình phát nhạc](music-player.md#chế-độ-radio-live)). `MusicService` giữ nhịp theo đồng hồ: hết bài thì phát bài đang lên sóng, resume mà lệch quá 2,5 giây thì nhảy về đúng chỗ. Phát một bài khác ngoài kênh thì thoát chế độ live, kênh hết nhãn "LIVE".

## Dữ liệu

- ViewModel: `RadioViewModel` — `uiState` (danh sách kênh, đang tải), `moods`, `nowPlaying` (kênh đang phát, đang phát hay pause, bài hiện tại), `loadingStationId`, sự kiện `OpenPlayer` / `PlayFailed`.
- ViewModel: `RadioScheduleViewModel` — lịch của một kênh và kênh đó có đang được nghe không.
- `RadioSession` (singleton): chọn bài đang lên sóng theo `LiveSchedule`, đặt hàng đợi bắt đầu từ bài đó, gọi `LiveRadioState.tuneIn` rồi phát từ giữa bài qua `MusicServiceConnector`.
- `LiveRadioState`: giữ kênh đang nghe. Khác null thì UI và `MusicService` coi là đang live.
- `LiveClock`: giờ máy được chỉnh theo `server_time()` của Supabase, hỏi lại tối đa 10 phút một lần. Không cấu hình Supabase thì dùng giờ máy.
- Nguồn kênh (`RadioStationRepository`):
  - **Có Supabase:** đọc bảng `radio_stations` (`RadioRemoteSource`), cache 10 phút. Thứ tự bài và mốc bắt đầu do server quyết định. Kênh `MOOD` đi vào "Tâm trạng & hoạt động", còn lại vào băng chuyền.
  - **Không cấu hình hoặc không kết nối được** (và chưa từng tải được): tự tạo kênh từ Firestore. Một kênh "Top Hits", tối đa 6 kênh theo thể loại và 6 kênh theo ca sĩ (tổng tối đa 12), mỗi kênh ít nhất 3 bài. Kênh tâm trạng chọn bài theo `RadioMood`; tâm trạng ít hơn 3 bài thì ẩn. Thứ tự bài xếp theo hash id (`LiveSchedule.program`), danh sách bài cache 10 phút.
  - Supabase lỗi nhưng đã có dữ liệu cũ thì dùng dữ liệu cũ.
- Backend Supabase (bảng, Edge Function, cron): [supabase/README.md](../../supabase/README.md).

## Trường hợp đặc biệt

- **Đang tải:** vòng xoay giữa màn hình khi đang tải danh sách kênh. Kênh đang chuẩn bị phát có vòng xoay trên ảnh. Lịch phát sóng đang tải thì có vòng xoay và nút dưới bị mờ, không bấm được.
- **Trống:** không có kênh nào thì hiện "Chưa có kênh radio nào". Không có kênh tâm trạng thì ẩn cả mục "Tâm trạng & hoạt động". Kênh không có lịch thì hiện "Chưa có lịch phát sóng cho kênh này" và nút dưới bị khoá.
- **Mất mạng:** không gọi được Supabase thì dùng kênh tự tạo từ Firestore (đọc từ cache Firestore nếu có). Đồng hồ live giữ độ lệch đã đo lần trước.
- **Lỗi:** kênh không có bài để phát hoặc phát lỗi thì toast "Không tải được bài hát của kênh". Tải danh sách kênh lỗi thì coi như danh sách trống.

## File liên quan

- [`RadioFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/radio/RadioFragment.kt)
- [`RadioViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/radio/RadioViewModel.kt)
- [`BottomSheetRadioSchedule.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/radio/BottomSheetRadioSchedule.kt)
- [`RadioScheduleViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/radio/RadioScheduleViewModel.kt)
- [`RadioAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/RadioAdapter.kt)
- [`MoodAndActivityAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/MoodAndActivityAdapter.kt)
- [`RadioScheduleAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/RadioScheduleAdapter.kt)
- [`ArcLayoutManager.kt`](../../app/src/main/java/com/example/serviceandroid/custom/ArcLayoutManager.kt)
- [`VoiceSearch.kt`](../../app/src/main/java/com/example/serviceandroid/custom/VoiceSearch.kt)
- [`RadioSession.kt`](../../app/src/main/java/com/example/serviceandroid/playback/RadioSession.kt)
- [`LiveRadioState.kt`](../../app/src/main/java/com/example/serviceandroid/playback/LiveRadioState.kt)
- [`LiveClock.kt`](../../app/src/main/java/com/example/serviceandroid/playback/LiveClock.kt)
- [`RadioStationRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/radio/RadioStationRepository.kt)
- [`RadioRemoteSource.kt`](../../app/src/main/java/com/example/serviceandroid/data/radio/RadioRemoteSource.kt)
- [`LiveSchedule.kt`](../../app/src/main/java/com/example/serviceandroid/data/radio/LiveSchedule.kt)
- [`RadioMood.kt`](../../app/src/main/java/com/example/serviceandroid/data/radio/RadioMood.kt)
- [`Radio.kt`](../../app/src/main/java/com/example/serviceandroid/model/Radio.kt)
- [`fragment_radio.xml`](../../app/src/main/res/layout/fragment_radio.xml)
- [`item_radio.xml`](../../app/src/main/res/layout/item_radio.xml), [`item_mood_and_activity.xml`](../../app/src/main/res/layout/item_mood_and_activity.xml)
- [`layout_bottom_sheet_radio_schedule.xml`](../../app/src/main/res/layout/layout_bottom_sheet_radio_schedule.xml), [`item_radio_schedule.xml`](../../app/src/main/res/layout/item_radio_schedule.xml)
- [`supabase/README.md`](../../supabase/README.md)
