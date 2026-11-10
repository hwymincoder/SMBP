import { useCallback, useEffect, useRef, useState } from 'react'
import * as feedApi from '@/api/feedApi'
import { getErrorMessage } from '@/utils/apiError'

const KEEP_OWN_POSTS_MS = 10 * 60 * 1000

function useFeed(userType) {
  const [items, setItems] = useState([])
  const [nextCursor, setNextCursor] = useState(null)
  const [sessionId, setSessionId] = useState(null)
  const [loading, setLoading] = useState(true)
  const [loadingMore, setLoadingMore] = useState(false)
  const [error, setError] = useState(null)
  const [moreError, setMoreError] = useState(null)
  const [generation, setGeneration] = useState(0)
  const loadingMoreRef = useRef(false)
  const ownRecent = useRef([])

  useEffect(() => {
    let active = true
    feedApi.getFeed()
      .then((page) => {
        if (active) {
          const served = new Set(page.items.map((item) => item.postId))
          const cutoff = Date.now() - KEEP_OWN_POSTS_MS
          ownRecent.current = ownRecent.current.filter((item) => !served.has(item.postId) && new Date(item.createdAt).getTime() > cutoff)
          setItems([...ownRecent.current, ...page.items])
          setNextCursor(page.nextCursor)
          setSessionId(page.sessionId)
          setError(null)
          setMoreError(null)
        }
      })
      .catch((loadError) => active && setError(getErrorMessage(loadError)))
      .finally(() => active && setLoading(false))
    return () => {
      active = false
    }
  }, [userType, generation])

  const loadMore = useCallback(async () => {
    if (!nextCursor || loadingMoreRef.current) {
      return
    }
    loadingMoreRef.current = true
    setLoadingMore(true)
    setMoreError(null)
    try {
      const page = await feedApi.getFeed({ cursor: nextCursor })
      setItems((current) => {
        const seen = new Set(current.map((item) => item.postId))
        return [...current, ...page.items.filter((item) => !seen.has(item.postId))]
      })
      setNextCursor(page.nextCursor)
    } catch (loadError) {
      setMoreError(getErrorMessage(loadError))
    } finally {
      loadingMoreRef.current = false
      setLoadingMore(false)
    }
  }, [nextCursor])

  const refresh = useCallback(() => {
    setLoading(true)
    setItems([])
    setNextCursor(null)
    setGeneration((value) => value + 1)
    window.scrollTo({ top: 0 })
  }, [])

  const prepend = useCallback((item) => {
    ownRecent.current = [item, ...ownRecent.current]
    setItems((current) => [item, ...current])
  }, [])

  const update = useCallback((item) => {
    ownRecent.current = ownRecent.current.map((post) => (post.postId === item.postId ? item : post))
    setItems((current) => current.map((post) => (post.postId === item.postId ? item : post)))
  }, [])

  const remove = useCallback((postId) => {
    ownRecent.current = ownRecent.current.filter((post) => post.postId !== postId)
    setItems((current) => current.filter((post) => post.postId !== postId))
  }, [])

  return {
    items,
    sessionId,
    hasMore: Boolean(nextCursor) && !moreError,
    loading,
    loadingMore,
    error,
    moreError,
    loadMore,
    refresh,
    prepend,
    update,
    remove,
  }
}

export default useFeed
