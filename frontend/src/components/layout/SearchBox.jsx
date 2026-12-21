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
    <form
      onSubmit={submit}
      role="search"
      className="group flex h-10 w-full items-center gap-2 rounded-full bg-surface-2 px-3.5 transition-shadow focus-within:ring-2 focus-within:ring-brand/40"
    >
      <Search size={17} className="shrink-0 text-muted" />
      <input
        value={query}
        onChange={(event) => setQuery(event.target.value)}
        placeholder="Tìm bạn bè, mọi người trên SMBP"
        aria-label="Tìm kiếm"
        className="w-full bg-transparent text-[15px] text-ink outline-none placeholder:text-muted"
      />
    </form>
  )
}

export default SearchBox
