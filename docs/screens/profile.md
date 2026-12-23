# Cá nhân

Tab tài khoản: đăng nhập / đăng xuất Google, xem tên, email và ảnh đại diện. Sau khi đăng nhập, màn hỏi có đồng bộ lịch sử nghe trên máy lên tài khoản không. Phần còn lại của màn là các mục giới thiệu gói nâng cấp và dịch vụ, chỉ để hiển thị.

## Mở từ đâu

- Tab "Cá nhân" trên thanh dưới (`nav_profile` → `navController.moveTo(R.id.profileFragment)` trong `MainActivity`).
- Tham số: Không có.

## Giao diện

Từ trên xuống:

- **Header** (`layout_header`) — tiêu đề "Cá nhân", icon cài đặt và icon thông báo (chỉ hiển thị), icon tìm kiếm. Icon micro bị ẩn.
- **Thẻ tài khoản** — avatar tròn, tên, email và một nút:
  - Chưa đăng nhập: "Đăng nhập tài khoản", "Lưu và đồng bộ trải nghiệm nghe nhạc", nút "Đăng nhập bằng Google", avatar mặc định.
  - Đã đăng nhập: tên tài khoản Google (trống thì "Người dùng Music App"), email, nút "Đăng xuất", ảnh Google.
  - Đang xử lý: vòng xoay giữa thẻ, thẻ mờ đi, nút bị khoá.
- **"Nâng cấp tài khoản"** — danh sách ngang hai thẻ gói Plus (19,000đ) và Premium (49,000đ). Mỗi thẻ rộng 80% màn, các thẻ chồng mép nhau, cuộn dừng đúng thẻ (`LinearSnapHelper`).
- **"Trải nghiệm nghe nhạc nâng cao"** — hai ô "Âm thanh vượt trội (Lossless)" và "Chuyển bài mượt mà (Crossfade)".
- **"Dịch vụ"** — "Tiết kiệm 3G/4G truy cập", "Nhập code".
- **"Cá nhân"** — "Danh sách quan tâm", "Danh sách chặn", "Danh sách tạm ẩn".

Thẻ gói, các ô và các dòng ở ba phần cuối chưa gắn thao tác nào.

Avatar trên màn: Glide `circleCrop()`, placeholder `bg_grey_circle`. Ảnh lỗi hoặc chưa đăng nhập thì dùng `img_avatar`, cũng cắt tròn.

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| Bấm icon tìm kiếm | Mở [Tìm kiếm](search.md) (`action_profileFragment_to_fragmentSearchSong`), ô tìm kiếm trống |
| Bấm "Đăng nhập bằng Google" | Mở danh sách tài khoản Google (Credential Manager, `GoogleSignInHelper`). Chọn tài khoản thì đăng nhập Firebase và ghi hồ sơ lên Firestore. Huỷ chọn thì không làm gì |
| Bấm "Đăng xuất" | Đăng xuất Firebase ngay, không hỏi xác nhận. Thẻ về trạng thái chưa đăng nhập |
| Hộp thoại "Đồng bộ lịch sử nghe?" → "Đồng bộ" | Đưa lịch sử nghe trên máy lên tài khoản, xong thì xoá bản trên máy. Toast "Đã đồng bộ lịch sử nghe" |
| Hộp thoại "Đồng bộ lịch sử nghe?" → "Không đồng bộ" | Xoá lịch sử nghe trên máy. Toast "Đã xóa lịch sử nghe local" |
| Vuốt ngang danh sách gói | Chuyển giữa Plus và Premium |
| Bấm back | Toast "Nhấn thêm lần nữa để thoát". Bấm lần nữa trong 2 giây thì thoát app (xử lý chung cho các tab trong `MainActivity`) |

Hộp thoại đồng bộ hiện khi trạng thái đăng nhập đổi từ chưa đăng nhập sang đã đăng nhập trong lúc `ProfileViewModel` đang sống, và Room còn lịch sử nghe. Không đóng được bằng back hay bấm ra ngoài.

## Dữ liệu

