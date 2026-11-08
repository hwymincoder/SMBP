import useToastStore from '@/store/toastSlice'

function Toast() {
  const message = useToastStore((s) => s.message)

  if (!message) {
    return null
  }

  return (
    <div role="status" className="fixed bottom-20 left-1/2 z-50 -translate-x-1/2 rounded-lg bg-surface-2 px-4 py-3 text-sm font-medium shadow-xl lg:bottom-6">
      {message}
    </div>
  )
}

export default Toast
