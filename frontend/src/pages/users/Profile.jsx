import { useEffect, useRef, useState } from 'react'
import { Link, Navigate, useParams } from 'react-router-dom'
import { Briefcase, Camera, Ellipsis, GraduationCap, House, MapPin, Pencil, Plus } from 'lucide-react'
import * as friendApi from '@/api/friendApi'
import * as userApi from '@/api/userApi'
import StatusMessage from '@/components/common/StatusMessage'
import UserAvatar from '@/components/common/UserAvatar'
import PostCard from '@/components/feed/PostCard'
import PostComposer from '@/components/feed/PostComposer'
import EditProfileDialog from '@/components/users/EditProfileDialog'
import RelationshipActions from '@/components/users/RelationshipActions'
import { Button } from '@/components/ui/button'
import useLoadOnScroll from '@/hooks/useLoadOnScroll'
import useRelationships from '@/hooks/useRelationships'
import useUserPosts from '@/hooks/useUserPosts'
import useAuthStore from '@/store/authSlice'
import useProfileStore from '@/store/profileSlice'
import { comingSoon } from '@/store/toastSlice'
import { getErrorCode, getErrorMessage } from '@/utils/apiError'
import { normalizeFeedItem } from '@/utils/feed'
import { validateImage } from '@/utils/media'
import { coverOf, introOf } from '@/utils/mockProfile'
import { cn } from '@/lib/utils'

const FRIEND_PREVIEW = 9

const TABS = [
  { value: 'posts', label: 'Bài viết' },
  { value: 'about', label: 'Giới thiệu' },
  { value: 'friends', label: 'Bạn bè' },
  { value: 'photos', label: 'Ảnh' },
  { value: 'videos', label: 'Video' },
  { value: 'checkins', label: 'Check-in' },
]

function useFriendPreview(userId) {
  const ensureProfiles = useProfileStore((s) => s.ensureProfiles)
  const [friends, setFriends] = useState([])
  const [hasMore, setHasMore] = useState(false)

  useEffect(() => {
    let active = true
    friendApi.getFriends({ userId, limit: FRIEND_PREVIEW })
      .then(({ data }) => {
        if (active) {
          setFriends(data.items)
          setHasMore(Boolean(data.nextCursor))
          ensureProfiles(data.items.map((friend) => friend.userId))
        }
      })
      .catch(() => {})
    return () => {
      active = false
    }
  }, [userId, ensureProfiles])

  return { friends, hasMore }
}

function FriendsCard({ friends, onShowAll }) {
  const profiles = useProfileStore((s) => s.profiles)

  return (
    <section className="card p-4">
      <div className="flex items-center justify-between">
        <h2 className="text-lg font-bold">Bạn bè</h2>
        <button type="button" onClick={onShowAll} className="text-sm text-brand hover:underline">Xem tất cả</button>
      </div>
      {friends.length === 0 && <p className="mt-3 text-sm text-muted">Chưa có bạn bè để hiển thị.</p>}
      <ul className="mt-3 grid grid-cols-3 gap-3">
        {friends.map((friend) => {
          const profile = profiles[friend.userId]
          return (
            <li key={friend.userId}>
              <Link to={`/users/${friend.userId}`} className="block hover:underline">
                {profile?.avatarUrl
                  ? <img src={profile.avatarUrl} alt="" className="aspect-square w-full rounded-lg object-cover" />
                  : <span className="grid aspect-square place-items-center rounded-lg bg-surface-2 text-2xl font-semibold">{profile?.displayName?.charAt(0)}</span>}
                <span className="mt-1 line-clamp-2 text-xs font-semibold">{profile?.displayName ?? 'Người dùng'}</span>
              </Link>
            </li>
          )
        })}
      </ul>
    </section>
  )
}

function IntroCard({ userId, bio, createdAt, isOwn }) {
  const intro = introOf(userId)
  const rows = [
    { icon: Briefcase, text: `Làm việc tại ${intro.work}` },
    { icon: GraduationCap, text: `Học tại ${intro.school}` },
    { icon: House, text: `Sống tại ${intro.city}` },
    { icon: MapPin, text: `Đến từ ${intro.hometown}` },
  ]

  return (
    <section className="card p-4">
      <h2 className="text-lg font-bold">Giới thiệu</h2>
      {bio && <p className="mt-2 text-center break-words whitespace-pre-wrap">{bio}</p>}
      <ul className="mt-3 flex flex-col gap-3">
        {rows.map(({ icon: Icon, text }) => (
          <li key={text} className="flex items-center gap-3"><Icon size={20} className="shrink-0 text-muted" /> {text}</li>
        ))}
      </ul>
      {createdAt && <p className="mt-3 text-sm text-muted">Tham gia từ tháng {new Date(createdAt).getMonth() + 1} năm {new Date(createdAt).getFullYear()}</p>}
      {isOwn && <Button variant="secondary" className="mt-3 w-full" onClick={() => comingSoon('Chỉnh sửa chi tiết')}>Chỉnh sửa chi tiết</Button>}
    </section>
  )
}

