import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import * as userApi from '@/api/userApi'
import UserAvatar from '@/components/common/UserAvatar'
import RelationshipActions from '@/components/users/RelationshipActions'
import useRelationships from '@/hooks/useRelationships'
import SectionTitle from '@/components/common/SectionTitle'

const LIMIT = 30
const VIETNAMESE_LETTER = /[^ -~]/

// Bỏ các tài khoản do test E2E sinh ra (tên không dấu, không có tiểu sử) khỏi gợi ý.
const isRealLooking = (user) => user.bio && VIETNAMESE_LETTER.test(user.displayName)

function useSuggestions() {
  const [users, setUsers] = useState([])

  useEffect(() => {
    let active = true
    userApi.searchUsers({ q: 'a', limit: LIMIT })
      .then(({ data }) => active && setUsers(data.items.filter(isRealLooking)))
      .catch(() => {})
    return () => {
      active = false
    }
  }, [])

  return users
}

function SuggestedFriends({ max = 3 }) {
  const users = useSuggestions()
  const { relationships, reload } = useRelationships(users.map((user) => user.id))
  const visible = users.filter((user) => relationships[user.id]?.status === 'NONE').slice(0, max)

  if (visible.length === 0) {
    return null
  }

  return (
    <section className="card p-4">
      <SectionTitle action={<Link to="/users/search" className="rounded-lg px-2 py-1 text-sm font-semibold text-brand transition-colors hover:bg-brand-soft">Tìm thêm</Link>}>
        Có thể bạn biết
      </SectionTitle>
      <ul className="mt-3 flex flex-col gap-4">
        {visible.map((user) => (
          <li key={user.id} className="flex gap-3">
            <Link to={`/users/${user.id}`}><UserAvatar name={user.displayName} src={user.avatarUrl} size={48} /></Link>
            <div className="min-w-0 flex-1">
              <Link to={`/users/${user.id}`} className="block truncate font-semibold hover:underline">{user.displayName}</Link>
              <p className="line-clamp-1 text-xs text-muted">{user.bio}</p>
              <div className="mt-2 flex">
                <RelationshipActions userId={user.id} relationship={relationships[user.id]} onChanged={reload} size="sm" />
              </div>
            </div>
          </li>
        ))}
      </ul>
    </section>
  )
}

export default SuggestedFriends
