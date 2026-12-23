# Ca sĩ

Thông tin một ca sĩ: ảnh, số bài, giới thiệu, nút Quan tâm, nút Phát nhạc và danh sách bài hát của ca sĩ.

## Mở từ đâu

- Màn [Tìm kiếm](search.md): bấm một ca sĩ trong danh sách gợi ý hoặc tab "Ca sĩ" (`action_fragmentSearchSong_to_singerDetailFragment`).
- Màn [Nghệ sĩ quan tâm](followed-singers.md): bấm một ca sĩ (`action_followedSingersFragment_to_singerDetailFragment`).
- Tham số: `singerId` (String, bắt buộc) — id document trong collection `singers` của Firestore.

## Giao diện

Từ trên xuống:

- Nút back.
- Avatar tròn của ca sĩ (Coil, `loadSingerAvatar`).
- Tên ca sĩ.
- Số bài: "%d bài hát", đếm theo số bài đã tải về màn này.
- Hai nút: "Quan tâm" (viền xám) / "Đã quan tâm" (nền tím, chữ trắng), và "Phát nhạc". Hai nút bị khoá cho đến khi tải xong thông tin ca sĩ.
- "Thông tin" và đoạn giới thiệu. Chỉ hiện khi ca sĩ có giới thiệu. Dài hơn 3 dòng thì cắt ở dòng thứ 3 và thêm "… xem thêm" màu tím.
- Vòng xoay khi đang tải.
- Danh sách bài hát của ca sĩ (`PagerNewReleaseAdapter`, kiểu `TYPE_NATIONAL`): ảnh, tên bài, tên ca sĩ, nút ba chấm.

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Bấm "xem thêm" | Hiện toàn bộ giới thiệu, cuối đoạn có "thu gọn" |
| Bấm "thu gọn" | Thu về 3 dòng với "… xem thêm" |
| Bấm "Quan tâm" khi đã đăng nhập | Lưu ca sĩ vào danh sách quan tâm, toast "Đã quan tâm". Nút đổi thành "Đã quan tâm" |
| Bấm "Quan tâm" khi chưa đăng nhập | Hộp thoại "Đăng nhập để quan tâm" với hai nút "Đăng nhập" / "Để sau". Chọn "Đăng nhập" thì đăng nhập Google rồi quan tâm luôn |
| Bấm "Đã quan tâm" | Bỏ quan tâm, toast "Đã bỏ quan tâm". Không hỏi xác nhận |
| Bấm "Phát nhạc" | Lấy cả danh sách bài của ca sĩ làm hàng đợi, phát bài đầu tiên và mở [trình phát](music-player.md) |
| Bấm một bài | Lấy cả danh sách làm hàng đợi, phát bài đó và mở [trình phát](music-player.md) (`MusicPlayerLauncher`) |
| Bấm nút ba chấm của bài | Mở `BottomSheetOptionMusic`: "Tải về" / "Xóa khỏi Đã tải", "Thêm vào thư viện", "Thêm vào playlist" |
| Bấm nút back | Quay lại màn trước |

## Dữ liệu

- ViewModel: `SingerDetailViewModel` — giữ `SingerDetailUiState`: `singer`, `songs`, `isLoading`, `error`, `isFollowed`.
- Ca sĩ: `FirestoreMusicRepository.getSinger(singerId)`.
- Bài hát: `FirestoreMusicRepository.getSongsBySinger(singerId)` — bài có `singerIds` chứa id ca sĩ, tối đa 50 bài. Hai lệnh đọc chạy song song.
- Quan tâm: `FollowedSingerRepository` — Firestore `users/{uid}/followedSingers/{singerId}` (lưu tên, avatar, thời điểm). Trạng thái "Đã quan tâm" nghe realtime, nên đổi ở màn khác cũng cập nhật ở đây.
- Đăng nhập trước khi quan tâm: `MainActivity.ensureSignedInForArtist()`.

## Trường hợp đặc biệt

- **Đang tải:** vòng xoay hiện, hai nút bị khoá.
- **Trống:** ca sĩ không có bài thì hiện "Chưa có bài hát của ca sĩ này". Bấm "Phát nhạc" lúc này thì toast "Ca sĩ này chưa có bài hát".
- **Lỗi / không tìm thấy ca sĩ:** tên hiện "Chưa có thông tin ca sĩ", ẩn phần "Thông tin", hai nút bị khoá. `singerId` rỗng cũng vào trường hợp này.
- **Mất mạng:** đọc ca sĩ và bài hát dùng cache Firestore nếu có. Quan tâm / bỏ quan tâm thì toast "Cần kết nối internet để thay đổi nghệ sĩ quan tâm".
- **Chưa đăng nhập:** nút luôn là "Quan tâm". Bấm thì hỏi đăng nhập như trên.
- **Ghi lỗi:** toast nội dung lỗi, hoặc "Không thể cập nhật nghệ sĩ quan tâm" nếu không có nội dung.

## File liên quan

- [`SingerDetailFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/singer/SingerDetailFragment.kt)
- [`SingerDetailViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/singer/SingerDetailViewModel.kt)
- [`FollowedSingerRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/artist/FollowedSingerRepository.kt)
- [`FirestoreMusicRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/firestore/FirestoreMusicRepository.kt)
- [`PagerNewReleaseAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/PagerNewReleaseAdapter.kt)
- [`BottomSheetOptionMusic.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomSheetOptionMusic.kt)
- [`MusicPlayerLauncher.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/music/MusicPlayerLauncher.kt)
- [`MainActivity.kt`](../../app/src/main/java/com/example/serviceandroid/MainActivity.kt) — `ensureSignedInForArtist()`
- [`fragment_singer_detail.xml`](../../app/src/main/res/layout/fragment_singer_detail.xml)
- [`item_pager_new_release.xml`](../../app/src/main/res/layout/item_pager_new_release.xml)
