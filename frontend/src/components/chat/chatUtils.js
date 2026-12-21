import { isOnline } from '@/utils/mockProfile'

export const roundIcon =
  'grid size-9 shrink-0 place-items-center rounded-full text-brand transition-colors outline-none hover:bg-hover focus-visible:ring-2 focus-visible:ring-brand'

export const statusText = (userId) => (isOnline(userId) ? 'Đang hoạt động' : 'Hoạt động 2 giờ trước')

// Dưới md (điện thoại) không có cửa sổ chat nổi: mở thẳng trang Tin nhắn.
export const isSmallScreen = () => window.matchMedia('(max-width: 767px)').matches
