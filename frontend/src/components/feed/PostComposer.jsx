import { useRef, useState } from 'react'
import { Image as ImageIcon, Smile, Video } from 'lucide-react'
import * as mediaApi from '@/api/mediaApi'
import * as postApi from '@/api/postApi'
import useAuthStore from '@/store/authSlice'
import UserAvatar from '@/components/common/UserAvatar'
import VisibilitySelect from '@/components/common/VisibilitySelect'
import { Button } from '@/components/ui/button'
import useImagePicker from '@/hooks/useImagePicker'
import { comingSoon } from '@/store/toastSlice'
import { getErrorMessage } from '@/utils/apiError'
import { MAX_POST_IMAGES } from '@/utils/media'
import ImagePreviews from './ImagePreviews'

const actionClass = 'flex h-9 items-center gap-2 rounded-lg px-2.5 text-sm font-semibold text-muted transition-colors hover:bg-hover hover:text-ink'

function PostComposer({ inputRef, onCreated }) {
  const user = useAuthStore((s) => s.user)
  const [content, setContent] = useState('')
  const [visibility, setVisibility] = useState('PUBLIC')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState(null)
  const fileInput = useRef(null)
  const picker = useImagePicker({ max: MAX_POST_IMAGES, tooManyMessage: `Mỗi bài viết có tối đa ${MAX_POST_IMAGES} ảnh.` })
  const { images } = picker
  const message = error ?? picker.error

  const canSubmit = !submitting && (content.trim() || images.length > 0)

  const submit = async (event) => {
    event.preventDefault()
    if (!canSubmit) {
      return
    }
    setSubmitting(true)
    setError(null)
    try {
      const uploaded = await Promise.all(images.map((image) => mediaApi.uploadMedia(image.file)))
      const { data } = await postApi.createPost({
        content: content.trim(),
        visibility,
        mediaIds: uploaded.map((result) => result.data.mediaId),
      })
      picker.clear()
      setContent('')
      onCreated(data)
    } catch (submitError) {
      setError(getErrorMessage(submitError))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form onSubmit={submit} className="card overflow-hidden">
      <div className="flex items-start gap-3 p-4 pb-3">
        <UserAvatar name={user?.displayName} src={user?.avatarUrl} size={44} />
        <textarea
          ref={inputRef}
          value={content}
          onChange={(event) => setContent(event.target.value)}
          rows={1}
          maxLength={5000}
          disabled={submitting}
          aria-label="Nội dung bài viết"
          placeholder={`Bạn đang nghĩ gì, ${user?.displayName ?? ''}?`}
          className="field-sizing-content max-h-60 min-h-11 flex-1 resize-none rounded-2xl bg-surface-2 px-4 py-[11px] text-[15px] leading-[22px] text-ink outline-none transition-colors placeholder:text-muted hover:bg-hover focus:bg-surface-2 disabled:opacity-60"
        />
      </div>

      <ImagePreviews items={images} onRemove={picker.remove} className="px-4 pb-3" />

      {message && <p role="alert" className="px-4 pb-3 text-xs text-danger">{message}</p>}

      <div className="mx-3 flex flex-wrap items-center gap-1 border-t border-line py-2">
        <button type="button" onClick={() => comingSoon('Phát trực tiếp')} className={actionClass}>
          <Video size={19} className="text-rose-500" /> <span className="hidden sm:inline">Trực tiếp</span>
        </button>
        <button type="button" onClick={() => fileInput.current?.click()} className={actionClass}>
          <ImageIcon size={19} className="text-emerald-500" /> <span className="hidden sm:inline">Ảnh/video</span>
        </button>
        <button type="button" onClick={() => comingSoon('Cảm xúc/hoạt động')} className={actionClass}>
          <Smile size={19} className="text-amber-500" /> <span className="hidden sm:inline">Cảm xúc</span>
        </button>
        <input ref={fileInput} type="file" multiple accept="image/jpeg,image/png,image/webp" className="hidden" onChange={picker.pick} aria-label="Chọn ảnh" />
        <VisibilitySelect value={visibility} onChange={setVisibility} className="ml-auto" />
        <Button type="submit" size="sm" className="h-9 px-4" disabled={!canSubmit}>{submitting ? 'Đang đăng...' : 'Đăng'}</Button>
      </div>
    </form>
  )
}

export default PostComposer
