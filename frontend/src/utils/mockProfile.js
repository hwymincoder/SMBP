const COVERS = [883, 667, 685, 640, 865, 910, 829, 658]
const CITIES = ['Hà Nội', 'TP. Hồ Chí Minh', 'Đà Nẵng', 'Huế', 'Cần Thơ', 'Hải Phòng', 'Đà Lạt']
const SCHOOLS = ['Đại học FPT', 'Đại học Bách khoa', 'Đại học Kinh tế Quốc dân', 'Đại học Khoa học Tự nhiên']
const JOBS = ['Công ty Công nghệ SMBP', 'Studio Sáng Tạo', 'Freelancer', 'Tập đoàn Phần mềm Việt']

function hashOf(value) {
  return [...String(value ?? '')].reduce((sum, char) => (sum * 31 + char.charCodeAt(0)) >>> 0, 7)
}

const pick = (list, value, salt = 0) => list[(hashOf(value) + salt) % list.length]

export const coverOf = (userId) => `/mock/${pick(COVERS, userId)}.jpg`

export const isOnline = (userId) => hashOf(userId) % 3 !== 0

export const shareCountOf = (postId) => hashOf(postId) % 9

export const introOf = (userId) => ({
  work: pick(JOBS, userId),
  school: pick(SCHOOLS, userId, 1),
  city: pick(CITIES, userId, 2),
  hometown: pick(CITIES, userId, 5),
})
