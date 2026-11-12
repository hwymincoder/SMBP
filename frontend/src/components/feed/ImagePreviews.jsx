import { X } from 'lucide-react'
import { cn } from '@/lib/utils'

function ImagePreviews({ items, onRemove, className }) {
  if (items.length === 0) {
    return null
  }
  return (
    <div className={cn('grid grid-cols-3 gap-2', className)}>
      {items.map((item) => (
        <div key={item.url} className="relative aspect-square overflow-hidden rounded-lg">
          <img src={item.url} alt="" className="size-full object-cover" />
          <button type="button" aria-label="Bỏ ảnh" onClick={() => onRemove(item)} className="absolute top-1 right-1 rounded-full bg-black/70 p-1 text-white">
            <X size={14} />
          </button>
        </div>
      ))}
    </div>
  )
}

export default ImagePreviews
