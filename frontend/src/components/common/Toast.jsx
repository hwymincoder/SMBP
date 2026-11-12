import { Info } from 'lucide-react'
import useToastStore from '@/store/toastSlice'

function Toast() {
  const message = useToastStore((s) => s.message)

  if (!message) {
    return null
  }

  return (
    <div
      role="status"
      className="pop fixed bottom-24 left-1/2 z-50 flex max-w-[calc(100vw-32px)] -translate-x-1/2 items-center gap-3 px-4 py-3 text-sm font-medium animate-in fade-in slide-in-from-bottom-3 lg:bottom-8"
    >
      <span className="grid size-7 shrink-0 place-items-center rounded-full bg-brand-soft text-brand"><Info size={15} /></span>
      {message}
    </div>
  )
}

export default Toast
