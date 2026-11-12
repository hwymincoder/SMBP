// Hội thoại mẫu cho trang Tin nhắn. Hệ thống CHƯA có service nhắn tin: danh sách đoạn chat lấy từ bạn bè thật,
// còn nội dung tin nhắn là dữ liệu mẫu sinh theo userId (cố định giữa các lần tải trang).

const SCRIPTS = [
  [
    { from: 'them', text: 'Ê, tối nay đi cà phê không?', minutesAgo: 75 },
    { from: 'them', text: 'Quán hôm trước ở Phan Đình Phùng ấy', minutesAgo: 74 },
    { from: 'me', text: 'Đi chứ, mấy giờ?', minutesAgo: 62 },
    { from: 'them', text: '8h nhé, mình qua đón', minutesAgo: 61 },
    { from: 'me', text: '👍', minutesAgo: 60 },
  ],
  [
    { from: 'me', text: 'Slide thuyết trình xong chưa bạn?', minutesAgo: 190 },
    { from: 'them', text: 'Gần xong rồi, còn phần demo', minutesAgo: 150 },
    { from: 'them', text: 'Gửi mình file slide nhé 🙏', minutesAgo: 121 },
    { from: 'me', text: 'Ok tối mình gửi', minutesAgo: 118 },
  ],
  [
    { from: 'them', text: 'Hôm nay làm xong phần giao diện chưa?', minutesAgo: 300 },
    { from: 'me', text: 'Xong rồi nè, đang test lại với dữ liệu mẫu 😄', minutesAgo: 290 },
    { from: 'them', text: 'Nghe xịn đó, gửi mình link xem thử nha', minutesAgo: 288 },
    { from: 'me', text: 'Ok để tối mình gửi', minutesAgo: 285 },
    { from: 'them', text: 'Haha chuẩn luôn 😂', minutesAgo: 280 },
  ],
  [
    { from: 'them', text: 'Mai demo mấy giờ vậy?', minutesAgo: 1440 },
    { from: 'me', text: '9h sáng phòng 304 nha', minutesAgo: 1430 },
    { from: 'them', text: 'Ok cảm ơn nhiều nha!', minutesAgo: 1425 },
  ],
  [
    { from: 'them', text: 'Ảnh hôm trước đẹp ghê', minutesAgo: 2900 },
    { from: 'them', text: 'Bạn chụp bằng máy gì vậy?', minutesAgo: 2899 },
    { from: 'me', text: 'Điện thoại thôi á 😅', minutesAgo: 2880 },
    { from: 'them', text: 'Cuối tuần rảnh không? Đi chụp tiếp', minutesAgo: 2870 },
  ],
]

function hashOf(value) {
  return [...String(value ?? '')].reduce((sum, char) => (sum * 31 + char.charCodeAt(0)) >>> 0, 7)
}

export function sampleThread(userId) {
  const script = SCRIPTS[hashOf(userId) % SCRIPTS.length]
  return script.map((message, index) => ({
    id: `${userId}-${index}`,
    mine: message.from === 'me',
    text: message.text,
    sentAt: new Date(Date.now() - message.minutesAgo * 60_000),
  }))
}

// Đoạn chat có tin chưa đọc khi tin cuối do người kia gửi (giả lập trạng thái).
export const isUnread = (userId) => hashOf(userId) % 2 === 0

export const SHARED_MEDIA = ['/mock/685.jpg', '/mock/163.jpg', '/mock/640.jpg', '/mock/883.jpg', '/mock/667.jpg', '/mock/766.jpg']
