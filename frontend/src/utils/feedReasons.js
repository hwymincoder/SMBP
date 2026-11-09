export function reasonText(reason, authorName) {
  const author = authorName ?? 'người này'
  switch (reason.code) {
    case 'OWN_POST':
      return 'Đây là bài viết của bạn.'
    case 'NEW_ACTIVITY':
      return 'Bài viết có hoạt động mới từ bạn bè kể từ lần bạn xem.'
    case 'FRIENDS_ENGAGED':
      return `${reason.count} người bạn của bạn đã tương tác với bài viết này.`
    case 'CLOSE_FRIEND':
      return `Bạn thường tương tác với ${author}.`
    case 'MUTUAL_FRIENDS':
      return `Bạn và ${author} có ${reason.count} bạn chung.`
    case 'FORMAT_PREFERENCE':
      return 'Bạn hay tương tác với bài viết có ảnh.'
    case 'TRENDING':
      return 'Bài viết đang được nhiều người quan tâm.'
    case 'POPULAR':
      return `Bài viết đã có ${reason.count} lượt tương tác.`
    case 'RECENT':
      return `${author} vừa đăng bài viết này.`
    case 'FRIEND_POST':
      return `Bạn và ${author} là bạn bè.`
    case 'SUGGESTED':
      return 'Đây là bài viết công khai từ người bạn chưa kết nối.'
    default:
      return null
  }
}

export const FEATURE_LABELS = {
  AFFINITY: 'Mức độ bạn tương tác với người đăng',
  RECIPROCITY: 'Người đăng tương tác với bạn',
  FRIEND: 'Hai bạn là bạn bè',
  MUTUAL_FRIENDS: 'Số bạn chung',
  SELF: 'Bài viết của bạn',
  RECENCY: 'Độ mới của bài viết',
  REACTIONS: 'Lượt bày tỏ cảm xúc',
  COMMENTS: 'Lượt bình luận',
  VELOCITY: 'Tốc độ nhận tương tác',
  FRIENDS_ENGAGED: 'Bạn bè đã tương tác',
  HAS_MEDIA: 'Bài viết có ảnh',
  CONTENT_LENGTH: 'Độ dài nội dung',
  FORMAT_AFFINITY: 'Bạn thích định dạng này',
  NEGATIVE: 'Bạn từng ẩn bài của người này',
  FATIGUE: 'Bạn thường lướt qua bài của người này',
  HIDE_RATE: 'Nhiều người đã ẩn hoặc báo cáo',
  SEEN: 'Bạn đã xem bài viết này',
  BUMPED: 'Có hoạt động mới',
  BAIT: 'Nội dung kêu gọi tương tác',
  BACKFILL_PRIOR: 'Điểm khi mới kết bạn',
  SUGGESTED: 'Bài viết gợi ý',
}

export const HEAD_LABELS = {
  REACT: 'Bày tỏ cảm xúc',
  COMMENT: 'Bình luận',
  DWELL: 'Dừng lại xem',
  HIDE: 'Ẩn bài viết',
}

export function socialContextText(context, profiles) {
  if (!context || context.total <= 0) {
    return null
  }
  const first = profiles[context.userIds?.[0]]?.displayName ?? 'Một người bạn'
  const others = context.total - 1
  const verb = context.type === 'FRIENDS_COMMENTED' ? 'đã bình luận' : 'đã bày tỏ cảm xúc'
  return others > 0 ? `${first} và ${others} người bạn khác ${verb}` : `${first} ${verb}`
}
