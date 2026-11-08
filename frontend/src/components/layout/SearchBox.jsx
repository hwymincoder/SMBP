import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Search } from 'lucide-react'

function SearchBox() {
  const [query, setQuery] = useState('')
  const navigate = useNavigate()

  const submit = (event) => {
    event.preventDefault()
    const q = query.trim()
    if (q) {
      navigate(`/users/search?q=${encodeURIComponent(q)}`)
    }
  }

  return (
    <form onSubmit={submit} className="flex h-10 flex-1 items-center gap-2 rounded-full bg-surface-2 px-4">
      <Search size={16} className="shrink-0 text-muted" />
      <input
        value={query}
        onChange={(event) => setQuery(event.target.value)}
        placeholder="Tìm kiếm trên SMBP"
        aria-label="Tìm kiếm"
        className="w-full bg-transparent text-sm text-white outline-none placeholder:text-muted"
      />
    </form>
  )
}

export default SearchBox
