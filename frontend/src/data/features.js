export const FEATURES = {
  watch: {
    title: 'Video',
    description: 'Những video được chọn lọc dành cho bạn.',
    chips: ['Dành cho bạn', 'Trực tiếp', 'Du lịch', 'Công nghệ', 'Ẩm thực'],
    play: true,
    action: 'Xem ngay',
    items: [
      { image: '/mock/928.jpg', title: 'Một ngày ở thác Bản Giốc', meta: 'Hành trình Việt · 12 N lượt xem', badge: '12:40', tag: 'Du lịch' },
      { image: '/mock/640.jpg', title: 'Biển Phú Yên từ trên cao', meta: 'Lê Thu Hà · 8,4 N lượt xem', badge: '05:12', tag: 'Du lịch' },
      { image: '/mock/901.jpg', title: 'Cực quang và 7 ngày ở Bắc Âu', meta: 'Mai Văn Nam · 31 N lượt xem', badge: '18:03', tag: 'Du lịch' },
      { image: '/mock/370.jpg', title: 'Microservices trong 15 phút', meta: 'Dev Việt · 5,2 N lượt xem', badge: '15:00', tag: 'Công nghệ' },
      { image: '/mock/352.jpg', title: 'Sài Gòn về đêm', meta: 'Trực tiếp · 1,2 N người đang xem', badge: 'TRỰC TIẾP', tag: 'Trực tiếp' },
      { image: '/mock/163.jpg', title: 'Top quán cà phê đáng thử ở Hội An', meta: 'Ăn gì đây · 9,7 N lượt xem', badge: '08:27', tag: 'Ẩm thực' },
    ],
  },
  marketplace: {
    title: 'Marketplace',
    description: 'Mua bán đồ cũ quanh khu vực của bạn.',
    chips: ['Tất cả', 'Điện tử', 'Xe cộ', 'Nhạc cụ', 'Nhà cửa'],
    action: 'Nhắn người bán',
    items: [
      { image: '/mock/370.jpg', title: 'MacBook Air M1 like new', meta: '14.500.000 ₫', sub: 'Quận 1, TP. Hồ Chí Minh', tag: 'Điện tử' },
      { image: '/mock/145.jpg', title: 'Guitar acoustic Yamaha F310', meta: '2.300.000 ₫', sub: 'Cầu Giấy, Hà Nội', tag: 'Nhạc cụ' },
      { image: '/mock/91.jpg', title: 'Máy ảnh film Yashica 124G', meta: '4.200.000 ₫', sub: 'Hải Châu, Đà Nẵng', tag: 'Điện tử' },
      { image: '/mock/514.jpg', title: 'Land Rover Defender 2015', meta: '1.950.000.000 ₫', sub: 'Tây Hồ, Hà Nội', tag: 'Xe cộ' },
      { image: '/mock/532.jpg', title: 'Bộ bàn làm việc gỗ kèm loa', meta: '3.800.000 ₫', sub: 'Thủ Đức, TP. Hồ Chí Minh', tag: 'Nhà cửa' },
      { image: '/mock/892.jpg', title: 'Xe cổ Plymouth 1956 cần phục chế', meta: '320.000.000 ₫', sub: 'Biên Hòa, Đồng Nai', tag: 'Xe cộ' },
      { image: '/mock/766.jpg', title: 'Cà phê Arabica Cầu Đất 1kg', meta: '280.000 ₫', sub: 'Đà Lạt, Lâm Đồng', tag: 'Nhà cửa' },
      { image: '/mock/442.jpg', title: 'Bản đồ giấy Việt Nam khổ lớn', meta: '90.000 ₫', sub: 'Hoàn Kiếm, Hà Nội', tag: 'Nhà cửa' },
    ],
  },
  groups: {
    title: 'Nhóm',
    description: 'Kết nối với những người có cùng sở thích.',
    chips: ['Gợi ý', 'Du lịch', 'Công nghệ', 'Sở thích'],
    action: 'Tham gia nhóm',
    items: [
      { image: '/mock/667.jpg', title: 'Hội phượt Việt Nam', meta: '128 N thành viên', sub: '20 bài viết mỗi ngày', tag: 'Du lịch' },
      { image: '/mock/370.jpg', title: 'Lập trình viên Việt', meta: '86 N thành viên', sub: '45 bài viết mỗi ngày', tag: 'Công nghệ' },
      { image: '/mock/91.jpg', title: 'Nhiếp ảnh cho người mới', meta: '54 N thành viên', sub: '12 bài viết mỗi ngày', tag: 'Sở thích' },
      { image: '/mock/766.jpg', title: 'Cà phê và sách', meta: '23 N thành viên', sub: '8 bài viết mỗi ngày', tag: 'Sở thích' },
      { image: '/mock/640.jpg', title: 'Team mê biển', meta: '41 N thành viên', sub: '15 bài viết mỗi ngày', tag: 'Du lịch' },
      { image: '/mock/919.jpg', title: 'Chạy bộ mỗi sáng', meta: '19 N thành viên', sub: '6 bài viết mỗi ngày', tag: 'Sở thích' },
    ],
  },
  events: {
    title: 'Sự kiện',
    description: 'Khám phá các sự kiện sắp diễn ra.',
    chips: ['Tất cả', 'Âm nhạc', 'Công nghệ', 'Ngoài trời'],
    action: 'Quan tâm',
    items: [
      { image: '/mock/739.jpg', title: 'Lễ hội mùa đông Hà Nội', meta: 'T7, 15 THÁNG 11 · 18:00', sub: 'Hồ Tây · 2,1 N người quan tâm', tag: 'Ngoài trời' },
      { image: '/mock/145.jpg', title: 'Đêm nhạc acoustic Mộc', meta: 'CN, 16 THÁNG 11 · 20:00', sub: 'Quận 3 · 640 người quan tâm', tag: 'Âm nhạc' },
      { image: '/mock/370.jpg', title: 'Vietnam Backend Meetup', meta: 'T7, 22 THÁNG 11 · 09:00', sub: 'Đà Nẵng · 980 người quan tâm', tag: 'Công nghệ' },
      { image: '/mock/919.jpg', title: 'Giải chạy rừng Ba Vì 21km', meta: 'CN, 30 THÁNG 11 · 05:30', sub: 'Ba Vì · 1,4 N người quan tâm', tag: 'Ngoài trời' },
      { image: '/mock/163.jpg', title: 'Ngày hội cà phê đặc sản', meta: 'T7, 6 THÁNG 12 · 08:00', sub: 'Đà Lạt · 3,2 N người quan tâm', tag: 'Ngoài trời' },
      { image: '/mock/352.jpg', title: 'Countdown 2027', meta: 'T5, 31 THÁNG 12 · 21:00', sub: 'Phố đi bộ Nguyễn Huệ · 12 N người quan tâm', tag: 'Âm nhạc' },
    ],
  },
  memories: {
    title: 'Kỷ niệm',
    description: 'Nhìn lại những khoảnh khắc đáng nhớ của bạn.',
    chips: ['Vào ngày này', 'Tháng này', 'Năm trước'],
    action: 'Chia sẻ lại',
    items: [
      { image: '/mock/883.jpg', title: '1 năm trước hôm nay', meta: 'Chuyến đi hồ trên núi', tag: 'Vào ngày này' },
      { image: '/mock/685.jpg', title: '2 năm trước hôm nay', meta: 'Biển mây Tà Xùa', tag: 'Vào ngày này' },
      { image: '/mock/199.jpg', title: 'Tháng 11 năm ngoái', meta: 'Kỳ nghỉ ở Phú Quốc', tag: 'Tháng này' },
      { image: '/mock/838.jpg', title: 'Tháng 11, 3 năm trước', meta: 'Một buổi chiều cùng gia đình', tag: 'Tháng này' },
      { image: '/mock/829.jpg', title: 'Năm 2025', meta: 'Chuyến đi xa nhất từ trước đến nay', tag: 'Năm trước' },
      { image: '/mock/469.jpg', title: 'Năm 2025', meta: 'Chèo thuyền trên hồ', tag: 'Năm trước' },
    ],
  },
  saved: {
    title: 'Đã lưu',
    description: 'Mọi thứ bạn đã lưu để xem lại sau.',
    chips: ['Tất cả', 'Bài viết', 'Video', 'Địa điểm'],
    action: 'Xem lại',
    items: [
      { image: '/mock/163.jpg', title: 'Quán cà phê trong hẻm', meta: 'Bài viết của Trần Minh Anh', tag: 'Bài viết' },
      { image: '/mock/667.jpg', title: 'Cung đường đẹp nhất miền Bắc', meta: 'Bài viết của Phạm Quốc Bảo', tag: 'Bài viết' },
      { image: '/mock/370.jpg', title: 'Microservices trong 15 phút', meta: 'Video của Dev Việt', tag: 'Video' },
      { image: '/mock/397.jpg', title: 'Làng chài ven biển', meta: 'Địa điểm · Hội An', tag: 'Địa điểm' },
      { image: '/mock/910.jpg', title: 'Đèo Ô Quy Hồ', meta: 'Địa điểm · Lào Cai', tag: 'Địa điểm' },
      { image: '/mock/928.jpg', title: 'Một ngày ở thác Bản Giốc', meta: 'Video của Hành trình Việt', tag: 'Video' },
    ],
  },
  pages: {
    title: 'Trang',
    description: 'Theo dõi các thương hiệu và cộng đồng bạn yêu thích.',
    chips: ['Gợi ý', 'Du lịch', 'Công nghệ', 'Giải trí'],
    action: 'Theo dõi',
    items: [
      { image: '/mock/829.jpg', title: 'Việt Nam Tươi Đẹp', meta: '1,2 Tr người theo dõi', tag: 'Du lịch' },
      { image: '/mock/532.jpg', title: 'Góc Lập Trình', meta: '340 N người theo dõi', tag: 'Công nghệ' },
      { image: '/mock/145.jpg', title: 'Nhạc Mộc Mỗi Ngày', meta: '210 N người theo dõi', tag: 'Giải trí' },
      { image: '/mock/901.jpg', title: 'Đi Để Trở Về', meta: '560 N người theo dõi', tag: 'Du lịch' },
      { image: '/mock/757.jpg', title: 'Xe Cổ Việt', meta: '88 N người theo dõi', tag: 'Giải trí' },
      { image: '/mock/370.jpg', title: 'Tech Daily', meta: '730 N người theo dõi', tag: 'Công nghệ' },
    ],
  },
}

