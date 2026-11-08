import { useState } from 'react'
import { Link } from 'react-router-dom'
import { DropdownMenu } from 'radix-ui'
import { Bookmark, EyeOff, Flag, Ellipsis, MessageCircle, Pencil, Share2, Trash2 } from 'lucide-react'
import * as postApi from '@/api/postApi'
import useAuthStore from '@/store/authSlice'
import ConfirmDialog from '@/components/common/ConfirmDialog'
import UserAvatar from '@/components/common/UserAvatar'
import { visibilityOf } from '@/data/visibility'
import { comingSoon } from '@/store/toastSlice'
import { getErrorMessage } from '@/utils/apiError'
import { formatRelative } from '@/utils/formatDate'
import { shareCountOf } from '@/utils/mockProfile'
import { cn } from '@/lib/utils'
import CommentSection from './CommentSection'
import PostEditor from './PostEditor'
import ReactionButton from './ReactionButton'
import ReactionCount from './ReactionCount'

const menuItem = 'flex cursor-pointer items-center gap-3 rounded-lg px-3 py-2 outline-none data-highlighted:bg-hover'

function PostCard({ post, defaultCommentsOpen = false, onChange, onDeleted }) {
  const userId = useAuthStore((s) => s.userId)
  const [commentsOpen, setCommentsOpen] = useState(defaultCommentsOpen)
  const [editing, setEditing] = useState(false)
  const [confirming, setConfirming] = useState(false)
  const [error, setError] = useState(null)

  const isOwner = post.author.id === userId
  const shares = shareCountOf(post.postId)
  const visibility = visibilityOf(post.visibility)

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
    <article className="card">
      <header className="flex items-center gap-3 px-4 pt-3">
        <Link to={`/users/${post.author.id}`}>
          <UserAvatar name={post.author.displayName} src={post.author.avatarUrl} />
        </Link>
        <div className="min-w-0 flex-1">
          <Link to={`/users/${post.author.id}`} className="block truncate font-semibold hover:underline">
            {post.author.displayName ?? 'Người dùng'}
          </Link>
          <p className="flex items-center gap-1 text-xs text-muted">
            <Link to={`/posts/${post.postId}`} className="hover:underline">{formatRelative(post.createdAt)}</Link>
            <span>·</span>
            <visibility.icon size={12} aria-label={visibility.label} />
          </p>
        </div>
        <DropdownMenu.Root>
            <DropdownMenu.Trigger aria-label="Tùy chọn bài viết" className="rounded-full p-2 text-muted outline-none hover:bg-hover">
            <Ellipsis size={18} />
          </DropdownMenu.Trigger>
          <DropdownMenu.Portal>
            <DropdownMenu.Content align="end" className="z-40 min-w-56 rounded-lg border border-line bg-surface p-1 text-sm shadow-xl">
              <DropdownMenu.Item onSelect={() => comingSoon('Lưu bài viết')} className={menuItem}><Bookmark size={16} /> Lưu bài viết</DropdownMenu.Item>
              {!isOwner && <DropdownMenu.Item onSelect={() => comingSoon('Ẩn bài viết')} className={menuItem}><EyeOff size={16} /> Ẩn bài viết</DropdownMenu.Item>}
              {!isOwner && <DropdownMenu.Item onSelect={() => comingSoon('Báo cáo bài viết')} className={menuItem}><Flag size={16} /> Báo cáo bài viết</DropdownMenu.Item>}
              {isOwner && <DropdownMenu.Item onSelect={() => setEditing(true)} className={menuItem}><Pencil size={16} /> Sửa bài viết</DropdownMenu.Item>}
              {isOwner && <DropdownMenu.Item onSelect={() => setConfirming(true)} className={`${menuItem} text-red-400`}><Trash2 size={16} /> Xóa bài viết</DropdownMenu.Item>}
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
        post.content && <p className="px-4 pt-2 leading-6 break-words whitespace-pre-wrap">{post.content}</p>
      )}

      {error && <p role="alert" className="px-4 pt-2 text-xs text-red-400">{error}</p>}

      {!editing && post.media.length > 0 && (
        <div className={cn('mt-3 grid gap-0.5', post.media.length > 1 && 'grid-cols-2')}>
          {post.media.map((item) => (
            <img key={item.mediaId} src={item.url} alt="" loading="lazy" className={cn('w-full object-cover', post.media.length > 1 ? 'aspect-square' : 'max-h-[520px]')} />
          ))}
        </div>
      )}

      <div className="flex items-center justify-between px-4 pt-3 text-sm text-muted">
        <ReactionCount targetType="POST" targetId={post.postId} summary={post.reactions} />
        <span className="ml-auto flex gap-3">
          {post.commentCount > 0 && <span>{post.commentCount} bình luận</span>}
          {shares > 0 && <span>{shares} lượt chia sẻ</span>}
        </span>
      </div>

      <div className="mx-4 mt-2 flex items-center gap-1 border-t border-line py-1">
        <ReactionButton
          targetType="POST"
          targetId={post.postId}
          summary={post.reactions}
          onChange={(reactions) => onChange({ ...post, reactions })}
        />
        <button
          type="button"
          aria-expanded={commentsOpen}
          onClick={() => setCommentsOpen(!commentsOpen)}
          className="flex h-10 flex-1 items-center justify-center gap-2 rounded-lg text-sm font-semibold text-ink transition-colors hover:bg-white/5"
        >
          <MessageCircle size={16} /> Bình luận
        </button>
        <button
          type="button"
          onClick={() => comingSoon('Chia sẻ bài viết')}
          className="flex h-10 flex-1 items-center justify-center gap-2 rounded-lg text-sm font-semibold text-ink transition-colors hover:bg-hover"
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
