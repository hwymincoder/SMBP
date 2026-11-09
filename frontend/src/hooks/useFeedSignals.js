import { useCallback, useEffect, useMemo, useRef } from 'react'
import * as feedApi from '@/api/feedApi'

const FLUSH_MS = 5000
const VISIBLE_RATIO = 0.5
const MIN_DWELL_MS = 300
const MAX_BATCH = 50

function useFeedSignals(sessionId) {
  const state = useRef({ queue: [], dwell: new Map(), since: new Map(), seen: new Set(), nodes: new Set() })
  const observerRef = useRef(null)
  const sessionRef = useRef(sessionId)

  const addDwell = useCallback((postId, ms) => {
    const { dwell } = state.current
    dwell.set(postId, (dwell.get(postId) ?? 0) + ms)
  }, [])

  const collect = useCallback(() => {
    const now = performance.now()
    state.current.since.forEach((started, postId) => {
      addDwell(postId, now - started)
      state.current.since.set(postId, now)
    })
  }, [addDwell])

  const flush = useCallback(() => {
    const s = state.current
    collect()
    s.dwell.forEach((ms, postId) => {
      if (ms >= MIN_DWELL_MS) {
        s.queue.push({ postId, type: 'DWELL', dwellMs: Math.round(ms) })
        s.dwell.delete(postId)
      }
    })
    while (s.queue.length > 0) {
      feedApi.sendSignals(sessionRef.current, s.queue.splice(0, MAX_BATCH)).catch(() => {})
    }
  }, [collect])

  useEffect(() => {
    if (sessionRef.current && sessionRef.current !== sessionId) {
      flush()
      state.current.seen.clear()
    }
    sessionRef.current = sessionId
  }, [sessionId, flush])

  useEffect(() => {
    if (!sessionId) {
      return undefined
    }
    const s = state.current
    const observer = new IntersectionObserver((entries) => {
      const now = performance.now()
      entries.forEach((entry) => {
        const postId = entry.target.dataset.postId
        if (!postId) {
          return
        }
        if (entry.isIntersecting && entry.intersectionRatio >= VISIBLE_RATIO) {
          if (!s.since.has(postId) && document.visibilityState === 'visible') {
            s.since.set(postId, now)
          }
          if (!s.seen.has(postId)) {
            s.seen.add(postId)
            s.queue.push({ postId, type: 'IMPRESSION' })
          }
        } else if (s.since.has(postId)) {
          addDwell(postId, now - s.since.get(postId))
          s.since.delete(postId)
        }
      })
    }, { threshold: [0, VISIBLE_RATIO] })
    observerRef.current = observer
    s.nodes.forEach((node) => observer.observe(node))

    const paused = new Set()
    const onVisibility = () => {
      if (document.visibilityState === 'hidden') {
        collect()
        s.since.forEach((_, postId) => paused.add(postId))
        s.since.clear()
        flush()
      } else {
        const now = performance.now()
        paused.forEach((postId) => s.since.set(postId, now))
        paused.clear()
      }
    }
    const timer = setInterval(flush, FLUSH_MS)
    document.addEventListener('visibilitychange', onVisibility)
    window.addEventListener('pagehide', flush)
    return () => {
      clearInterval(timer)
      document.removeEventListener('visibilitychange', onVisibility)
      window.removeEventListener('pagehide', flush)
      flush()
      s.since.clear()
      observer.disconnect()
      observerRef.current = null
    }
  }, [sessionId, addDwell, collect, flush])

  const observe = useCallback((node) => {
    if (!node) {
      return undefined
    }
    const s = state.current
    s.nodes.add(node)
    observerRef.current?.observe(node)
    return () => {
      s.nodes.delete(node)
      observerRef.current?.unobserve(node)
      const postId = node.dataset.postId
      if (s.since.has(postId)) {
        addDwell(postId, performance.now() - s.since.get(postId))
        s.since.delete(postId)
      }
    }
  }, [addDwell])

  const track = useCallback((postId, type) => {
    if (sessionRef.current) {
      state.current.queue.push({ postId, type })
    }
  }, [])

  return useMemo(() => ({ observe, track }), [observe, track])
}

export default useFeedSignals
