import { useCallback, useEffect, useRef, useState } from 'react'
import * as postApi from '@/api/postApi'
import { getErrorMessage } from '@/utils/apiError'
import { hydratePosts } from '@/utils/hydratePosts'

function useUserPosts(authorId) {
  const [items, setItems] = useState([])
  const [nextCursor, setNextCursor] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const loadingMore = useRef(false)

  useEffect(() => {
    let active = true
    postApi.getPostsByAuthor({ authorId })
      .then(async ({ data }) => {
        const posts = await hydratePosts(data.items)
        if (active) {
          setItems(posts)
          setNextCursor(data.nextCursor)
        }
      })
      .catch((loadError) => active && setError(getErrorMessage(loadError)))
      .finally(() => active && setLoading(false))
    return () => {
      active = false
    }
  }, [authorId])

  const loadMore = useCallback(async () => {
    if (!nextCursor || loadingMore.current) {
      return
    }
    loadingMore.current = true
    try {
      const { data } = await postApi.getPostsByAuthor({ authorId, cursor: nextCursor })
      const posts = await hydratePosts(data.items)
      setItems((current) => [...current, ...posts])
      setNextCursor(data.nextCursor)
    } catch (loadError) {
      setError(getErrorMessage(loadError))
    } finally {
      loadingMore.current = false
    }
  }, [authorId, nextCursor])

  const prepend = useCallback((item) => setItems((current) => [item, ...current]), [])

  const update = useCallback(
    (item) => setItems((current) => current.map((post) => (post.postId === item.postId ? item : post))),
    [],
  )

  const remove = useCallback(
    (postId) => setItems((current) => current.filter((post) => post.postId !== postId)),
    [],
  )

  return { items, hasMore: Boolean(nextCursor), loading, error, loadMore, prepend, update, remove }
}

export default useUserPosts