- ViewModel: `ProfileViewModel` — giữ `ProfileUiState` (`user`, `isLoading`, `errorMessage`) và gửi sự kiện một lần `ProfileEvent` (`AskToSyncLocalHistory`, `LocalHistorySynced`, `LocalHistoryDiscarded`).
- Đăng nhập: `GoogleSignInHelper.requestIdToken()` lấy ID token (cần `default_web_client_id` từ `google-services.json`). `AuthRepository` (`FirebaseAuthRepository`) đăng nhập Firebase bằng token và phát `authState`.
- Hồ sơ: `UserRepository` ghi `users/{uid}` bằng transaction. Mở màn khi đã đăng nhập thì gọi `ensureProfile`. Đăng nhập xong thì gọi `upsertAfterLogin`.
- Lịch sử nghe: `RecentHistoryRepository`. `hasLocalHistory()` đếm bản ghi Room. `syncLocalHistory()` ghi vào Firestore `users/{uid}/recentSongs`: cộng dồn số lần nghe, ghi đè thông tin bài nếu bản trên máy mới hơn, rồi xoá Room. `discardLocalHistory()` chỉ xoá Room.
- Gói nâng cấp: `getUpdateAccounts()` tạo cứng hai gói từ `strings.xml`, hiển thị bằng `UpdateAccountAdapter`.
- Avatar ở tab "Cá nhân" của thanh dưới: mỗi lần màn vẽ lại thông tin người dùng, `ProfileFragment` gọi `MainActivity.updateProfileTabAvatar(user)` → `BottomNavigationView.showProfileAvatar()`. Đã đăng nhập thì icon tab là ảnh Google cắt tròn, không bị tô màu theo trạng thái chọn. Chưa đăng nhập thì về icon `ic_profile`. `MainActivity` cũng cập nhật icon này khi khởi động và sau khi đăng nhập từ hộp thoại của màn khác.

## Trường hợp đặc biệt

- **Đang tải:** khi đăng nhập hoặc đồng bộ lịch sử: vòng xoay trên thẻ, thẻ mờ, nút bị khoá.
- **Chưa đăng nhập:** thẻ hiện "Đăng nhập tài khoản" và nút "Đăng nhập bằng Google".
- **Lỗi đăng nhập:** toast lỗi. Thiếu cấu hình OAuth thì "Thiếu OAuth Web Client ID. Hãy cập nhật google-services.json sau khi thêm SHA-1 và SHA-256 trên Firebase." Không mở được danh sách tài khoản thì "Không thể mở danh sách tài khoản Google". Token sai thì "Thông tin đăng nhập Google không hợp lệ". Firebase lỗi thì nội dung lỗi, hoặc "Không thể đăng nhập bằng Google".
- **Lỗi ghi hồ sơ:** vẫn đăng nhập, toast "Đăng nhập thành công nhưng chưa thể đồng bộ hồ sơ lên Firestore" (hoặc "Chưa thể đồng bộ hồ sơ người dùng lên Firestore" khi mở màn).
- **Lỗi đồng bộ lịch sử:** toast "Không thể đồng bộ lịch sử. Dữ liệu local vẫn được giữ lại." Lỗi khi xoá thì "Không thể xóa lịch sử nghe local".

## File liên quan

- [`ProfileFragment.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/profile/ProfileFragment.kt)
- [`ProfileViewModel.kt`](../../app/src/main/java/com/example/serviceandroid/fragment/profile/ProfileViewModel.kt)
- [`AuthRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/auth/AuthRepository.kt)
- [`GoogleSignInHelper.kt`](../../app/src/main/java/com/example/serviceandroid/data/auth/GoogleSignInHelper.kt)
- [`UserRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/user/UserRepository.kt)
- [`RecentHistoryRepository.kt`](../../app/src/main/java/com/example/serviceandroid/data/recent/RecentHistoryRepository.kt)
- [`UpdateAccountAdapter.kt`](../../app/src/main/java/com/example/serviceandroid/adapter/UpdateAccountAdapter.kt)
- [`UpdateAccount.kt`](../../app/src/main/java/com/example/serviceandroid/model/UpdateAccount.kt)
- [`OverlapItemDecoration.kt`](../../app/src/main/java/com/example/serviceandroid/custom/OverlapItemDecoration.kt)
- [`BottomNavigationProfileAvatar.kt`](../../app/src/main/java/com/example/serviceandroid/custom/BottomNavigationProfileAvatar.kt)
- [`MainActivity.kt`](../../app/src/main/java/com/example/serviceandroid/MainActivity.kt) — `updateProfileTabAvatar()`
- [`fragment_profile.xml`](../../app/src/main/res/layout/fragment_profile.xml)
- [`layout_header.xml`](../../app/src/main/res/layout/layout_header.xml)
- [`item_update_account.xml`](../../app/src/main/res/layout/item_update_account.xml)
