import { useCallback, useEffect, useState } from 'react'

function useCountdown(seconds, startRunning = true) {
  const [left, setLeft] = useState(startRunning ? seconds : 0)

  useEffect(() => {
    if (left <= 0) {
      return undefined
    }
    const timer = setTimeout(() => setLeft((value) => value - 1), 1000)
    return () => clearTimeout(timer)
  }, [left])

  const restart = useCallback(() => setLeft(seconds), [seconds])

  return [left, restart]
}

export default useCountdown
