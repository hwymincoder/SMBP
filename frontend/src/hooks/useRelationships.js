import { useCallback, useEffect, useState } from 'react'
import * as friendApi from '@/api/friendApi'

const MAX_IDS = 100

function useRelationships(userIds) {
  const key = [...new Set(userIds)].sort().join(',')
  const [relationships, setRelationships] = useState({})
  const [version, setVersion] = useState(0)

  useEffect(() => {
    if (!key) {
      return undefined
    }
    let active = true
    friendApi.getRelationships(key.split(',').slice(0, MAX_IDS))
      .then(({ data }) => {
        if (active) {
          setRelationships(Object.fromEntries(data.relationships.map((item) => [item.userId, item])))
        }
      })
      .catch(() => {})
    return () => {
      active = false
    }
  }, [key, version])

  const reload = useCallback(() => setVersion((current) => current + 1), [])

  return { relationships, reload }
}

export default useRelationships
