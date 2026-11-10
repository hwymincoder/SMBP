import { VISIBILITY } from '@/data/visibility'
import { cn } from '@/lib/utils'

function VisibilitySelect({ value, onChange, options = VISIBILITY, label = 'Ai xem được bài viết', disabled = false, className }) {
  return (
    <select
      value={value}
      onChange={(event) => onChange(event.target.value)}
      aria-label={label}
      disabled={disabled}
      className={cn('h-8 rounded-lg bg-surface-2 px-2 text-xs font-medium text-ink outline-none', className)}
    >
      {options.map((option) => (
        <option key={option.value} value={option.value} className="bg-surface">{option.label}</option>
      ))}
    </select>
  )
}

export default VisibilitySelect
