import { create } from 'zustand'

// Giao diện sáng/tối. "system" đi theo cài đặt của máy. Lựa chọn lưu ở localStorage;
// index.html đọc lại trước khi React chạy để trang không bị nháy màu khi tải.
const KEY = 'smbp-theme'
const media = window.matchMedia('(prefers-color-scheme: dark)')

function readPreference() {
  try {
    const saved = localStorage.getItem(KEY)
    return saved === 'light' || saved === 'dark' ? saved : 'system'
  } catch {
    return 'system'
  }
}

function resolve(preference) {
  return preference === 'system' ? (media.matches ? 'dark' : 'light') : preference
}

function apply(preference) {
  document.documentElement.dataset.theme = resolve(preference)
}

const useThemeStore = create((set, get) => ({
  preference: readPreference(),
  resolved: resolve(readPreference()),

  setPreference: (preference) => {
    try {
      if (preference === 'system') localStorage.removeItem(KEY)
      else localStorage.setItem(KEY, preference)
    } catch {
      // Trình duyệt chặn storage: vẫn đổi theme cho phiên hiện tại.
    }
    apply(preference)
    set({ preference, resolved: resolve(preference) })
  },

  toggle: () => get().setPreference(get().resolved === 'dark' ? 'light' : 'dark'),
}))

apply(useThemeStore.getState().preference)
media.addEventListener('change', () => {
  const { preference } = useThemeStore.getState()
  if (preference === 'system') {
    apply('system')
    useThemeStore.setState({ resolved: resolve('system') })
  }
})

export default useThemeStore
