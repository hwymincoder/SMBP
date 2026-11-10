import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { Pencil, Trash2 } from 'lucide-react'
import * as commentApi from '@/api/commentApi'
import useAuthStore from '@/store/authSlice'
import useProfileStore from '@/store/profileSlice'
import UserAvatar from '@/components/common/UserAvatar'
import { getErrorMessage } from '@/utils/apiError'
import { EMPTY_REACTIONS } from '@/utils/feed'
import { formatRelative } from '@/utils/formatDate'
import { hydrateComments } from '@/utils/hydrateComments'
import { splitMentions } from '@/utils/mentions'
import { cn } from '@/lib/utils'
import CommentForm from './CommentForm'
import ReactionButton from './ReactionButton'
import ReactionCount from './ReactionCount'

function CommentText({ content, people }) {
  return (
    <p className="text-xs break-words whitespace-pre-wrap text-ink">
      {splitMentions(content, people).map((part, index) => (
        typeof part === 'string'
          ? part
          : <Link key={`${part.id}-${index}`} to={`/users/${part.id}`} className="font-semibold text-brand hover:underline">@{part.displayName}</Link>
      ))}
    </p>
  )
}

function CommentImages({ media }) {
  if (media.length === 0) {
    return null
  }
  return (
    <div className={cn('mt-1 grid max-w-60 gap-1', media.length > 1 && 'grid-cols-2')}>
      {media.map((item) => (
        <a key={item.mediaId} href={item.url} target="_blank" rel="noreferrer">
          <img src={item.url} alt="Ảnh trong bình luận" loading="lazy" className="max-h-60 w-full rounded-lg object-cover" />
        </a>
      ))}
    </div>
  )
}

function CommentItem({ comment, onUpdated, onDeleted }) {
  const userId = useAuthStore((s) => s.userId)
  const profiles = useProfileStore((s) => s.profiles)
  const ensureProfiles = useProfileStore((s) => s.ensureProfiles)
  const [replies, setReplies] = useState([])
  const [repliesOpen, setRepliesOpen] = useState(false)
  const [replying, setReplying] = useState(false)
  const [editing, setEditing] = useState(false)
  const [replyCount, setReplyCount] = useState(comment.replyCount)
  const profile = profiles[comment.authorId]
  const mentionedUserIds = comment.mentionedUserIds
  const people = useMemo(
    () => (mentionedUserIds ?? []).map((id) => profiles[id]).filter(Boolean),
    [mentionedUserIds, profiles],
  )

  useEffect(() => {
    ensureProfiles([comment.authorId, ...(mentionedUserIds ?? [])])
  }, [comment.authorId, mentionedUserIds, ensureProfiles])

  const showReplies = async () => {
    const { data } = await commentApi.getReplies(comment.id, { limit: 50 })
    setReplies(await hydrateComments(data.items))
    setRepliesOpen(true)
    ensureProfiles(data.items.map((reply) => reply.authorId))
  }

  const addReply = async ({ content, mentionedUserIds: mentioned, media }) => {
    const { data } = await commentApi.createReply(comment.id, { content, mentionedUserIds: mentioned, media })
    setReplyCount((count) => count + 1)
    setReplying(false)
    if (repliesOpen) {
      setReplies((current) => [...current, { ...data, reactions: EMPTY_REACTIONS }])
    } else {
      await showReplies()
    }
  }

  const saveEdit = async ({ content, mentionedUserIds: mentioned }) => {
    const { data } = await commentApi.updateComment(comment.id, { content, mentionedUserIds: mentioned })
    onUpdated({ ...comment, ...data })
    setEditing(false)
  }

  const remove = async () => {
    await commentApi.deleteComment(comment.id)
    onDeleted(comment.id)
  }

  if (comment.deleted) {
    return <p className="py-1 text-xs text-muted italic">Bình luận đã bị xóa.</p>
  }

  return (
    <div className="flex gap-2">
      <UserAvatar name={profile?.displayName} src={profile?.avatarUrl} size={32} />
      <div className="min-w-0 flex-1">
        {editing ? (
          <CommentForm
            placeholder="Sửa bình luận..."
            autoFocus
            initialText={comment.content ?? ''}
            initialMentions={people.map((person) => ({ id: person.id, name: person.displayName }))}
            allowEmpty={comment.media.length > 0}
            allowImages={false}
            onSubmit={saveEdit}
            onCancel={() => setEditing(false)}
          />
        ) : (
          <div className="flex items-start gap-1">
            <div className="min-w-0 rounded-[10px] bg-surface-2 px-3 py-2">
              <Link to={`/users/${comment.authorId}`} className="block truncate text-xs font-semibold">{profile?.displayName ?? 'Người dùng'}</Link>
              {comment.content && <CommentText content={comment.content} people={people} />}
            </div>
            {comment.authorId === userId && (
              <>
                <button type="button" aria-label="Sửa bình luận" onClick={() => setEditing(true)} className="rounded-full p-1.5 text-muted hover:bg-hover hover:text-ink">
                  <Pencil size={13} />
                </button>
                <button type="button" aria-label="Xóa bình luận" onClick={() => remove().catch(() => {})} className="rounded-full p-1.5 text-muted hover:bg-hover hover:text-ink">
                  <Trash2 size={13} />
                </button>
              </>
            )}
          </div>
        )}
        <CommentImages media={comment.media} />
        <div className="mt-1 flex flex-wrap items-center gap-3 pl-3 text-[10px] font-semibold text-muted">
          <span>{formatRelative(comment.createdAt)}</span>
          <ReactionButton
            compact
            targetType="COMMENT"
            targetId={comment.id}
            summary={comment.reactions}
            onChange={(reactions) => onUpdated({ ...comment, reactions })}
          />
          {!comment.parentId && (
            <button type="button" onClick={() => setReplying(!replying)} className="hover:underline">Trả lời</button>
          )}
          {!comment.parentId && replyCount > 0 && !repliesOpen && (
            <button type="button" onClick={() => showReplies().catch(() => {})} className="hover:underline">Xem {replyCount} trả lời</button>
          )}
          {comment.edited && <span className="font-normal">Đã chỉnh sửa</span>}
          <ReactionCount targetType="COMMENT" targetId={comment.id} summary={comment.reactions} />
        </div>
        {(repliesOpen || replying) && (
          <div className="mt-2 flex flex-col gap-2">
            {repliesOpen && replies.map((reply) => (
              <CommentItem
                key={reply.id}
                comment={reply}
                onUpdated={(next) => setReplies((current) => current.map((item) => (item.id === next.id ? next : item)))}
                onDeleted={(id) => {
                  setReplies((current) => current.filter((item) => item.id !== id))
                  setReplyCount((count) => Math.max(0, count - 1))
                }}
              />
            ))}
            {replying && <CommentForm placeholder="Viết câu trả lời..." autoFocus onSubmit={addReply} />}
          </div>
        )}
      </div>
    </div>
  )
}

