import { useEffect } from 'react'
import { Link } from 'react-router-dom'
import { Hash, MessageCircle } from 'lucide-react'
import SectionTitle from '@/components/common/SectionTitle'
import UserAvatar from '@/components/common/UserAvatar'
import { Button } from '@/components/ui/button'
import { TRENDS } from '@/data/features'
import useFriendStore from '@/store/friendSlice'
import useProfileStore from '@/store/profileSlice'
import { comingSoon } from '@/store/toastSlice'
import SuggestedFriends from './SuggestedFriends'

const seeAll = 'rounded-lg px-2 py-1 text-sm font-semibold text-brand transition-colors hover:bg-brand-soft'

function RightSidebar() {
  const friends = useFriendStore((s) => s.friends)
  const incoming = useFriendStore((s) => s.incoming)
  const fetchFriends = useFriendStore((s) => s.fetchFriends)
  const fetchRequests = useFriendStore((s) => s.fetchRequests)
  const accept = useFriendStore((s) => s.accept)
  const decline = useFriendStore((s) => s.decline)
  const profiles = useProfileStore((s) => s.profiles)
  const ensureProfiles = useProfileStore((s) => s.ensureProfiles)

  useEffect(() => {
    fetchFriends().catch(() => {})
    fetchRequests().catch(() => {})
  }, [fetchFriends, fetchRequests])

  useEffect(() => {
    ensureProfiles([...friends.map((f) => f.userId), ...incoming.map((r) => r.fromUserId)])
  }, [friends, incoming, ensureProfiles])

  return (
    <aside className="scroll-thin sticky top-[88px] hidden max-h-[calc(100vh-104px)] w-[320px] shrink-0 flex-col gap-4 self-start overflow-y-auto pb-2 xl:flex">
      {incoming.length > 0 && (
        <section className="card p-4">
          <SectionTitle action={<Link to="/friends?tab=incoming" className={seeAll}>Xem tất cả</Link>}>
            Lời mời kết bạn <span className="ml-1 rounded-full bg-danger px-1.5 py-0.5 align-middle text-[11px] font-bold text-white">{incoming.length}</span>
          </SectionTitle>
          <ul className="mt-3 flex flex-col gap-4">
            {incoming.slice(0, 2).map((request) => {
              const profile = profiles[request.fromUserId]
              return (
                <li key={request.requestId} className="flex gap-3">
                  <Link to={`/users/${request.fromUserId}`}>
                    <UserAvatar name={profile?.displayName} src={profile?.avatarUrl} size={48} />
                  </Link>
                  <div className="min-w-0 flex-1">
                    <Link to={`/users/${request.fromUserId}`} className="block truncate font-semibold hover:underline">
                      {profile?.displayName ?? 'Người dùng'}
                    </Link>
                    <div className="mt-2 grid grid-cols-2 gap-2">
                      <Button size="sm" onClick={() => accept(request.requestId).catch(() => {})}>Chấp nhận</Button>
                      <Button size="sm" variant="secondary" onClick={() => decline(request.requestId).catch(() => {})}>Xóa</Button>
                    </div>
                  </div>
                </li>
              )
            })}
          </ul>
        </section>
      )}

      <SuggestedFriends />

      <section className="card p-4">
        <SectionTitle action={<Link to="/friends" className={seeAll}>Tất cả</Link>}>Bạn bè</SectionTitle>
        {friends.length === 0 && (
          <p className="mt-3 rounded-lg bg-surface-2 px-3 py-4 text-center text-sm text-muted">
            Chưa có bạn bè. <Link to="/users/search" className="font-semibold text-brand hover:underline">Tìm bạn ngay</Link>
          </p>
        )}
        <ul className="mt-2 flex flex-col">
          {friends.slice(0, 8).map((friend) => {
            const profile = profiles[friend.userId]
            return (
              <li key={friend.userId} className="group -mx-2 flex items-center rounded-lg pr-1 transition-colors hover:bg-hover">
                <Link to={`/users/${friend.userId}`} className="flex h-12 min-w-0 flex-1 items-center gap-3 px-2 font-medium">
                  <UserAvatar name={profile?.displayName} src={profile?.avatarUrl} size={36} />
                  <span className="truncate">{profile?.displayName ?? 'Người dùng'}</span>
                </Link>
                <Link
                  to="/messages"
                  aria-label={`Nhắn tin cho ${profile?.displayName ?? 'bạn bè'}`}
                  className="grid size-8 place-items-center rounded-lg text-muted opacity-0 transition-opacity group-hover:opacity-100 hover:bg-soft hover:text-ink focus-visible:opacity-100"
                >
                  <MessageCircle size={16} />
                </Link>
              </li>
            )
          })}
        </ul>
      </section>

      <section className="card p-4">
        <SectionTitle>Chủ đề nổi bật</SectionTitle>
        <ul className="mt-2 flex flex-col">
          {TRENDS.map((trend) => (
            <li key={trend.tag}>
              <button
                type="button"
                onClick={() => comingSoon('Chủ đề nổi bật')}
                className="-mx-2 flex w-[calc(100%+16px)] items-center gap-3 rounded-lg px-2 py-2 text-left transition-colors hover:bg-hover"
              >
                <span className="grid size-9 shrink-0 place-items-center rounded-lg bg-brand-soft text-brand"><Hash size={16} /></span>
                <span className="min-w-0">
                  <span className="block truncate text-sm font-semibold">{trend.tag.replace(/^#/, '')}</span>
                  <span className="block truncate text-xs text-muted">{trend.meta}</span>
                </span>
              </button>
            </li>
          ))}
        </ul>
      </section>

      <p className="px-2 text-xs leading-5 text-muted">Quyền riêng tư · Điều khoản · Cookie · SMBP © 2026</p>
    </aside>
  )
}

export default RightSidebar
