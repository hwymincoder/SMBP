import { useEffect, useMemo } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { Search } from 'lucide-react'
import SuggestedFriends from '@/components/layout/SuggestedFriends'
import StatusMessage from '@/components/common/StatusMessage'
import Tabs from '@/components/common/Tabs'
import PersonRow from '@/components/users/PersonRow'
import RelationshipActions from '@/components/users/RelationshipActions'
import { Button } from '@/components/ui/button'
import useRelationships from '@/hooks/useRelationships'
import useFriendStore from '@/store/friendSlice'
import useProfileStore from '@/store/profileSlice'
import { formatDateTime } from '@/utils/formatDate'

const TAB_VALUES = ['friends', 'incoming', 'outgoing', 'blocked']
const EMPTY_TEXT = {
  friends: 'Bạn chưa có bạn bè nào.',
  incoming: 'Không có lời mời nào.',
  outgoing: 'Bạn chưa gửi lời mời nào.',
  blocked: 'Bạn chưa chặn ai.',
}

function Friends() {
  const [params, setParams] = useSearchParams()
  const tab = TAB_VALUES.includes(params.get('tab')) ? params.get('tab') : 'friends'
  const friends = useFriendStore((s) => s.friends)
  const friendsCursor = useFriendStore((s) => s.friendsCursor)
  const incoming = useFriendStore((s) => s.incoming)
  const outgoing = useFriendStore((s) => s.outgoing)
  const blocked = useFriendStore((s) => s.blocked)
  const fetchFriends = useFriendStore((s) => s.fetchFriends)
  const fetchMoreFriends = useFriendStore((s) => s.fetchMoreFriends)
  const fetchRequests = useFriendStore((s) => s.fetchRequests)
  const fetchBlocked = useFriendStore((s) => s.fetchBlocked)
  const profiles = useProfileStore((s) => s.profiles)
  const ensureProfiles = useProfileStore((s) => s.ensureProfiles)

  useEffect(() => {
    fetchFriends().catch(() => {})
    fetchRequests().catch(() => {})
    fetchBlocked().catch(() => {})
  }, [fetchFriends, fetchRequests, fetchBlocked])

  const rows = useMemo(() => {
    if (tab === 'incoming') {
      return incoming.map((request) => ({ userId: request.fromUserId, subtitle: formatDateTime(request.createdAt) }))
    }
    if (tab === 'outgoing') {
      return outgoing.map((request) => ({ userId: request.toUserId, subtitle: formatDateTime(request.createdAt) }))
    }
    if (tab === 'blocked') {
      return blocked.map((block) => ({ userId: block.userId, subtitle: `Đã chặn ${formatDateTime(block.blockedAt)}` }))
    }
    return friends.map((friend) => ({ userId: friend.userId, subtitle: `Bạn bè từ ${formatDateTime(friend.friendsSince)}` }))
  }, [tab, friends, incoming, outgoing, blocked])

  const userIds = useMemo(() => rows.map((row) => row.userId), [rows])
  const { relationships, reload } = useRelationships(userIds)

  useEffect(() => {
    ensureProfiles(userIds)
  }, [userIds, ensureProfiles])

  const refresh = () => {
    reload()
    fetchRequests().catch(() => {})
    fetchBlocked().catch(() => {})
  }

  const tabs = [
    { value: 'friends', label: 'Bạn bè', count: friends.length },
    { value: 'incoming', label: 'Lời mời', count: incoming.length },
    { value: 'outgoing', label: 'Đã gửi', count: outgoing.length },
    { value: 'blocked', label: 'Đã chặn', count: blocked.length },
  ]

  return (
    <div className="mx-auto w-full max-w-[860px] px-4 pt-6 pb-24">
      <div className="mb-4 flex items-center justify-between gap-3">
        <h1 className="text-2xl font-bold">Bạn bè</h1>
        <Link to="/users/search" className="flex h-10 items-center gap-2 rounded-full bg-white/10 px-4 text-sm font-semibold hover:bg-white/15">
          <Search size={15} /> Tìm người
        </Link>
      </div>

      <section className="card">
        <Tabs tabs={tabs} active={tab} onChange={(value) => setParams(value === 'friends' ? {} : { tab: value })} />
        <StatusMessage empty={rows.length === 0 && EMPTY_TEXT[tab]} />
        {rows.length > 0 && (
          <ul className="divide-y divide-line">
            {rows.map((row) => (
              <PersonRow key={row.userId} userId={row.userId} profile={profiles[row.userId]} subtitle={row.subtitle}>
                <RelationshipActions userId={row.userId} relationship={relationships[row.userId]} onChanged={refresh} size="sm" />
              </PersonRow>
            ))}
          </ul>
        )}
        {tab === 'friends' && friendsCursor && (
          <div className="p-4 text-center">
            <Button variant="secondary" onClick={() => fetchMoreFriends().catch(() => {})}>Xem thêm</Button>
          </div>
        )}
      </section>

      <div className="mt-4"><SuggestedFriends max={6} /></div>
    </div>
  )
}

export default Friends
