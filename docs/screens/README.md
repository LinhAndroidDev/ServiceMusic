# Tài liệu màn hình

Mỗi màn hình của app có một file mô tả: nó làm gì, mở từ đâu, người dùng thao tác được gì, dữ liệu lấy ở đâu, và các trường hợp đặc biệt (đang tải, trống, mất mạng, chưa đăng nhập).

> **Quy tắc:** sửa code của màn hình nào thì cập nhật file tài liệu của màn hình đó **trong cùng commit**. Xem [Khi nào phải cập nhật](#khi-nào-phải-cập-nhật).

## Danh sách màn hình

### Khung app

| Màn hình | File | Code chính |
|----------|------|------------|
| Khung chính: thanh tab, mini player, banner mạng | [main-shell.md](main-shell.md) | `MainActivity`, `bottomBar` (`BottomNavigationView`) |
| Splash | [splash.md](splash.md) | `SplashFragment` |
| Trình phát nhạc | [music-player.md](music-player.md) | `FragmentMusic` |

### Tab

| Màn hình | File | Code chính |
|----------|------|------------|
| Thư viện | [library.md](library.md) | `LibraryFragment` |
| Khám phá | [home.md](home.md) | `HomeFragment` |
| #zingchart | [zingchart.md](zingchart.md) | `ZingChartFragment` |
| Radio | [radio.md](radio.md) | `RadioFragment`, `BottomSheetRadioSchedule` |
| Cá nhân | [profile.md](profile.md) | `ProfileFragment` |

### Màn con

| Màn hình | File | Code chính |
|----------|------|------------|
| Bài hát theo chủ đề | [category-songs.md](category-songs.md) | `CategorySongsFragment` |
| Tìm kiếm | [search.md](search.md) | `FragmentSearchSong`, `SearchSongResultsFragment`, `SearchSingerResultsFragment` |
| Ca sĩ | [singer-detail.md](singer-detail.md) | `SingerDetailFragment` |
| Bài hát yêu thích | [favourite-songs.md](favourite-songs.md) | `FavouriteSongFragment` |
| Bài đã tải | [downloaded-songs.md](downloaded-songs.md) | `DownloadedSongsFragment` |
| Nghe gần đây | [recent-history.md](recent-history.md) | `RecentHistoryFragment` |
| Nghệ sĩ quan tâm | [followed-singers.md](followed-singers.md) | `FollowedSingersFragment` |
| Thêm nghệ sĩ | [add-artist.md](add-artist.md) | `AddArtistFragment` |
| Chi tiết playlist | [playlist-detail.md](playlist-detail.md) | `PlaylistDetailFragment` |
| Thêm bài vào playlist | [add-playlist-songs.md](add-playlist-songs.md) | `AddPlaylistSongsFragment` |
| Sửa playlist | [edit-playlist.md](edit-playlist.md) | `EditPlaylistFragment` |

Lỗi đã biết của từng màn hình: [../known-issues.md](../known-issues.md).

Các bottom sheet và dialog dùng chung (tuỳ chọn bài hát, chọn playlist, hẹn giờ tắt...) được mô tả trong file của màn hình mở chúng.

## Sơ đồ điều hướng

Mũi tên là "bấm ở màn này thì mở màn kia". Không vẽ nút quay lại. Hầu hết màn có danh sách bài đều mở [Trình phát nhạc](music-player.md) khi bấm một bài; các mũi tên đó được gộp vào nút "Bấm một bài".

```mermaid
flowchart LR
    splash[Splash] --> home
    tabs{{Thanh tab}} --> library & home & zingchart & radio & profile

    home[Khám phá] --> search & zingchart & category[Bài hát theo chủ đề]
    library[Thư viện] --> search & favourite[Bài hát yêu thích] & downloaded[Bài đã tải] & followed[Nghệ sĩ quan tâm] & recent[Nghe gần đây] & playlist[Chi tiết playlist]
    zingchart[#zingchart] --> search
    radio[Radio] --> search
    profile[Cá nhân] --> search

    search[Tìm kiếm] --> singer[Ca sĩ]
    followed --> singer & addArtist[Thêm nghệ sĩ]
    playlist --> addSongs[Thêm bài vào playlist] & editPlaylist[Sửa playlist]
    offline([Banner mất mạng]) --> downloaded

    song([Bấm một bài / mini player / notification / kênh radio đang phát]) --> player[Trình phát nhạc]
```

## Khi nào phải cập nhật

Cập nhật file của màn hình khi thay đổi làm khác đi điều mà file đang mô tả, ví dụ:

- Thêm, bỏ hoặc đổi hành vi một nút, thao tác, cử chỉ.
- Đổi cách mở màn hình, tham số truyền vào, hoặc nơi màn hình điều hướng tới. Cập nhật cả file của màn đích (mục **Mở từ đâu**) và [Sơ đồ điều hướng](#sơ-đồ-điều-hướng).
- Đổi nguồn dữ liệu, ViewModel, repository, cách cache.
- Đổi cách xử lý khi đang tải, danh sách trống, mất mạng, chưa đăng nhập, lỗi.
- Đổi tên, di chuyển hoặc xoá file code được liệt kê trong mục **File liên quan**.

Thêm màn hình mới thì tạo file mới theo mẫu dưới và thêm vào bảng trên. Xoá màn hình thì xoá file và dòng tương ứng.

Không cần cập nhật khi chỉ sửa style (màu, khoảng cách, font), đổi tên biến nội bộ, hoặc refactor không làm đổi hành vi.

Một thay đổi dùng chung (ví dụ `MusicService`, `SongRepository`, adapter dùng ở nhiều nơi) có thể ảnh hưởng nhiều màn hình: tìm tên class trong `docs/screens/` để biết file nào cần xem lại.

## Liên kết giữa các màn hình

Mỗi lần tài liệu nhắc tới một màn hình khác mà người dùng đi tới hoặc đi từ đó, tên màn hình phải là link tới file của nó:

- **Thao tác:** bấm nút nào mở màn nào thì link màn đích, ví dụ: ``Mở màn [Tìm kiếm](search.md) (`action_homeFragment_to_fragmentSearchSong`)``.
- **Mở từ đâu:** link màn nguồn, ví dụ: `- [Thư viện](library.md) → bấm một playlist`.
- Chữ của link là tên màn hình như trong bảng trên, không dùng tên file. Mở trình phát thì link [trình phát](music-player.md).
- Không link nhãn giao diện trong ngoặc kép (ví dụ tab "Ca sĩ" trong Tìm kiếm) và không tự link tới chính file đang viết.
- Hai chiều phải khớp: A ghi "mở B" thì file của B phải có A trong **Mở từ đâu**.

## Mẫu

```markdown
# <Tên màn hình>

<Một hai câu: màn hình dùng để làm gì.>

## Mở từ đâu

- [<Màn nguồn>](<file>.md) → <bấm gì> (<action trong main_nav.xml, launcher...>)
- Tham số: `<tên>` (<kiểu>) — <ý nghĩa>. Không có thì ghi "Không có".

## Giao diện

<Các phần chính trên màn hình, từ trên xuống.>

## Thao tác

| Thao tác | Kết quả |
|----------|---------|
| <Người dùng làm gì> | <App làm gì>. Mở màn khác thì link: Mở màn [<Tên màn>](<file>.md) |

## Dữ liệu

- ViewModel: `<Tên>` — <state chính nó giữ>.
- Nguồn: <repository / Firestore / Room / Supabase...>, <cache nếu có>.

## Trường hợp đặc biệt

- **Đang tải:** ...
- **Trống:** ...
- **Mất mạng:** ...
- **Chưa đăng nhập:** ... (bỏ dòng nào không áp dụng)

## File liên quan

- [`<File>.kt`](../../app/src/main/java/com/example/serviceandroid/...)
- [`<layout>.xml`](../../app/src/main/res/layout/...)
```
