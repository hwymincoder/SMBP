import { Moon, Sun } from 'lucide-react'
import useThemeStore from '@/store/themeSlice'
import { cn } from '@/lib/utils'

function ThemeToggle({ className }) {
  const resolved = useThemeStore((s) => s.resolved)
  const toggle = useThemeStore((s) => s.toggle)
  const dark = resolved === 'dark'

  return (
    <button
      type="button"
      onClick={toggle}
      aria-label={dark ? 'Chuyển sang giao diện sáng' : 'Chuyển sang giao diện tối'}
      title={dark ? 'Giao diện sáng' : 'Giao diện tối'}
      className={cn('icon-btn', className)}
    >
      {dark ? <Sun size={19} /> : <Moon size={19} />}
    </button>
  )
}

export default ThemeToggle
