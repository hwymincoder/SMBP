import { useRef } from 'react'
import { SquarePen } from 'lucide-react'
import StatusMessage from '@/components/common/StatusMessage'
import PostCard from '@/components/feed/PostCard'
import PostComposer from '@/components/feed/PostComposer'
import StoryBar from '@/components/feed/StoryBar'
import PageColumns from '@/components/layout/PageColumns'
import useFeed from '@/hooks/useFeed'
import useLoadOnScroll from '@/hooks/useLoadOnScroll'
import useAuthStore from '@/store/authSlice'
import { normalizeFeedItem } from '@/utils/feed'

function Home() {
  const user = useAuthStore((s) => s.user)
  const userType = useAuthStore((s) => s.userType)
  const feed = useFeed(userType)
  const sentinel = useLoadOnScroll(feed.hasMore, feed.loadMore)
  const composerInput = useRef(null)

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

  return (
    <PageColumns>
      <StoryBar />
      <PostComposer inputRef={composerInput} onCreated={addPost} />

      <StatusMessage
        loading={feed.loading}
        error={feed.error}
        empty={feed.items.length === 0 && 'Chưa có bài viết nào. Hãy đăng bài đầu tiên.'}
      />

      {feed.items.map((post) => (
        <PostCard key={post.postId} post={post} onChange={feed.update} onDeleted={feed.remove} />
      ))}

      <div ref={sentinel} />

      <button
        type="button"
        aria-label="Tạo bài viết"
        onClick={focusComposer}
        className="fixed right-5 bottom-[72px] z-10 lg:right-[30px] lg:bottom-[28px] grid size-[60px] place-items-center rounded-full bg-brand shadow-lg transition-colors hover:bg-brand/85"
      >
        <SquarePen size={24} />
      </button>
    </PageColumns>
  )
}

export default Home
