import { Globe, Lock, Users } from 'lucide-react'

export const VISIBILITY = [
  { value: 'PUBLIC', label: 'Công khai', icon: Globe },
  { value: 'FRIENDS', label: 'Bạn bè', icon: Users },
  { value: 'PRIVATE', label: 'Chỉ mình tôi', icon: Lock },
]

export const STORY_VISIBILITY = VISIBILITY.filter((option) => option.value !== 'PRIVATE')

export const visibilityOf = (value) => VISIBILITY.find((option) => option.value === value) ?? VISIBILITY[0]
