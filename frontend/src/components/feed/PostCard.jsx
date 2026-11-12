import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { DropdownMenu } from 'radix-ui'
import { Bookmark, Clock, EyeOff, Flag, Ellipsis, Info, MessageCircle, Pencil, Share2, Sparkles, Trash2 } from 'lucide-react'
import * as feedApi from '@/api/feedApi'
import * as postApi from '@/api/postApi'
import useAuthStore from '@/store/authSlice'
import useProfileStore from '@/store/profileSlice'
import useToastStore, { comingSoon } from '@/store/toastSlice'
import ConfirmDialog from '@/components/common/ConfirmDialog'
import UserAvatar from '@/components/common/UserAvatar'
import { visibilityOf } from '@/data/visibility'
import { getErrorMessage } from '@/utils/apiError'
import { formatRelative } from '@/utils/formatDate'
import { socialContextText } from '@/utils/feedReasons'
import { shareCountOf } from '@/utils/mockProfile'
import { cn } from '@/lib/utils'
import CommentSection from './CommentSection'
import DismissedPost from './DismissedPost'
import PostEditor from './PostEditor'
import ReactionButton from './ReactionButton'
import ReactionCount from './ReactionCount'
import WhyThisPostDialog from './WhyThisPostDialog'

const menuItem = 'flex cursor-pointer items-center gap-3 rounded-lg px-2.5 py-2 font-medium outline-none transition-colors data-highlighted:bg-hover'

