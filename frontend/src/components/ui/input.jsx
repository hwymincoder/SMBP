import { cn } from '@/lib/utils'

function Input({ className, ...props }) {
  return (
    <input
      className={cn(
        'h-10 w-full rounded-[5px] border border-white/10 bg-white/5 px-3 text-sm text-white outline-none placeholder:text-white/35 focus:border-brand',
        className,
      )}
      {...props}
    />
  )
}

export { Input }
