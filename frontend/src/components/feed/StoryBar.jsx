import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { Plus } from 'lucide-react'
import * as storyApi from '@/api/storyApi'
import useAuthStore from '@/store/authSlice'
import useProfileStore from '@/store/profileSlice'
import UserAvatar from '@/components/common/UserAvatar'
import { comingSoon } from '@/store/toastSlice'
import { getErrorMessage } from '@/utils/apiError'
import { validateImage } from '@/utils/media'
import StoryCreateDialog from './StoryCreateDialog'
import StoryViewer from './StoryViewer'

function groupByAuthor(stories, ownId) {
  const groups = new Map()
  stories.forEach((story) => {
    groups.set(story.authorId, [...(groups.get(story.authorId) ?? []), story])
  })
  return [...groups.entries()]
    .map(([authorId, items]) => ({ authorId, items }))
    .sort((a, b) => Number(b.authorId === ownId) - Number(a.authorId === ownId))
}

function StoryBar() {
  const user = useAuthStore((s) => s.user)
  const profiles = useProfileStore((s) => s.profiles)
  const ensureProfiles = useProfileStore((s) => s.ensureProfiles)
  const [stories, setStories] = useState([])
  const [viewing, setViewing] = useState(null)
  const [draft, setDraft] = useState(null)
  const [error, setError] = useState(null)
  const fileInput = useRef(null)

  const load = useCallback(async () => {
    try {
      const { data } = await storyApi.getActiveStories()
      setStories(data)
      ensureProfiles(data.map((story) => story.authorId))
    } catch (loadError) {
      setError(getErrorMessage(loadError))
    }
  }, [ensureProfiles])

  useEffect(() => {
    let active = true
    storyApi.getActiveStories()
      .then(({ data }) => {
        if (active) {
          setStories(data)
          ensureProfiles(data.map((story) => story.authorId))
        }
      })
      .catch((loadError) => active && setError(getErrorMessage(loadError)))
    return () => {
      active = false
    }
  }, [ensureProfiles])

  const groups = useMemo(() => groupByAuthor(stories, user?.id), [stories, user?.id])

  const pickStory = (event) => {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (!file) {
      return
    }
    const invalid = validateImage(file)
    if (invalid) {
      setError(invalid)
      return
    }
    setError(null)
    setDraft({ file, url: URL.createObjectURL(file) })
  }

  const closeDraft = () => {
    URL.revokeObjectURL(draft.url)
    setDraft(null)
  }

  const finishDraft = async () => {
    closeDraft()
    await load()
  }

  const removeStory = async (storyId) => {
    try {
      await storyApi.deleteStory(storyId)
      setStories((current) => current.filter((story) => story.storyId !== storyId))
    } catch (removeError) {
      setError(getErrorMessage(removeError))
    }
    setViewing(null)
  }

  return (
    <section className="card">
      <div className="flex h-12 border-b border-line text-sm font-semibold">
        <span className="relative grid h-full flex-1 place-items-center text-brand after:absolute after:inset-x-2 after:bottom-0 after:h-[3px] after:rounded-t after:bg-brand">Tin</span>
        <button type="button" onClick={() => comingSoon('Thước phim')} className="grid flex-1 place-items-center text-muted transition-colors hover:bg-hover">Thước phim</button>
        <button type="button" onClick={() => comingSoon('Phòng họp mặt')} className="grid flex-1 place-items-center text-muted transition-colors hover:bg-hover">Phòng họp mặt</button>
      </div>

      <div className="scroll-thin flex gap-2 overflow-x-auto p-4">
        <button
          type="button"
          onClick={() => fileInput.current?.click()}
          className="relative h-[200px] w-[112px] shrink-0 overflow-hidden rounded-xl bg-surface-2 text-left"
        >
          {user?.avatarUrl ? (
            <img src={user.avatarUrl} alt="" className="absolute inset-x-0 top-0 h-[155px] w-full object-cover" />
          ) : (
            <span className="absolute inset-x-0 top-0 grid h-[155px] place-items-center text-4xl font-semibold text-muted">
              {user?.displayName?.charAt(0)?.toUpperCase()}
            </span>
          )}
          <span className="absolute inset-x-0 bottom-0 grid h-[45px] place-items-center bg-surface pt-3 text-xs font-semibold">
            Tạo tin
          </span>
          <span className="absolute bottom-[30px] left-[41px] grid size-[30px] place-items-center rounded-full bg-brand ring-4 ring-surface">
            <Plus size={16} />
          </span>
        </button>
        <input ref={fileInput} type="file" accept="image/jpeg,image/png,image/webp" className="hidden" onChange={pickStory} aria-label="Chọn ảnh cho tin" />

        {groups.map((group) => {
          const profile = profiles[group.authorId]
          const cover = group.items[0]
          return (
            <button
              key={group.authorId}
              type="button"
              onClick={() => setViewing(group)}
              className="group relative h-[200px] w-[112px] shrink-0 overflow-hidden rounded-xl text-left"
            >
              <img src={cover.media?.url} alt="" className="absolute inset-0 size-full object-cover transition-transform duration-300 group-hover:scale-105" />
              <span className="absolute inset-0 bg-linear-to-b from-black/30 via-transparent to-black/75" />
              <UserAvatar name={profile?.displayName} src={profile?.avatarUrl} size={36} className="absolute top-2 left-2 ring-3 ring-brand" />
              <span className="absolute inset-x-2 bottom-2 line-clamp-2 text-xs font-semibold">{profile?.displayName ?? 'Người dùng'}</span>
            </button>
          )
        })}
      </div>

      {error && <p role="alert" className="px-5 pb-4 text-xs text-red-400">{error}</p>}

      {draft && <StoryCreateDialog draft={draft} onCreated={finishDraft} onClose={closeDraft} />}

      {viewing && (
        <StoryViewer
          group={viewing}
          profile={profiles[viewing.authorId]}
          isOwner={viewing.authorId === user?.id}
          onDelete={removeStory}
          onClose={() => setViewing(null)}
        />
      )}
    </section>
  )
}

export default StoryBar