function PostCard({ post, defaultCommentsOpen = false, onChange, onDeleted, feed }) {
  const userId = useAuthStore((s) => s.userId)
  const profiles = useProfileStore((s) => s.profiles)
  const ensureProfiles = useProfileStore((s) => s.ensureProfiles)
  const [commentsOpen, setCommentsOpen] = useState(defaultCommentsOpen)
  const [editing, setEditing] = useState(false)
  const [confirming, setConfirming] = useState(false)
  const [error, setError] = useState(null)
  const [dismissed, setDismissed] = useState(null)
  const [busy, setBusy] = useState(false)
  const [explaining, setExplaining] = useState(false)

  const isOwner = post.author.id === userId
  const shares = shareCountOf(post.postId)
  const visibility = visibilityOf(post.visibility)
  const authorName = post.author.displayName ?? 'Người dùng'
  const contextIds = post.socialContext?.userIds
  const context = socialContextText(post.socialContext, profiles)
  const suggested = post.source === 'SUGGESTED'

  useEffect(() => {
    if (contextIds?.length) {
      ensureProfiles(contextIds)
    }
  }, [contextIds, ensureProfiles])

  const track = (type) => feed?.track(post.postId, type)

  const act = async (request, next) => {
    setBusy(true)
    setError(null)
    try {
      await request()
      setDismissed(next)
      return true
    } catch (actionError) {
      setError(getErrorMessage(actionError))
      return false
    } finally {
      setBusy(false)
    }
  }

  const hide = () => act(() => feedApi.hidePost(post.postId), 'HIDDEN')
  const undoHide = () => act(() => feedApi.unhidePost(post.postId), null)

  const report = async () => {
    if (feed) {
      await act(() => feedApi.reportPost(post.postId), 'REPORTED')
      return
    }
    try {
      await feedApi.reportPost(post.postId)
      useToastStore.getState().show('Đã báo cáo bài viết.')
    } catch (reportError) {
      setError(getErrorMessage(reportError))
    }
  }

  const snooze = async () => {
    if (await act(() => feedApi.snoozeAuthor(post.author.id), 'SNOOZED')) {
      feed?.onSnooze?.(post.author.id)
    }
  }

  const undoSnooze = async () => {
    if (await act(() => feedApi.unsnoozeAuthor(post.author.id), null)) {
      feed?.onUnsnooze?.(post.author.id)
    }
  }

  if (dismissed) {
    return (
      <>
        <DismissedPost
          kind={dismissed}
          authorName={authorName}
          busy={busy}
          onUndo={dismissed === 'HIDDEN' ? undoHide : dismissed === 'SNOOZED' ? undoSnooze : null}
          onSnooze={dismissed === 'HIDDEN' ? snooze : null}
        />
        {error && <p role="alert" className="px-4 text-xs text-danger">{error}</p>}
      </>
    )
  }

  const remove = async () => {
    setConfirming(false)
    setError(null)
    try {
      await postApi.deletePost(post.postId)
      onDeleted(post.postId)
    } catch (deleteError) {
      setError(getErrorMessage(deleteError))
    }
  }

  return (
    <article ref={feed?.observe} data-post-id={post.postId} className="card">
      {(suggested || context) && (
        <p className="mx-4 flex items-center gap-1.5 border-b border-line py-2.5 text-xs text-muted">
          {suggested && <Sparkles size={13} className="text-brand" />}
          {suggested && <span className="font-semibold text-ink">Gợi ý cho bạn</span>}
          {suggested && context && <span>·</span>}
          {context && <span className="truncate">{context}</span>}
        </p>
      )}
      <header className="flex items-center gap-3 px-4 pt-4">
        <Link to={`/users/${post.author.id}`} onClick={() => track('PROFILE_CLICK')}>
          <UserAvatar name={post.author.displayName} src={post.author.avatarUrl} size={44} />
        </Link>
        <div className="min-w-0 flex-1">
          <Link to={`/users/${post.author.id}`} onClick={() => track('PROFILE_CLICK')} className="block truncate text-[15px] font-semibold hover:underline">
            {authorName}
          </Link>
          <p className="mt-0.5 flex items-center gap-1.5 text-xs text-muted">
            <Link to={`/posts/${post.postId}`} onClick={() => track('CLICK')} className="hover:underline">{formatRelative(post.createdAt)}</Link>
            <span>·</span>
            <visibility.icon size={12} aria-label={visibility.label} />
          </p>
        </div>
        <DropdownMenu.Root>
            <DropdownMenu.Trigger aria-label="Tùy chọn bài viết" className="grid size-9 place-items-center rounded-lg text-muted outline-none transition-colors hover:bg-hover hover:text-ink focus-visible:ring-2 focus-visible:ring-brand data-[state=open]:bg-hover">
            <Ellipsis size={18} />
          </DropdownMenu.Trigger>
          <DropdownMenu.Portal>
            <DropdownMenu.Content align="end" sideOffset={6} className="pop z-40 min-w-64 p-1.5 text-sm animate-in fade-in zoom-in-95">
              <DropdownMenu.Item onSelect={() => comingSoon('Lưu bài viết')} className={menuItem}><Bookmark size={16} /> Lưu bài viết</DropdownMenu.Item>
              {feed && !isOwner && <DropdownMenu.Item onSelect={hide} className={menuItem}><EyeOff size={16} /> Ẩn bài viết</DropdownMenu.Item>}
              {feed && !isOwner && <DropdownMenu.Item onSelect={snooze} className={menuItem}><Clock size={16} /> Tạm ẩn {authorName} trong 30 ngày</DropdownMenu.Item>}
              {feed && post.reasons?.length > 0 && <DropdownMenu.Item onSelect={() => setExplaining(true)} className={menuItem}><Info size={16} /> Tại sao tôi thấy bài viết này?</DropdownMenu.Item>}
              {!isOwner && <DropdownMenu.Item onSelect={report} className={menuItem}><Flag size={16} /> Báo cáo bài viết</DropdownMenu.Item>}
              {isOwner && <DropdownMenu.Item onSelect={() => setEditing(true)} className={menuItem}><Pencil size={16} /> Sửa bài viết</DropdownMenu.Item>}
              {isOwner && <DropdownMenu.Item onSelect={() => setConfirming(true)} className={`${menuItem} text-danger`}><Trash2 size={16} /> Xóa bài viết</DropdownMenu.Item>}
            </DropdownMenu.Content>
          </DropdownMenu.Portal>
        </DropdownMenu.Root>
      </header>

      {editing ? (
        <PostEditor
          post={post}
          onCancel={() => setEditing(false)}
          onSaved={(changes) => {
            onChange({ ...post, ...changes })
            setEditing(false)
          }}
        />
      ) : (
        post.content && <p className="px-4 pt-3 text-[15px] leading-[1.6] break-words whitespace-pre-wrap">{post.content}</p>
      )}

      {error && <p role="alert" className="px-4 pt-2 text-xs text-danger">{error}</p>}

      {!editing && post.media.length > 0 && (
        <div className={cn('mt-3 grid gap-0.5', post.media.length > 1 && 'grid-cols-2')}>
          {post.media.map((item) => (
            <img key={item.mediaId} src={item.url} alt="" loading="lazy" onClick={() => track('OPEN_MEDIA')} className={cn('w-full object-cover', post.media.length > 1 ? 'aspect-square' : 'max-h-[520px]')} />
          ))}
        </div>
      )}

      <div className="flex items-center justify-between px-4 pt-3 text-[13px] text-muted">
        <ReactionCount targetType="POST" targetId={post.postId} summary={post.reactions} />
        <span className="ml-auto flex gap-3">
          {post.commentCount > 0 && <span>{post.commentCount} bình luận</span>}
          {shares > 0 && <span>{shares} lượt chia sẻ</span>}
        </span>
      </div>

      <div className="mx-3 mt-2 flex items-center gap-1 border-t border-line py-1.5">
        <ReactionButton
          targetType="POST"
          targetId={post.postId}
          summary={post.reactions}
          onChange={(reactions) => onChange({ ...post, reactions })}
        />
        <button
          type="button"
          aria-expanded={commentsOpen}
          onClick={() => {
            if (!commentsOpen) {
              track('OPEN_COMMENTS')
            }
            setCommentsOpen(!commentsOpen)
          }}
          className="flex h-10 flex-1 items-center justify-center gap-2 rounded-lg text-sm font-semibold text-muted transition-colors hover:bg-hover hover:text-ink aria-expanded:text-brand"
        >
          <MessageCircle size={16} /> Bình luận
        </button>
        <button
          type="button"
          onClick={() => comingSoon('Chia sẻ bài viết')}
          className="flex h-10 flex-1 items-center justify-center gap-2 rounded-lg text-sm font-semibold text-muted transition-colors hover:bg-hover hover:text-ink aria-expanded:text-brand"
        >
          <Share2 size={16} /> Chia sẻ
        </button>
      </div>

      {commentsOpen && (
        <CommentSection
          postId={post.postId}
          onCountChange={(delta) => onChange({ ...post, commentCount: Math.max(0, post.commentCount + delta) })}
        />
      )}

      {explaining && <WhyThisPostDialog postId={post.postId} authorName={authorName} onClose={() => setExplaining(false)} />}

      <ConfirmDialog
        open={confirming}
        title="Xóa bài viết?"
        description="Bài viết sẽ biến mất khỏi bảng tin của mọi người."
        onConfirm={remove}
        onCancel={() => setConfirming(false)}
      />
    </article>
  )
}

export default PostCard
