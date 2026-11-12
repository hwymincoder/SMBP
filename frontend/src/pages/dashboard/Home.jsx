import { Fragment, useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { CheckCircle2, Loader2, RefreshCw, SquarePen } from 'lucide-react'
import StatusMessage from '@/components/common/StatusMessage'
import PostCard from '@/components/feed/PostCard'
import PostComposer from '@/components/feed/PostComposer'
import StoryBar from '@/components/feed/StoryBar'
import PageColumns from '@/components/layout/PageColumns'
import { Button } from '@/components/ui/button'
import useFeed from '@/hooks/useFeed'
import useFeedSignals from '@/hooks/useFeedSignals'
import useLoadOnScroll from '@/hooks/useLoadOnScroll'
import useAuthStore from '@/store/authSlice'
import { normalizeFeedItem } from '@/utils/feed'

function Home() {
  const user = useAuthStore((s) => s.user)
  const userType = useAuthStore((s) => s.userType)
  const feed = useFeed(userType)
  const signals = useFeedSignals(feed.sessionId)
  const sentinel = useLoadOnScroll(feed.hasMore, feed.loadMore)
  const composerInput = useRef(null)
  const [snoozed, setSnoozed] = useState(() => new Map())

  const onSnooze = useCallback((authorId, postId) => {
    setSnoozed((current) => new Map(current).set(authorId, postId))
  }, [])

  const onUnsnooze = useCallback((authorId) => {
    setSnoozed((current) => {
      const next = new Map(current)
      next.delete(authorId)
      return next
    })
  }, [])

  const visible = useMemo(
    () => feed.items.filter((post) => !snoozed.has(post.author.id) || snoozed.get(post.author.id) === post.postId),
    [feed.items, snoozed],
  )

  const addPost = (post) => {
    feed.prepend(normalizeFeedItem({
      ...post,
      author: { id: user?.id, displayName: user?.displayName, avatarUrl: user?.avatarUrl },
    }))
  }

  const focusComposer = () => {
    window.scrollTo({ top: 0, behavior: 'smooth' })
    composerInput.current?.focus({ preventScroll: true })
  }

  // Nút "Tạo bài viết" trên header trỏ về /?compose: mở sẵn ô soạn bài rồi bỏ tham số khỏi URL.
  const [params, setParams] = useSearchParams()
  useEffect(() => {
    if (params.has('compose')) {
      focusComposer()
      setParams({}, { replace: true })
    }
  }, [params, setParams])

  const finished = !feed.loading && !feed.error && !feed.hasMore && !feed.loadingMore && !feed.moreError && visible.length > 0

  return (
    <PageColumns>
      <StoryBar />
      <PostComposer inputRef={composerInput} onCreated={addPost} />

      <StatusMessage
        loading={feed.loading}
        error={feed.error}
        empty={visible.length === 0 && 'Chưa có bài viết nào. Hãy đăng bài đầu tiên.'}
      />

      {visible.map((post, index) => (
        <Fragment key={post.postId}>
          {post.seenBefore && index > 0 && !visible[index - 1].seenBefore && (
            <div role="separator" className="flex items-center gap-3 py-2 text-xs text-muted">
              <span className="h-px flex-1 bg-line" />
              <span className="flex items-center gap-1.5"><CheckCircle2 size={14} /> Bạn đã xem hết bài viết mới · Bài viết bạn đã xem</span>
              <span className="h-px flex-1 bg-line" />
            </div>
          )}
          <PostCard
            post={post}
            onChange={feed.update}
            onDeleted={feed.remove}
            feed={{
              observe: signals.observe,
              track: signals.track,
              onSnooze: (authorId) => onSnooze(authorId, post.postId),
              onUnsnooze,
            }}
          />
        </Fragment>
      ))}

      <div ref={sentinel} />

      {feed.loadingMore && (
        <p role="status" className="flex items-center justify-center gap-2 py-4 text-sm text-muted">
          <Loader2 size={16} className="animate-spin" /> Đang tải thêm bài viết...
        </p>
      )}

      {feed.moreError && (
        <div role="alert" className="card flex items-center justify-between gap-3 px-4 py-3 text-sm">
          <span className="text-danger">{feed.moreError}</span>
          <Button size="sm" variant="secondary" onClick={feed.loadMore}>Thử lại</Button>
        </div>
      )}

      {finished && (
        <div className="card flex flex-col items-center gap-2 px-4 py-6 text-center">
          <CheckCircle2 size={28} className="text-brand" />
          <p className="font-semibold">Bạn đã xem hết bảng tin</p>
          <p className="text-sm text-muted">Quay lại sau để xem bài viết mới từ bạn bè và gợi ý dành cho bạn.</p>
          <Button size="sm" variant="secondary" onClick={feed.refresh}><RefreshCw size={14} /> Làm mới bảng tin</Button>
        </div>
      )}

      <button
        type="button"
        aria-label="Tạo bài viết"
        onClick={focusComposer}
        className="fixed right-5 bottom-[84px] z-10 grid size-14 place-items-center rounded-full bg-brand text-white shadow-lg transition-[background-color,transform] hover:bg-brand-hover active:scale-95 lg:right-8 lg:bottom-8 xl:hidden"
      >
        <SquarePen size={24} />
      </button>
    </PageColumns>
  )
}

export default Home