function PhotosCard({ photos, onShowAll }) {
  return (
    <section className="card p-4">
      <div className="flex items-center justify-between">
        <h2 className="text-lg font-bold">Ảnh</h2>
        <button type="button" onClick={onShowAll} className="text-sm text-brand hover:underline">Xem tất cả ảnh</button>
      </div>
      {photos.length === 0 && <p className="mt-3 text-sm text-muted">Chưa có ảnh nào.</p>}
      <div className="mt-3 grid grid-cols-3 gap-1 overflow-hidden rounded-lg">
        {photos.slice(0, 9).map((photo) => (
          <img key={photo.mediaId} src={photo.url} alt="" loading="lazy" className="aspect-square w-full object-cover" />
        ))}
      </div>
    </section>
  )
}

function ProfileView({ userId, isOwn }) {
  const me = useAuthStore((s) => s.user)
  const uploadAvatar = useAuthStore((s) => s.uploadAvatar)
  const put = useProfileStore((s) => s.put)
  const [other, setOther] = useState(null)
  const [loading, setLoading] = useState(!isOwn)
  const [loadError, setLoadError] = useState(null)
  const [editing, setEditing] = useState(false)
  const [avatarError, setAvatarError] = useState(null)
  const [uploading, setUploading] = useState(false)
  const [tab, setTab] = useState('posts')
  const fileInput = useRef(null)
  const posts = useUserPosts(userId)
  const { friends, hasMore } = useFriendPreview(userId)
  const sentinel = useLoadOnScroll(posts.hasMore, posts.loadMore)
  const relationshipIds = isOwn ? [] : [userId]
  const { relationships, reload } = useRelationships(relationshipIds)

  useEffect(() => {
    if (isOwn) {
      return undefined
    }
    let active = true
    userApi.getUser(userId)
      .then(({ data }) => active && setOther(data))
      .catch((error) => {
        if (active) {
          setLoadError(getErrorCode(error) === 'USER_NOT_FOUND' ? 'Không tìm thấy người dùng này.' : getErrorMessage(error))
        }
      })
      .finally(() => active && setLoading(false))
    return () => {
      active = false
    }
  }, [userId, isOwn])

  const profile = isOwn ? me : other
  const photos = posts.items.flatMap((post) => post.media)

  const changeAvatar = async (event) => {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (!file) {
      return
    }
    const invalid = validateImage(file)
    if (invalid) {
      setAvatarError(invalid)
      return
    }
    setAvatarError(null)
    setUploading(true)
    try {
      put(await uploadAvatar(file))
    } catch (error) {
      setAvatarError(getErrorMessage(error))
    } finally {
      setUploading(false)
    }
  }

  const addPost = (post) => {
    posts.prepend(normalizeFeedItem({
      ...post,
      author: { id: me?.id, displayName: me?.displayName, avatarUrl: me?.avatarUrl },
    }))
  }

  if (loading || loadError || !profile) {
    return <div className="px-4 pt-[37px]"><StatusMessage loading={loading || (!loadError && !profile)} error={loadError} /></div>
  }

  return (
    <div className="pb-24">
      <section className="bg-surface shadow-sm">
        <div className="mx-auto max-w-[1020px]">
          <div className="relative h-[200px] overflow-hidden rounded-b-xl sm:h-[340px]">
            <img src={coverOf(userId)} alt="" className="size-full object-cover" />
            {isOwn && (
              <Button variant="secondary" size="sm" className="absolute right-4 bottom-4 bg-black/55 text-white hover:bg-black/70" onClick={() => comingSoon('Đổi ảnh bìa')}>
                <Camera size={15} /> Chỉnh sửa ảnh bìa
              </Button>
            )}
          </div>

          <div className="flex flex-col gap-4 px-4 pb-4 sm:flex-row sm:items-end sm:justify-between sm:px-8">
            <div className="flex min-w-0 flex-col items-center gap-3 sm:flex-row sm:items-end">
              <div className="relative -mt-[84px] w-fit shrink-0">
                <UserAvatar name={profile.displayName} src={profile.avatarUrl} size={168} className="bg-surface-2 ring-4 ring-surface" />
                {isOwn && (
                  <>
                    <button
                      type="button"
                      aria-label="Đổi ảnh đại diện"
                      disabled={uploading}
                      onClick={() => fileInput.current?.click()}
                      className="absolute right-2 bottom-2 grid size-9 place-items-center rounded-full bg-surface-2 text-ink ring-2 ring-surface transition-colors hover:bg-hover"
                    >
                      <Camera size={16} />
                    </button>
                    <input ref={fileInput} type="file" accept="image/jpeg,image/png,image/webp" className="hidden" onChange={changeAvatar} aria-label="Chọn ảnh đại diện" />
                  </>
                )}
              </div>
              <div className="min-w-0 pb-2 text-center sm:text-left">
                <h1 className="truncate text-3xl font-bold">{profile.displayName}</h1>
                <p className="mt-1 font-semibold text-muted">{friends.length}{hasMore && '+'} bạn bè</p>
                {avatarError && <p role="alert" className="mt-1 text-xs text-danger">{avatarError}</p>}
              </div>
            </div>
            <div className="flex shrink-0 justify-center gap-2 pb-2">
              {isOwn ? (
                <>
                  <Button onClick={() => comingSoon('Thêm vào tin')}><Plus size={16} /> Thêm vào tin</Button>
                  <Button variant="secondary" onClick={() => setEditing(true)}><Pencil size={15} /> Chỉnh sửa trang cá nhân</Button>
                </>
              ) : (
                <RelationshipActions userId={userId} relationship={relationships[userId]} onChanged={reload} />
              )}
            </div>
          </div>

          <div className="mx-4 flex items-center justify-between border-t border-line sm:mx-8">
            <div role="tablist" className="flex overflow-x-auto">
              {TABS.map(({ value, label }) => (
                <button
                  key={value}
                  type="button"
                  role="tab"
                  aria-selected={tab === value}
                  onClick={() => setTab(value)}
                  className={cn(
                    'relative h-[60px] shrink-0 px-4 font-semibold transition-colors',
                    tab === value ? 'text-brand after:absolute after:inset-x-0 after:bottom-0 after:h-[3px] after:bg-brand' : 'text-muted hover:text-ink',
                  )}
                >
                  {label}
                </button>
              ))}
            </div>
            <Button variant="secondary" aria-label="Tùy chọn" className="shrink-0 px-3" onClick={() => comingSoon('Tùy chọn trang cá nhân')}><Ellipsis size={18} /></Button>
          </div>
        </div>
      </section>

      <div className="mx-auto max-w-[1020px] px-4 pt-4">
        {tab === 'posts' && (
          <div className="flex flex-col gap-4 lg:flex-row lg:items-start">
            <aside className="flex w-full flex-col gap-4 lg:sticky lg:top-[72px] lg:w-[400px] lg:shrink-0">
              <IntroCard userId={userId} bio={profile.bio} createdAt={profile.createdAt} isOwn={isOwn} />
              <PhotosCard photos={photos} onShowAll={() => setTab('photos')} />
              <FriendsCard friends={friends} onShowAll={() => setTab('friends')} />
            </aside>
            <div className="flex w-full min-w-0 flex-1 flex-col gap-4">
              {isOwn && <PostComposer onCreated={addPost} />}
              <StatusMessage loading={posts.loading} error={posts.error} empty={posts.items.length === 0 && 'Chưa có bài viết nào để hiển thị.'} />
              {posts.items.map((post) => (
                <PostCard key={post.postId} post={post} onChange={posts.update} onDeleted={posts.remove} />
              ))}
              <div ref={sentinel} />
            </div>
          </div>
        )}
        {tab === 'about' && <div className="mx-auto max-w-[640px]"><IntroCard userId={userId} bio={profile.bio} createdAt={profile.createdAt} isOwn={isOwn} /></div>}
        {tab === 'friends' && <FriendsCard friends={friends} onShowAll={() => comingSoon('Danh sách đầy đủ')} />}
        {tab === 'photos' && <PhotosCard photos={photos} onShowAll={() => comingSoon('Thư viện ảnh')} />}
        {(tab === 'videos' || tab === 'checkins') && <StatusMessage empty={tab === 'videos' ? 'Chưa có video nào.' : 'Chưa có địa điểm check-in nào.'} />}
      </div>

      {editing && <EditProfileDialog user={profile} onClose={() => setEditing(false)} />}
    </div>
  )
}

function Profile() {
  const { userId } = useParams()
  const ownId = useAuthStore((s) => s.userId)

  if (userId === ownId) {
    return <Navigate to="/profile" replace />
  }

  return <ProfileView key={userId ?? ownId} userId={userId ?? ownId} isOwn={!userId} />
}

export default Profile
