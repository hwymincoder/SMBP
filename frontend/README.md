# SMBP Frontend

Dành cho thành viên nhóm làm FE. Đã có đủ các màn: đăng nhập/đăng ký, Bảng tin, Chi tiết bài viết, Bạn bè, Tìm kiếm, Thông báo và Trang cá nhân.

Giao diện theo file Figma *Facebook Web Redesign - Dark*: nền `#181820`, màu nhấn `#2374E1`, card `white/3` viền `white/7` bo góc 5px, sidebar 300px, header 75px, feed 500px, cột phải 250px. Tên, logo và font (Plus Jakarta Sans thay cho Gilroy trả phí) dùng của SMBP.

Cấu trúc theo template `mss301-digilib-fe`: React + Vite (JavaScript), Tailwind CSS + shadcn/ui, Zustand, Axios.

## Chạy

Cần Node.js 20 trở lên và backend đang chạy (xem [docs/LOCAL_SETUP.intellij.md](../docs/LOCAL_SETUP.intellij.md)).

```bash
cd frontend
npm install
npm run dev
```

Mở http://localhost:5173. Khi dev, Vite chuyển `/api` tới gateway `localhost:8072`. Khi build production, đặt `VITE_API_BASE_URL` là địa chỉ gateway.

## Cấu trúc

```
src/
├── api/             # mỗi service một file, chỉ gọi HTTP
├── components/
│   ├── layout/      # khung trang
│   ├── common/      # component dùng lại
│   └── ui/          # shadcn: npx shadcn@latest add button
├── hooks/
├── lib/             # token, SSE, cn()
├── pages/<domain>/  # mỗi route một file
├── routes/          # chặn route cần đăng nhập
├── store/           # Zustand
└── utils/
```

Route khai báo trong `src/App.jsx`.

## Quy tắc khi ghép giao diện

- **Gọi API qua `src/api`**, không dùng `fetch` hay `axios` trực tiếp. `axiosClient` tự gắn token và tự refresh khi gặp `401`.
- **Không tự gọi `/api/v1/auth/refresh`.** Refresh token chỉ dùng được một lần; dùng lại token cũ sẽ làm backend thu hồi mọi phiên đăng nhập. `refreshTokens()` đã chặn việc này, kể cả khi mở nhiều tab.
- **Phân trang bằng cursor:** response có `items` và `nextCursor`; `nextCursor` là `null` thì đã hết.
- **Lấy feed qua `feedApi.getFeed()`:** hàm này đưa dữ liệu của feed dự phòng về cùng một dạng, nên `author`, `reactions`, `commentCount` luôn có, nhưng `author.displayName` có thể là `null`.
- **Chấp nhận kết bạn qua `useFriendStore.accept()`:** tài khoản `NEW` được cập nhật token ngay để chuyển sang feed bạn bè. Bên gửi lời mời được xử lý tự động khi nhận thông báo `FRIEND_ACCEPTED`.
- **Tên và avatar theo `userId`:** comment, story, danh sách bạn bè chỉ trả id, dùng `useProfileStore.ensureProfiles(ids)` rồi đọc `profiles[id]`.
- **Nút kết bạn:** lấy trạng thái bằng `useRelationships(ids)` rồi truyền vào `RelationshipActions`, không tự suy ra từ danh sách bạn bè.
- **Bài viết ngoài feed:** API post chỉ trả dữ liệu thô, dùng `hydratePosts(posts)` để có tác giả, reaction và số bình luận trước khi đưa vào `PostCard`.
- **Reaction là công tắc:** `react()` với đúng loại đang có sẽ xóa reaction, response trả `reactionType: null`; gửi loại khác sẽ đổi loại.
- **Bình luận lấy từ API:** dùng `hydrateComments(comments)` để gắn reaction trước khi hiển thị. Bình luận nhận reaction với `targetType: 'COMMENT'`.
- **Ảnh trong bình luận:** upload qua `uploadMedia` rồi gửi `{ mediaId, url, mediaType: 'IMAGE' }`, tối đa 4 ảnh. Khi sửa bình luận chỉ đổi được chữ và mention, không đổi được ảnh.
- **Mention:** gửi `mentionedUserIds`; `CommentForm` chỉ giữ id của người còn tên `@Tên` trong nội dung lúc gửi.
- **Sửa bài viết:** `mediaIds` là danh sách ảnh đầy đủ sau khi sửa, theo đúng thứ tự hiển thị; bỏ ảnh nào khỏi danh sách thì ảnh đó bị gỡ khỏi bài.
- **Tin (story):** chỉ nhận `PUBLIC` hoặc `FRIENDS`, chú thích tối đa 500 ký tự.
- **Gửi lại OTP:** mỗi email chỉ được gửi lại sau 60 giây; trong thời gian chờ backend vẫn trả `202` nhưng không gửi mã, nên nút gửi lại phải đếm ngược.
- **Bảng tin xếp hạng theo phiên:** `getFeed()` trả `sessionId`; luôn đi tiếp bằng `nextCursor` của chính phiên đó, muốn làm mới thì gọi lại không có cursor. Thứ tự và cách tính được mô tả trong [docs/FEED_RANKING.md](../docs/FEED_RANKING.md).
- **Tín hiệu xem bài:** chỉ gắn `feed` cho `PostCard` ở trang Home. `useFeedSignals` tự gửi `IMPRESSION` và `DWELL`; click thì gọi `feed.track(postId, type)`. Không gửi tín hiệu cho bài ngoài bảng tin vì backend chỉ nhận bài đã được phục vụ.
- **Phản hồi bảng tin:** ẩn, báo cáo, tạm ẩn và "Tại sao tôi thấy bài viết này?" đi qua `feedApi`. Ẩn bài của chính mình bị từ chối với `OWN_CONTENT`.
- **Upload:** kiểm tra bằng `validateImage(file)` trước, rồi `uploadMedia(file)` để lấy `mediaId`.
- **Lỗi:** dùng `getErrorMessage(error)`, hoặc so `getErrorCode(error)` với `code` backend trả về.
