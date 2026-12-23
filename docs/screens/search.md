# Tìm kiếm

Tìm bài hát và ca sĩ theo từ khoá gõ tay hoặc nói. Khi chưa gõ thì hiện lịch sử tìm kiếm và đề xuất. Khi đang gõ thì hiện gợi ý nhanh. Khi chốt từ khoá thì hiện kết quả theo hai tab **Bài hát** và **Ca sĩ**.

## Mở từ đâu

- Icon tìm kiếm trên header của [Khám phá](home.md), [Thư viện](library.md), [#zingchart](zingchart.md), [Radio](radio.md), [Cá nhân](profile.md) (các action `action_<tab>_to_fragmentSearchSong` trong `main_nav.xml`). Mở với ô tìm kiếm trống.
- Icon micro trên header của [Khám phá](home.md), [Thư viện](library.md), [#zingchart](zingchart.md), [Radio](radio.md): nói xong thì mở màn này với `committedQuery` là câu vừa nói. Màn [Cá nhân](profile.md) ẩn micro.
- Tham số: `committedQuery` (String, mặc định `""`) — từ khoá đã chốt. Khác rỗng thì màn điền từ khoá vào ô, tìm ngay ở chế độ kết quả (tab) và lưu lịch sử. Rỗng thì màn khôi phục từ khoá cũ nếu `SearchViewModel` còn giữ (ví dụ quay lại từ màn [Ca sĩ](singer-detail.md)), không có thì focus ô tìm kiếm và mở bàn phím.

## Giao diện

Từ trên xuống:

- **Header** — nút back, ô tìm kiếm (`CustomSearchView`, gợi ý "Tìm kiếm bài hát, nghệ sĩ...") và nút xoá chữ (chỉ hiện khi ô có chữ).
- **Chưa gõ** — hai phần, phần nào rỗng thì ẩn:
  - "Tìm gần đây" kèm nút "Xóa tất cả". Mỗi từ khoá là một chip có nút x. Tối đa 10 chip.
  - "Đề xuất cho bạn". Chip không có nút x. Tối đa 6 chip.
- **Đang gõ** — một danh sách gợi ý (`SearchPreviewAdapter`): tối đa 3 tên liên quan (tên bài hoặc tên ca sĩ), rồi tiêu đề "Bài hát" và các bài, rồi tiêu đề "Ca sĩ" và các ca sĩ.
- **Đã chốt từ khoá** — tab "Bài hát" / "Ca sĩ" (`TabLayout` + `ViewPager2`). Tab Bài hát là `SearchSongResultsFragment`, tab Ca sĩ là `SearchSingerResultsFragment`.
- **Vòng xoay** giữa màn khi đang chờ kết quả.
- **Nút micro nổi** ở góc phải dưới. Nút tự đẩy lên để không bị bàn phím, thanh tab và mini player che.

Dòng bài hát: ảnh, tên bài, tên ca sĩ, nút ba chấm. Dòng ca sĩ: avatar tròn, tên ca sĩ, chữ "Ca sĩ".

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Gõ chữ | Sau 350 ms thì tìm và hiện danh sách gợi ý. Không lưu lịch sử |
| Xoá hết chữ (gõ hoặc bấm nút xoá chữ) | Về trạng thái chưa gõ: lịch sử và đề xuất |
| Bấm Tìm / Enter trên bàn phím | Chốt từ khoá: lưu lịch sử, hiện hai tab kết quả |
| Bấm chip trong "Tìm gần đây" hoặc "Đề xuất cho bạn" | Điền chip vào ô và chốt từ khoá |
| Bấm nút x trên chip lịch sử | Xoá từ khoá đó khỏi lịch sử |
| Bấm "Xóa tất cả" | Xoá toàn bộ lịch sử tìm kiếm của tài khoản |
| Bấm tên liên quan trong danh sách gợi ý | Điền tên đó vào ô và chốt từ khoá |
| Bấm một bài (gợi ý hoặc tab Bài hát) | Lấy danh sách bài kết quả làm hàng đợi, phát bài đó và mở [trình phát](music-player.md) (`MusicPlayerLauncher`) |
| Bấm nút ba chấm của bài | Mở `BottomSheetOptionMusic` cho bài đó |
| Trong tuỳ chọn bài: "Tải về" / "Xóa khỏi Đã tải" | Tải bài về máy, hoặc xoá bài đã tải. Đang tải thì nút hiện "Đang tải…" và bị khoá |
| Trong tuỳ chọn bài: "Thêm vào thư viện" / "Đã thêm vào thư viện" | Thêm vào bài yêu thích, hoặc hỏi xác nhận rồi bỏ yêu thích. Chưa đăng nhập thì hỏi đăng nhập |
| Trong tuỳ chọn bài: "Thêm vào playlist" | Chưa đăng nhập thì hỏi đăng nhập. Xong thì mở `BottomSheetPickPlaylist` |
| Bấm một ca sĩ (gợi ý hoặc tab Ca sĩ) | Mở màn [Ca sĩ](singer-detail.md) (`action_fragmentSearchSong_to_singerDetailFragment`, truyền `singerId`) |
| Vuốt ngang hoặc bấm tab | Chuyển giữa "Bài hát" và "Ca sĩ" |
| Bấm nút micro | Xin quyền micro nếu chưa có, rồi mở hộp thoại "Tìm kiếm bằng giọng nói" |
| Nói trong hộp thoại | Hiện chữ đang nhận dạng. Có kết quả thì đóng hộp thoại, điền vào ô và chốt từ khoá |
| Bấm "Huỷ" trong hộp thoại | Đóng hộp thoại, không tìm |
| Bấm nút back | Quay lại màn trước |

## Dữ liệu

- ViewModel: `SearchViewModel` — giữ `SearchUiState`: `query`, `songs`, `singers`, `relatedNames`, `isSearching`, `mode` (`TYPING` khi đang gõ, `COMMITTED` khi đã chốt), `recentQueries`, `suggestions`. Hai tab con dùng chung ViewModel của màn cha (`requireParentFragment()`).
- Bài hát: lọc trên cache của `SongRepository` (gộp bài mới và top bài). Cache trống thì tải lại trước khi lọc. Khớp theo tên bài, tên ca sĩ, tên thể loại, không phân biệt dấu (`VietnameseFold`). Tối đa 20 bài.
- Ca sĩ: `FirestoreMusicRepository.getSingers()`, lọc theo tên, không phân biệt dấu. Tối đa 20 ca sĩ.
- Tên liên quan: `SearchCatalog.relatedNames()`, lấy xen kẽ tên bài và tên ca sĩ, ưu tiên tên chứa từ khoá.
- Đề xuất: tên bài trong top bài và tên thể loại (`getCategories()`), bỏ những từ đã có trong lịch sử.
- Lịch sử: `SearchHistoryRepository` — Firestore `users/{uid}/searchQueries`, nghe realtime, mới nhất trước. Mỗi từ khoá một document, id là từ khoá đã bỏ dấu, nên tìm lại cùng từ chỉ cập nhật thời gian.
- Giọng nói: `VoiceSearch` xin quyền `RECORD_AUDIO`, `VoiceSearchDialog` dùng `SpeechRecognizer` với tiếng Việt (`vi-VN`).

## Trường hợp đặc biệt

- **Đang tải:** vòng xoay giữa màn trong lúc chờ kết quả của từ khoá mới.
- **Trống:** tab Bài hát hiện "Không có bài hát", tab Ca sĩ hiện "Không có ca sĩ". Khi đang gõ mà không có gì khớp, danh sách gợi ý để trống.
- **Mất mạng:** `FirestoreMusicRepository` dùng cache Firestore nếu có. Nhận dạng giọng nói báo "Cần kết nối mạng để nhận dạng giọng nói".
- **Chưa đăng nhập:** không có phần "Tìm gần đây" và không lưu lịch sử. Đề xuất vẫn hiện.
- **Giọng nói:** từ chối quyền micro thì toast "Cần quyền micro để tìm kiếm bằng giọng nói". Máy không hỗ trợ thì hiện "Thiết bị không hỗ trợ nhận dạng giọng nói". Không nghe rõ thì hiện "Không nghe rõ. Thử nói lại" và tự nghe lại.

## File liên quan

- [`FragmentSearchSong.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/FragmentSearchSong.kt)
- [`SearchViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/SearchViewModel.kt)
- [`SearchSongResultsFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/SearchSongResultsFragment.kt)
- [`SearchSingerResultsFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/SearchSingerResultsFragment.kt)
- [`SearchResultsPagerAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/SearchResultsPagerAdapter.kt)
- [`SearchPreviewAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/SearchPreviewAdapter.kt)
- [`SearchSongAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/SearchSongAdapter.kt)
- [`SearchSingerAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/SearchSingerAdapter.kt)
- [`SearchCatalog.kt`](../../app/src/main/java/com/example/serviceandroid/data/search/SearchCatalog.kt)
- [`SearchHistoryRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/search/SearchHistoryRepository.kt)
- [`SearchQuery.kt`](../../app/src/main/java/com/example/serviceandroid/data/search/SearchQuery.kt)
- [`CustomSearchView.kt`](../../app/src/main/java/com/example/serviceandroid/custom/CustomSearchView.kt)
- [`VoiceSearch.kt`](../../app/src/main/java/com/example/serviceandroid/custom/VoiceSearch.kt)
- [`VoiceSearchDialog.kt`](../../app/src/main/java/com/example/serviceandroid/custom/VoiceSearchDialog.kt)
- [`BottomSheetOptionMusic.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetOptionMusic.kt)
- [`fragment_search_song.xml`](../../app/src/main/res/layout/fragment_search_song.xml)
- [`fragment_search_song_results.xml`](../../app/src/main/res/layout/fragment_search_song_results.xml)
- [`custom_search_view.xml`](../../app/src/main/res/layout/custom_search_view.xml)
- [`item_search_chip.xml`](../../app/src/main/res/layout/item_search_chip.xml)
- [`item_search_related_name.xml`](../../app/src/main/res/layout/item_search_related_name.xml)
- [`item_search_section_header.xml`](../../app/src/main/res/layout/item_search_section_header.xml)
- [`item_search_singer.xml`](../../app/src/main/res/layout/item_search_singer.xml)
- [`layout_dialog_voice_search.xml`](../../app/src/main/res/layout/layout_dialog_voice_search.xml)
