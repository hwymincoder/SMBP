import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { Search } from 'lucide-react'
import * as userApi from '@/api/userApi'
import StatusMessage from '@/components/common/StatusMessage'
import PageColumns from '@/components/layout/PageColumns'
import PersonRow from '@/components/users/PersonRow'
import RelationshipActions from '@/components/users/RelationshipActions'
import { Button } from '@/components/ui/button'
import useRelationships from '@/hooks/useRelationships'
import { getErrorMessage } from '@/utils/apiError'

function Results({ query }) {
  const [users, setUsers] = useState([])
  const [nextCursor, setNextCursor] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const { relationships, reload } = useRelationships(users.map((user) => user.id))

  useEffect(() => {
    let active = true
    userApi.searchUsers({ q: query })
      .then(({ data }) => {
        if (active) {
          setUsers(data.items)
          setNextCursor(data.nextCursor)
        }
      })
      .catch((loadError) => active && setError(getErrorMessage(loadError)))
      .finally(() => active && setLoading(false))
    return () => {
      active = false
    }
  }, [query])

  const loadMore = async () => {
    try {
      const { data } = await userApi.searchUsers({ q: query, cursor: nextCursor })
      setUsers((current) => [...current, ...data.items])
      setNextCursor(data.nextCursor)
    } catch (loadError) {
      setError(getErrorMessage(loadError))
    }
  }

  return (
    <>
      <StatusMessage loading={loading} error={error} empty={users.length === 0 && `Không tìm thấy ai với từ khóa "${query}".`} />
      {users.length > 0 && (
        <ul className="card overflow-hidden">
          {users.map((user) => (
            <PersonRow key={user.id} userId={user.id} profile={user} subtitle={user.bio}>
              <RelationshipActions userId={user.id} relationship={relationships[user.id]} onChanged={reload} size="sm" />
            </PersonRow>
          ))}
        </ul>
      )}
      {nextCursor && <Button variant="secondary" onClick={loadMore}>Xem thêm</Button>}
    </>
  )
}

function UserSearch() {
  const [params, setParams] = useSearchParams()
  const query = params.get('q')?.trim() ?? ''
  const [draft, setDraft] = useState(query)

  const submit = (event) => {
    event.preventDefault()
    const q = draft.trim()
    setParams(q ? { q } : {})
  }

  return (
    <PageColumns>
      <h1 className="text-2xl font-bold">Tìm kiếm mọi người</h1>
      <form onSubmit={submit} className="flex h-11 items-center gap-2 rounded-full bg-surface-2 px-5">
        <Search size={16} className="shrink-0 text-muted" />
        <input
          value={draft}
          onChange={(event) => setDraft(event.target.value)}
          placeholder="Nhập tên người dùng"
          aria-label="Nhập tên người dùng"
          className="w-full bg-transparent text-sm text-white outline-none placeholder:text-muted"
        />
      </form>
      {query ? <Results key={query} query={query} /> : <StatusMessage empty="Nhập tên để tìm bạn bè." />}
    </PageColumns>
  )
}

export default UserSearch
