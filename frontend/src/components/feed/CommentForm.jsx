import { useLayoutEffect, useRef, useState } from 'react'
import { Image as ImageIcon, SendHorizontal } from 'lucide-react'
import * as mediaApi from '@/api/mediaApi'
import UserAvatar from '@/components/common/UserAvatar'
import useImagePicker from '@/hooks/useImagePicker'
import useMentionSuggestions from '@/hooks/useMentionSuggestions'
import useAuthStore from '@/store/authSlice'
import { getErrorMessage } from '@/utils/apiError'
import { MAX_COMMENT_IMAGES } from '@/utils/media'
import { insertMention, mentionQueryAt, mentionedIds } from '@/utils/mentions'
import { cn } from '@/lib/utils'
import ImagePreviews from './ImagePreviews'

const MAX_COMMENT_LENGTH = 2000

function CommentForm({ placeholder, autoFocus, initialText = '', initialMentions = [], allowEmpty = false, allowImages = true, onSubmit, onCancel }) {
  const user = useAuthStore((s) => s.user)
  const [content, setContent] = useState(initialText)
  const [mentions, setMentions] = useState(initialMentions)
  const [range, setRange] = useState(null)
  const [highlighted, setHighlighted] = useState(0)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState(null)
  const input = useRef(null)
  const fileInput = useRef(null)
  const pendingCaret = useRef(null)
  const picker = useImagePicker({ max: MAX_COMMENT_IMAGES, tooManyMessage: `Mỗi bình luận có tối đa ${MAX_COMMENT_IMAGES} ảnh.` })
  const suggestions = useMentionSuggestions(range?.query ?? null)
  const suggesting = range !== null && suggestions.length > 0
  const active = Math.min(highlighted, suggestions.length - 1)
  const canSubmit = !saving && (content.trim() || picker.images.length > 0 || allowEmpty)

  useLayoutEffect(() => {
    if (pendingCaret.current !== null && input.current) {
      input.current.focus()
      input.current.setSelectionRange(pendingCaret.current, pendingCaret.current)
      pendingCaret.current = null
    }
  }, [content])

  const syncRange = (text, caret) => {
    const next = mentionQueryAt(text, caret)
    setRange(next)
    if (next?.query !== range?.query) {
      setHighlighted(0)
    }
  }

  const change = (event) => {
    setContent(event.target.value)
    syncRange(event.target.value, event.target.selectionStart)
  }

  const choose = (person) => {
    const next = insertMention(content, range, person.displayName)
    setContent(next.text)
    setMentions([...mentions, { id: person.id, name: person.displayName }])
    setRange(null)
    pendingCaret.current = next.caret
  }

  const keyDown = (event) => {
    if (suggesting && event.key === 'ArrowDown') {
      event.preventDefault()
      setHighlighted((active + 1) % suggestions.length)
    } else if (suggesting && event.key === 'ArrowUp') {
      event.preventDefault()
      setHighlighted((active - 1 + suggestions.length) % suggestions.length)
    } else if (suggesting && (event.key === 'Enter' || event.key === 'Tab')) {
      event.preventDefault()
      choose(suggestions[active])
    } else if (event.key === 'Escape' && range !== null) {
      setRange(null)
    } else if (event.key === 'Escape' && onCancel) {
      onCancel()
    }
  }

  const submit = async (event) => {
    event.preventDefault()
    if (!canSubmit) {
      return
    }
    setSaving(true)
    setError(null)
    try {
      const uploaded = await Promise.all(picker.images.map((image) => mediaApi.uploadMedia(image.file)))
      const text = content.trim()
      await onSubmit({
        content: text,
        mentionedUserIds: mentionedIds(text, mentions),
        media: uploaded.map(({ data }) => ({ mediaId: data.mediaId, url: data.url, mediaType: 'IMAGE' })),
      })
      setContent('')
      setMentions([])
      setRange(null)
      picker.clear()
    } catch (submitError) {
      setError(getErrorMessage(submitError))
    } finally {
      setSaving(false)
    }
  }

  const message = error ?? picker.error

  return (
    <form onSubmit={submit}>
      <div className="flex items-center gap-2">
        {!onCancel && <UserAvatar name={user?.displayName} src={user?.avatarUrl} size={32} />}
        <div className="relative flex h-9 min-w-0 flex-1 items-center rounded-[20px] bg-surface-2 pr-1 pl-4">
          {suggesting && (
            <ul role="listbox" aria-label="Gợi ý nhắc tên" className="absolute bottom-full left-0 z-20 mb-1 w-64 max-w-full rounded-lg border border-line bg-surface p-1 shadow-xl">
              {suggestions.map((person, index) => (
                <li key={person.id} role="option" aria-selected={index === active}>
                  <button
                    type="button"
                    onMouseDown={(event) => event.preventDefault()}
                    onClick={() => choose(person)}
                    className={cn('flex w-full items-center gap-2 rounded-md p-1.5 text-left text-sm', index === active && 'bg-hover')}
                  >
                    <UserAvatar name={person.displayName} src={person.avatarUrl} size={28} />
                    <span className="min-w-0 truncate">{person.displayName}</span>
                  </button>
                </li>
              ))}
            </ul>
          )}
          <input
            ref={input}
            value={content}
            onChange={change}
            onKeyDown={keyDown}
            onClick={(event) => syncRange(content, event.target.selectionStart)}
            onBlur={() => setRange(null)}
            placeholder={placeholder}
            aria-label={placeholder}
            autoFocus={autoFocus}
            readOnly={saving}
            maxLength={MAX_COMMENT_LENGTH}
            className="min-w-0 flex-1 bg-transparent text-xs text-ink outline-none placeholder:text-muted"
          />
          {allowImages && (
            <>
              <button type="button" aria-label="Thêm ảnh vào bình luận" onClick={() => fileInput.current?.click()} className="rounded-full p-1.5 text-muted hover:bg-hover hover:text-ink">
                <ImageIcon size={15} />
              </button>
              <input ref={fileInput} type="file" multiple accept="image/jpeg,image/png,image/webp" className="hidden" onChange={picker.pick} aria-label="Chọn ảnh cho bình luận" />
            </>
          )}
          <button type="submit" aria-label="Gửi bình luận" disabled={!canSubmit} className="rounded-full p-1.5 text-brand hover:bg-hover disabled:text-muted disabled:hover:bg-transparent">
            <SendHorizontal size={15} />
          </button>
        </div>
      </div>
      <ImagePreviews items={picker.images} onRemove={picker.remove} className={cn('mt-2 max-w-60', !onCancel && 'ml-10')} />
      {message && <p role="alert" className={cn('mt-1 text-xs text-red-400', !onCancel && 'pl-10')}>{message}</p>}
      {onCancel && <button type="button" onClick={onCancel} className="mt-1 pl-3 text-[10px] font-semibold text-muted hover:underline">Hủy</button>}
    </form>
  )
}

export default CommentForm
