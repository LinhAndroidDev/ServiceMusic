# Nghệ sĩ quan tâm

Danh sách ca sĩ người dùng đã bấm Quan tâm, kèm lối vào màn [Thêm nghệ sĩ](add-artist.md).

## Mở từ đâu

- [Thư viện](library.md) → mục "Nghệ sĩ" (`navigate(R.id.followedSingersFragment)`).
- Tham số: Không có.

## Giao diện

- Nút quay lại, tiêu đề "Nghệ sĩ".
- Danh sách ca sĩ (`FollowedSingersAdapter`, dùng layout `item_search_singer`): avatar tròn, tên. Quan tâm gần nhất ở trên.
- Dòng cuối danh sách luôn là nút "Thêm nghệ sĩ".
- Dòng trống "Chưa quan tâm nghệ sĩ nào" khi chưa có ai.

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Bấm quay lại | Về màn trước |
| Bấm một ca sĩ | Mở màn [Ca sĩ](singer-detail.md) với `singerId` (`action_followedSingersFragment_to_singerDetailFragment`) |
| Bấm "Thêm nghệ sĩ" | Đã đăng nhập: mở màn [Thêm nghệ sĩ](add-artist.md), trượt từ dưới lên (`action_followedSingersFragment_to_addArtistFragment`). Chưa đăng nhập: hỏi đăng nhập trước |

Màn này không có thao tác bỏ quan tâm. Bỏ quan tâm làm ở màn [Ca sĩ](singer-detail.md).

## Dữ liệu

- Không có ViewModel. Fragment inject thẳng `FollowedSingerRepository` và collect `observeFollowed()`.
- Nguồn: Firestore `users/{uid}/followedSingers`, nghe realtime, sắp theo `createdAt` mới nhất trước.
- Danh sách tự cập nhật khi quay về từ Thêm nghệ sĩ hoặc màn Ca sĩ.

## Trường hợp đặc biệt

- **Trống:** "Chưa quan tâm nghệ sĩ nào". Nút "Thêm nghệ sĩ" vẫn hiện.
- **Chưa đăng nhập:** danh sách trống. Bấm "Thêm nghệ sĩ" hiện dialog "Đăng nhập để quan tâm" với nút "Đăng nhập" / "Để sau". Đăng nhập xong thì mở luôn màn [Thêm nghệ sĩ](add-artist.md).
- **Mất mạng:** bấm "Đăng nhập" trong dialog khi offline thì báo "Cần kết nối internet để thay đổi nghệ sĩ quan tâm".
- **Lỗi:** lỗi đọc Firestore thì hiện như danh sách trống.

## File liên quan

- [`FollowedSingersFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/library/FollowedSingersFragment.kt)
- [`FollowedSingersAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/FollowedSingersAdapter.kt)
- [`FollowedSingerRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/artist/FollowedSingerRepository.kt)
- [`MainActivity.kt`](../../app/src/main/java/com/example/serviceandroid/MainActivity.kt) — `ensureSignedInForArtist`
- [`fragment_followed_singers.xml`](../../app/src/main/res/layout/fragment_followed_singers.xml)
- [`item_search_singer.xml`](../../app/src/main/res/layout/item_search_singer.xml)
- [`item_add_artist_footer.xml`](../../app/src/main/res/layout/item_add_artist_footer.xml)
