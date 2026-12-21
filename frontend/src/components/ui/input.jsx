import { cn } from '@/lib/utils'

function Input({ className, ...props }) {
  return (
    <input
      className={cn(
        'h-11 w-full rounded-md border border-line bg-surface px-3.5 text-[15px] text-ink outline-none transition-colors placeholder:text-muted hover:border-muted/50 focus:border-brand focus:ring-1 focus:ring-brand aria-invalid:border-danger',
        className,
      )}
      {...props}
    />
  )
}

export { Input }
