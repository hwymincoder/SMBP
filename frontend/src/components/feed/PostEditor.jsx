import { useRef, useState } from 'react'
import { Image as ImageIcon } from 'lucide-react'
import * as mediaApi from '@/api/mediaApi'
import * as postApi from '@/api/postApi'
import VisibilitySelect from '@/components/common/VisibilitySelect'
import { Button } from '@/components/ui/button'
import useImagePicker from '@/hooks/useImagePicker'
import { getErrorMessage } from '@/utils/apiError'
import { MAX_POST_IMAGES } from '@/utils/media'
import ImagePreviews from './ImagePreviews'

function PostEditor({ post, onSaved, onCancel }) {
  const [content, setContent] = useState(post.content ?? '')
  const [visibility, setVisibility] = useState(post.visibility)
  const [kept, setKept] = useState(post.media)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState(null)
  const fileInput = useRef(null)
  const picker = useImagePicker({
    max: MAX_POST_IMAGES - kept.length,
    tooManyMessage: `Mỗi bài viết có tối đa ${MAX_POST_IMAGES} ảnh.`,
  })

  const canSave = !saving && (content.trim() || kept.length + picker.images.length > 0)

  const save = async () => {
    setSaving(true)
    setError(null)
    try {
      const uploaded = await Promise.all(picker.images.map((image) => mediaApi.uploadMedia(image.file)))
      const { data } = await postApi.updatePost(post.postId, {
        content: content.trim(),
        visibility,
        mediaIds: [...kept.map((item) => item.mediaId), ...uploaded.map((result) => result.data.mediaId)],
      })
      onSaved({ content: data.content, visibility: data.visibility, media: data.media })
    } catch (saveError) {
      setError(getErrorMessage(saveError))
      setSaving(false)
    }
  }

  const message = error ?? picker.error

  return (
    <div className="px-4 pt-3">
      <textarea
        value={content}
        onChange={(event) => setContent(event.target.value)}
        rows={3}
        maxLength={5000}
        readOnly={saving}
        aria-label="Sửa nội dung"
        className="field-sizing-content w-full resize-none rounded-lg bg-surface-2 p-3 leading-6 text-ink outline-none"
      />
      <ImagePreviews
        items={[...kept, ...picker.images]}
        onRemove={(item) => (item.file ? picker.remove(item) : setKept(kept.filter((image) => image !== item)))}
        className="mt-2"
      />
      {message && <p role="alert" className="mt-2 text-xs text-red-400">{message}</p>}
      <div className="mt-2 flex flex-wrap items-center gap-2">
        <button type="button" onClick={() => fileInput.current?.click()} className="flex h-8 items-center gap-2 rounded-lg px-2 text-sm font-semibold text-muted transition-colors hover:bg-hover">
          <ImageIcon size={18} className="text-green-500" /> Thêm ảnh
        </button>
        <input ref={fileInput} type="file" multiple accept="image/jpeg,image/png,image/webp" className="hidden" onChange={picker.pick} aria-label="Thêm ảnh vào bài viết" />
        <VisibilitySelect value={visibility} onChange={setVisibility} label="Sửa người xem bài viết" disabled={saving} />
        <div className="ml-auto flex gap-2">
          <Button size="sm" variant="secondary" onClick={onCancel}>Hủy</Button>
          <Button size="sm" onClick={save} disabled={!canSave}>{saving ? 'Đang lưu...' : 'Lưu'}</Button>
        </div>
      </div>
    </div>
  )
}

export default PostEditor
