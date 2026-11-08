import { useCallback, useEffect, useRef, useState } from 'react'
import * as feedApi from '@/api/feedApi'
import { getErrorMessage } from '@/utils/apiError'

function useFeed(userType) {
  const [items, setItems] = useState([])
  const [nextCursor, setNextCursor] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const loadingMore = useRef(false)

  useEffect(() => {
    let active = true
    feedApi.getFeed()
      .then((page) => {
        if (active) {
          setItems(page.items)
          setNextCursor(page.nextCursor)
          setError(null)
        }
      })
      .catch((loadError) => active && setError(getErrorMessage(loadError)))
      .finally(() => active && setLoading(false))
    return () => {
      active = false
    }
  }, [userType])

  const loadMore = useCallback(async () => {
    if (!nextCursor || loadingMore.current) {
      return
    }
    loadingMore.current = true
    try {
      const page = await feedApi.getFeed({ cursor: nextCursor })
      setItems((current) => {
        const seen = new Set(current.map((item) => item.postId))
        return [...current, ...page.items.filter((item) => !seen.has(item.postId))]
      })
      setNextCursor(page.nextCursor)
    } catch (loadError) {
      setError(getErrorMessage(loadError))
    } finally {
      loadingMore.current = false
    }
  }, [nextCursor])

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

export default useFeed
