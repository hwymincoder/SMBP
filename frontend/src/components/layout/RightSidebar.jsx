import { useEffect } from 'react'
import { Link } from 'react-router-dom'
import { Cake, Ellipsis, Search, Video } from 'lucide-react'
import UserAvatar from '@/components/common/UserAvatar'
import { Button } from '@/components/ui/button'
import { SPONSORED, TRENDS, UPCOMING_EVENTS } from '@/data/features'
import useFriendStore from '@/store/friendSlice'
import useProfileStore from '@/store/profileSlice'
import { comingSoon } from '@/store/toastSlice'
import { isOnline } from '@/utils/mockProfile'
import SuggestedFriends from './SuggestedFriends'

const titleClass = 'font-semibold text-muted'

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

  const birthday = profiles[friends[0]?.userId]?.displayName

  return (
    <aside className="scroll-thin sticky top-[72px] hidden max-h-[calc(100vh-88px)] w-[320px] shrink-0 flex-col gap-4 self-start overflow-y-auto xl:flex">
      {incoming.length > 0 && (
        <section className="card p-4">
          <div className="flex items-center justify-between">
            <h2 className={titleClass}>Lời mời kết bạn</h2>
            <Link to="/friends?tab=incoming" className="text-sm text-brand hover:underline">Xem tất cả</Link>
          </div>
          <ul className="mt-3 flex flex-col gap-4">
            {incoming.slice(0, 2).map((request) => {
              const profile = profiles[request.fromUserId]
              return (
                <li key={request.requestId} className="flex gap-3">
                  <Link to={`/users/${request.fromUserId}`}>
                    <UserAvatar name={profile?.displayName} src={profile?.avatarUrl} size={56} />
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

      {birthday && (
        <section className="card flex items-center gap-3 p-4">
          <Cake size={26} className="shrink-0 text-pink-400" />
          <p className="text-sm">Hôm nay là sinh nhật của <span className="font-semibold">{birthday}</span>.</p>
        </section>
      )}

      <SuggestedFriends />

      <section className="card p-4">
        <h2 className={titleClass}>Được tài trợ</h2>
        <ul className="mt-3 flex flex-col gap-3">
          {SPONSORED.map((ad) => (
            <li key={ad.site}>
              <button type="button" onClick={() => comingSoon('Quảng cáo')} className="flex w-full items-center gap-3 rounded-lg text-left hover:bg-hover">
                <img src={ad.image} alt="" className="size-[88px] rounded-lg object-cover" />
                <span className="min-w-0">
                  <span className="block font-semibold">{ad.title}</span>
                  <span className="block truncate text-xs text-muted">{ad.site}</span>
                </span>
              </button>
            </li>
          ))}
        </ul>
      </section>

      <section className="card p-4">
        <div className="flex items-center justify-between">
          <h2 className={titleClass}>Sự kiện sắp tới</h2>
          <Link to="/events" className="text-sm text-brand hover:underline">Xem tất cả</Link>
        </div>
        <ul className="mt-3 flex flex-col gap-3">
          {UPCOMING_EVENTS.map((event) => (
            <li key={event.title} className="flex items-center gap-3">
              <span className="grid size-12 shrink-0 place-items-center rounded-lg bg-surface-2 py-1 text-center leading-none">
                <span>
                  <span className="block text-[10px] font-semibold text-danger">{event.month}</span>
                  <span className="block text-lg font-bold">{event.day}</span>
                </span>
              </span>
              <span className="min-w-0">
                <span className="block truncate font-semibold">{event.title}</span>
                <span className="block truncate text-xs text-muted">{event.meta}</span>
              </span>
            </li>
          ))}
        </ul>
      </section>

      <section className="card p-4">
        <h2 className={titleClass}>Xu hướng</h2>
        <ul className="mt-2">
          {TRENDS.map((trend) => (
            <li key={trend.tag}>
              <button type="button" onClick={() => comingSoon('Xu hướng')} className="-mx-2 block w-[calc(100%+16px)] rounded-lg px-2 py-1.5 text-left hover:bg-hover">
                <span className="block font-semibold">{trend.tag}</span>
                <span className="block text-xs text-muted">{trend.meta}</span>
              </button>
            </li>
          ))}
        </ul>
      </section>

      <section className="card p-4">
        <div className="flex items-center justify-between">
          <h2 className={titleClass}>Người liên hệ</h2>
          <span className="flex gap-1 text-muted">
            <button type="button" aria-label="Phòng họp mặt" onClick={() => comingSoon('Phòng họp mặt')} className="grid size-8 place-items-center rounded-full hover:bg-hover"><Video size={16} /></button>
            <button type="button" aria-label="Tìm người liên hệ" onClick={() => comingSoon('Tìm người liên hệ')} className="grid size-8 place-items-center rounded-full hover:bg-hover"><Search size={16} /></button>
            <button type="button" aria-label="Tùy chọn" onClick={() => comingSoon('Tùy chọn người liên hệ')} className="grid size-8 place-items-center rounded-full hover:bg-hover"><Ellipsis size={16} /></button>
          </span>
        </div>
        {friends.length === 0 && <p className="mt-3 text-sm text-muted">Chưa có bạn bè.</p>}
        <ul className="mt-1 flex flex-col">
          {friends.map((friend) => {
            const profile = profiles[friend.userId]
            return (
              <li key={friend.userId}>
                <Link to="/messages" className="-mx-2 flex h-11 items-center gap-3 rounded-lg px-2 font-medium transition-colors hover:bg-hover">
                  <span className="relative">
                    <UserAvatar name={profile?.displayName} src={profile?.avatarUrl} size={32} />
                    {isOnline(friend.userId) && <span className="absolute -right-0.5 -bottom-0.5 size-2.5 rounded-full bg-online ring-2 ring-surface" />}
                  </span>
                  <span className="truncate">{profile?.displayName ?? 'Người dùng'}</span>
                </Link>
              </li>
            )
          })}
        </ul>
      </section>
    </aside>
  )
}

export default RightSidebar