function CommentSection({ postId, onCountChange }) {
  const ensureProfiles = useProfileStore((s) => s.ensureProfiles)
  const [comments, setComments] = useState([])
  const [nextCursor, setNextCursor] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    let active = true
    commentApi.getComments(postId)
      .then(async ({ data }) => {
        const items = await hydrateComments(data.items)
        if (active) {
          setComments(items)
          setNextCursor(data.nextCursor)
          ensureProfiles(items.map((comment) => comment.authorId))
        }
      })
      .catch((loadError) => active && setError(getErrorMessage(loadError)))
    return () => {
      active = false
    }
  }, [postId, ensureProfiles])

  const loadMore = async () => {
    const { data } = await commentApi.getComments(postId, { cursor: nextCursor })
    const items = await hydrateComments(data.items)
    setComments((current) => [...current, ...items])
    setNextCursor(data.nextCursor)
    ensureProfiles(items.map((comment) => comment.authorId))
  }

  const addComment = async ({ content, mentionedUserIds, media }) => {
    const { data } = await commentApi.createComment(postId, { content, mentionedUserIds, media })
    setComments((current) => [...current, { ...data, reactions: EMPTY_REACTIONS }])
    onCountChange(1)
  }

  const updateComment = (next) => {
    setComments((current) => current.map((comment) => (comment.id === next.id ? next : comment)))
  }

  const removeComment = (id) => {
    setComments((current) => current.filter((comment) => comment.id !== id))
    onCountChange(-1)
  }

  return (
    <div className="flex flex-col gap-3 border-t border-line p-[15px]">
      {error && <p role="alert" className="text-xs text-red-400">{error}</p>}
      {comments.map((comment) => (
        <CommentItem key={comment.id} comment={comment} onUpdated={updateComment} onDeleted={removeComment} />
      ))}
      {nextCursor && (
        <button type="button" onClick={() => loadMore().catch(() => {})} className="self-start text-xs font-semibold text-muted hover:underline">
          Xem thêm bình luận
        </button>
      )}
      <CommentForm placeholder="Viết bình luận..." onSubmit={addComment} />
    </div>
  )
}

export default CommentSection
