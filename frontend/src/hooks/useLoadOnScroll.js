import { useEffect, useRef } from 'react'

function useLoadOnScroll(hasMore, loadMore) {
  const sentinel = useRef(null)

  useEffect(() => {
    const element = sentinel.current
    if (!element || !hasMore) {
      return undefined
    }
    const observer = new IntersectionObserver(([entry]) => entry.isIntersecting && loadMore(), { rootMargin: '400px' })
    observer.observe(element)
    return () => observer.disconnect()
  }, [hasMore, loadMore])

  return sentinel
}

export default useLoadOnScroll
