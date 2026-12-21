import { cn } from '@/lib/utils'

// Logo SMBP: ô tròn màu brand + nét chữ S. withText thêm chữ "SMBP" bên cạnh.
function Logo({ size = 40, withText = false, className }) {
  return (
    <span className={cn('inline-flex items-center gap-2', className)} aria-label="SMBP">
      <svg width={size} height={size} viewBox="0 0 64 64" aria-hidden="true" className="shrink-0">
        <circle cx="32" cy="32" r="32" fill="var(--brand)" />
        <path
          d="M41 21.5c-1.6-3-5-4.5-9-4.5-5.5 0-9.5 3-9.5 7.4 0 9.9 19 6.2 19 15.8 0 4.6-4.2 7.8-9.8 7.8-4.4 0-8-1.8-9.7-5"
          fill="none"
          stroke="#fff"
          strokeWidth="6"
          strokeLinecap="round"
        />
      </svg>
      {withText && (
        <span className="font-extrabold tracking-tight text-brand" style={{ fontSize: size * 0.6 }}>
          SMBP
        </span>
      )}
    </span>
  )
}

export default Logo
