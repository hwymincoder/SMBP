import { cn } from '@/lib/utils'

function UserAvatar({ name, src, size = 40, className }) {
  const style = { width: size, height: size }

  if (src) {
    return <img src={src} alt={name ?? ''} style={style} className={cn('shrink-0 rounded-full object-cover', className)} />
  }

  return (
    <span
      style={{ ...style, fontSize: size * 0.4 }}
      className={cn('grid shrink-0 place-items-center rounded-full bg-white/10 font-semibold text-ink', className)}
    >
      {name?.charAt(0)?.toUpperCase() ?? '?'}
    </span>
  )
}

export default UserAvatar