export const TRENDS = [
  { tag: '#MSS301', meta: '2,4 N bài viết' },
  { tag: '#DuLichCuoiNam', meta: '18 N bài viết' },
  { tag: '#CaPheSang', meta: '9,1 N bài viết' },
  { tag: '#MicroservicesVN', meta: '1,3 N bài viết' },
]

export const SPONSORED = [
  { image: '/mock/766.jpg', title: 'Cà phê Cầu Đất giảm 20%', site: 'caphecaudat.vn' },
  { image: '/mock/667.jpg', title: 'Tour Hà Giang 3N2Đ', site: 'hagiangloop.vn' },
]

export const UPCOMING_EVENTS = [
  { day: '15', month: 'TH11', title: 'Lễ hội mùa đông Hà Nội', meta: 'Hồ Tây · 18:00' },
  { day: '22', month: 'TH11', title: 'Vietnam Backend Meetup', meta: 'Đà Nẵng · 09:00' },
]

export const SAMPLE_MESSAGES = [
  'Tối nay đi cà phê không?',
  'Gửi mình file slide nhé 🙏',
  'Haha chuẩn luôn 😂',
  'Mai demo mấy giờ vậy?',
  'Ok để mình xem lại',
  'Ảnh hôm trước đẹp ghê',
  'Cuối tuần rảnh không?',
  'Đã gửi rồi nha',
  'Cảm ơn nhiều nha!',
]
