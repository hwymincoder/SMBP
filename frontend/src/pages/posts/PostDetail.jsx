import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { ArrowLeft } from 'lucide-react'
import * as postApi from '@/api/postApi'
import StatusMessage from '@/components/common/StatusMessage'
import PostCard from '@/components/feed/PostCard'
import PageColumns from '@/components/layout/PageColumns'
import { getErrorCode, getErrorMessage } from '@/utils/apiError'
import { hydratePosts } from '@/utils/hydratePosts'

function PostView({ postId }) {
  const navigate = useNavigate()
  const [post, setPost] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  useEffect(() => {
    let active = true
    postApi.getPost(postId)
      .then(({ data }) => hydratePosts([data]))
      .then(([hydrated]) => active && setPost(hydrated))
      .catch((loadError) => {
        if (active) {
          setError(getErrorCode(loadError) === 'POST_NOT_FOUND' ? 'Bài viết không tồn tại hoặc bạn không có quyền xem.' : getErrorMessage(loadError))
        }
      })
      .finally(() => active && setLoading(false))
    return () => {
      active = false
    }
  }, [postId])

  return (
    <>
      <button type="button" onClick={() => navigate(-1)} className="flex items-center gap-2 self-start text-sm font-semibold text-muted hover:text-white">
        <ArrowLeft size={16} /> Quay lại
      </button>
      <StatusMessage loading={loading} error={error} />
      {post && <PostCard post={post} defaultCommentsOpen onChange={setPost} onDeleted={() => navigate('/', { replace: true })} />}
    </>
  )
}

function PostDetail() {
  const { postId } = useParams()

  return (
    <PageColumns>
      <PostView key={postId} postId={postId} />
    </PageColumns>
  )
}

export default PostDetail
