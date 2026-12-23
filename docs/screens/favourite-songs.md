# Bài hát yêu thích

Danh sách bài hát người dùng đã lưu vào thư viện, theo tài khoản Google. Có sắp xếp và bỏ yêu thích.

## Mở từ đâu

- [Thư viện](library.md) → mục "Bài hát yêu thích" (`navigate(R.id.favouriteSongFragment)`).
- Tham số: Không có.

## Giao diện

- Nút quay lại, tiêu đề "Bài hát yêu thích".
- Dòng đếm: "%d bài hát . Đã lưu vào thư viện".
- Nút "PHÁT NGẪU NHIÊN".
- Hàng "Lọc" bên trái, kiểu sắp xếp hiện tại bên phải ("Mới nhất", "Cũ nhất", "Tên bài hát (A-Z)", "Tên nghệ sĩ (A-Z)").
- Danh sách bài (`PagerNewReleaseAdapter`, kiểu `TYPE_NATIONAL`): ảnh, tên bài, ca sĩ, icon tim, nút thêm tuỳ chọn.
- Thẻ hướng dẫn lọc: "Lọc bài hát theo nghệ sĩ, thể loại… để bạn dễ dàng lựa chọn" với nút "Đã hiểu".

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Bấm quay lại | Về màn trước |
| Bấm một bài | Phát bài đó, hàng đợi là danh sách đang hiện (đúng thứ tự sắp xếp), mở [trình phát](music-player.md) |
| Bấm icon tim của một bài | Dialog xác nhận: tiêu đề là tên bài, "Xoá bài hát khỏi thư viện?", nút "Xoá" / "Huỷ". Bấm "Xoá" thì bỏ yêu thích |
| Bấm nút tuỳ chọn của một bài | Mở `BottomSheetOptionMusic` (xem dưới) |
| Bấm kiểu sắp xếp | Mở `BottomSheetSongArrangement` "Sắp xếp theo", dấu tích ở kiểu đang chọn |
| Chọn một kiểu sắp xếp | Lưu vào SharedPreferences, sắp lại danh sách ngay, đổi nhãn, đóng sheet |
| Bấm "Đã hiểu" | Ẩn thẻ hướng dẫn lọc, lưu lại để không hiện nữa |
| Bấm "PHÁT NGẪU NHIÊN" / "Lọc" | Không làm gì (chưa gắn xử lý) |

`BottomSheetOptionMusic` mở từ màn này:

| Mục | Kết quả |
|-----|---------|
| "Tải về" / "Xóa khỏi Đã tải" | Xếp hàng tải bài (WorkManager), báo "Đã bắt đầu tải bài hát". Đã tải thì xoá file, báo "Đã xoá bài hát khỏi Đã tải". Đang tải thì nút mờ, hiện "Đang tải…" |
| "Đã thêm vào thư viện" | Dialog xác nhận bỏ yêu thích. Xong báo "Đã xoá khỏi bài hát yêu thích" |
| "Thêm vào playlist" | Kiểm tra đăng nhập, rồi mở `BottomSheetPickPlaylist` để chọn hoặc tạo playlist |

Các mục còn lại trong sheet ("Phát nội dung tương tự", "Phát kế tiếp", "Xem nghệ sĩ"...) chưa gắn xử lý.

## Dữ liệu

- ViewModel: `FragmentFavouriteSongViewModel` (scope activity, dùng chung với Thư viện) — `songs` (đã sắp xếp), `favouriteCount`.
- Nguồn: `FavouriteSongRepository`, Firestore `users/{uid}/favouriteSongs`, nghe realtime. Sắp xếp làm trên máy (`sortFavouriteRecords`, tên so theo tiếng Việt).
- Kiểu sắp xếp và cờ "đã xem hướng dẫn lọc": `SharePreferenceRepository`.
- Bỏ yêu thích qua `MainActivity.requestRemoveFavourite`.

## Trường hợp đặc biệt

- **Trống:** "Bạn chưa có bài hát ưa thích nào" và "Hãy lưu về bài hát bạn yêu thích để có thể nghe lại bất cứ lúc nào".
- **Hướng dẫn lọc:** hiện sau 3 giây nếu chưa bấm "Đã hiểu" và danh sách không trống.
- **Mất mạng:** bỏ yêu thích báo "Cần kết nối internet để thay đổi bài hát yêu thích".
- **Chưa đăng nhập:** danh sách trống (hiện trạng thái trống). Bỏ yêu thích báo "Bạn cần đăng nhập để sử dụng bài hát yêu thích".
- **Lỗi ghi:** báo lỗi từ Firestore, không có thì "Không thể cập nhật bài hát yêu thích".

## File liên quan

- [`FavouriteSongFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/favourite_song/FavouriteSongFragment.kt)
- [`FragmentFavouriteSongViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/favourite_song/FragmentFavouriteSongViewModel.kt)
- [`FavouriteSongRepository.kt`](../../app/src/main/java/com/example/serviceandroid/database/repository/FavouriteSongRepository.kt)
- [`BottomSheetSongArrangement.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetSongArrangement.kt)
- [`BottomSheetSongArrangementViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetSongArrangementViewModel.kt)
- [`BottomSheetOptionMusic.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetOptionMusic.kt)
- [`DialogConfirm.kt`](../../app/src/main/java/com/example/serviceandroid/custom/DialogConfirm.kt)
- [`PagerNewReleaseAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/PagerNewReleaseAdapter.kt)
- [`SharePreferenceRepository.kt`](../../app/src/main/java/com/example/serviceandroid/utils/SharePreferenceRepository.kt)
- [`MainActivity.kt`](../../app/src/main/java/com/example/serviceandroid/MainActivity.kt) — `requestRemoveFavourite`
- [`fragment_favourite_song.xml`](../../app/src/main/res/layout/fragment_favourite_song.xml)
- [`layout_bottom_sheet_song_arrangement.xml`](../../app/src/main/res/layout/layout_bottom_sheet_song_arrangement.xml)
