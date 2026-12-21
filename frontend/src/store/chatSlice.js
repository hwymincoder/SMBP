import { create } from 'zustand'

// Trạng thái chat phía trình duyệt: cửa sổ chat đang mở, đoạn chat đã đọc, tin vừa gửi trong phiên.
// Hệ thống chưa có service nhắn tin, nên tin gửi đi chỉ tồn tại tới khi tải lại trang.
const MAX_OPEN = 3 // số cửa sổ chat mở cùng lúc; mở thêm thì cửa sổ cũ nhất thu nhỏ thành bong bóng

const useChatStore = create((set, get) => ({
  windows: [], // [{ userId, minimized }], phần tử đầu là cửa sổ mở gần nhất
  read: {}, // userId -> true khi đã mở đoạn chat
  sent: {}, // userId -> [{ id, mine, text, sentAt }]

  openChat: (userId) => {
    const others = get().windows.filter((w) => w.userId !== userId)
    let open = 0
    const rest = others.map((w) => {
      if (w.minimized) return w
      open += 1
      return open >= MAX_OPEN ? { ...w, minimized: true } : w
    })
    set((state) => ({ windows: [{ userId, minimized: false }, ...rest], read: { ...state.read, [userId]: true } }))
  },

  closeChat: (userId) => set((state) => ({ windows: state.windows.filter((w) => w.userId !== userId) })),

  minimizeChat: (userId) =>
    set((state) => ({ windows: state.windows.map((w) => (w.userId === userId ? { ...w, minimized: true } : w)) })),

  closeAll: () => set({ windows: [] }),

  markRead: (userId) => set((state) => (state.read[userId] ? state : { read: { ...state.read, [userId]: true } })),

  send: (userId, text) =>
    set((state) => ({
      sent: {
        ...state.sent,
        [userId]: [...(state.sent[userId] ?? []), { id: `local-${Date.now()}`, mine: true, text, sentAt: new Date() }],
      },
      read: { ...state.read, [userId]: true },
    })),

  reset: () => set({ windows: [], read: {}, sent: {} }),
}))

export default useChatStore
