import { Link } from 'react-router-dom'
import UserAvatar from '@/components/common/UserAvatar'

function PersonRow({ userId, profile, subtitle, children }) {
  return (
    <li className="flex items-center gap-3 px-4 py-3 transition-colors hover:bg-hover">
      <Link to={`/users/${userId}`}><UserAvatar name={profile?.displayName} src={profile?.avatarUrl} size={56} /></Link>
      <div className="min-w-0 flex-1">
        <Link to={`/users/${userId}`} className="block truncate font-semibold hover:underline">
          {profile?.displayName ?? 'Người dùng'}
        </Link>
        {subtitle && <p className="truncate text-sm text-muted">{subtitle}</p>}
      </div>
      <div className="shrink-0">{children}</div>
    </li>
  )
}

export default PersonRow
