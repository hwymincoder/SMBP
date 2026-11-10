import { useEffect, useMemo, useState } from 'react'
import * as userApi from '@/api/userApi'
import useAuthStore from '@/store/authSlice'
import useFriendStore from '@/store/friendSlice'
import useProfileStore from '@/store/profileSlice'
import { normalizeName } from '@/utils/mentions'

const MAX_SUGGESTIONS = 6
const DEBOUNCE_MS = 200

function useMentionSuggestions(query) {
  const userId = useAuthStore((s) => s.userId)
  const friends = useFriendStore((s) => s.friends)
  const profiles = useProfileStore((s) => s.profiles)
  const ensureProfiles = useProfileStore((s) => s.ensureProfiles)
  const [found, setFound] = useState({ query: null, items: [] })
  const term = query?.trim() ?? ''

  useEffect(() => {
    if (query !== null) {
      ensureProfiles(friends.map((friend) => friend.userId))
    }
  }, [query, friends, ensureProfiles])

  useEffect(() => {
    if (!term) {
      return undefined
    }
    let active = true
    const timer = setTimeout(() => {
      userApi.searchUsers({ q: term, limit: MAX_SUGGESTIONS })
        .then(({ data }) => active && setFound({ query: term, items: data.items }))
        .catch(() => active && setFound({ query: term, items: [] }))
    }, DEBOUNCE_MS)
    return () => {
      active = false
      clearTimeout(timer)
    }
  }, [term])

  return useMemo(() => {
    if (query === null) {
      return []
    }
    const wanted = normalizeName(term)
    const fromFriends = friends
      .map((friend) => profiles[friend.userId])
      .filter((profile) => profile && normalizeName(profile.displayName).includes(wanted))
    const fromSearch = found.query === term ? found.items : []
    const unique = new Map([...fromFriends, ...fromSearch].map((person) => [person.id, person]))
    unique.delete(userId)
    return [...unique.values()].slice(0, MAX_SUGGESTIONS)
  }, [query, term, friends, profiles, found, userId])
}

export default useMentionSuggestions
