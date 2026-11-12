import { useState } from 'react'
import { Dialog } from 'radix-ui'
import * as mediaApi from '@/api/mediaApi'
import * as storyApi from '@/api/storyApi'
import VisibilitySelect from '@/components/common/VisibilitySelect'
import { Button } from '@/components/ui/button'
import { STORY_VISIBILITY } from '@/data/visibility'
import { getErrorMessage } from '@/utils/apiError'

function StoryCreateDialog({ draft, onCreated, onClose }) {
  const [caption, setCaption] = useState('')
  const [visibility, setVisibility] = useState('FRIENDS')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState(null)

  const submit = async (event) => {
    event.preventDefault()
    setSaving(true)
    setError(null)
    try {
      const { data } = await mediaApi.uploadMedia(draft.file)
      await storyApi.createStory({ caption: caption.trim() || undefined, mediaId: data.mediaId, visibility })
      await onCreated()
    } catch (createError) {
      setError(getErrorMessage(createError))
      setSaving(false)
    }
  }

  return (
    <Dialog.Root open onOpenChange={(open) => !open && !saving && onClose()}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 z-50 bg-black/50 animate-in fade-in" />
        <Dialog.Content className="fixed top-1/2 left-1/2 z-50 max-h-[calc(100vh-32px)] w-[calc(100%-32px)] max-w-sm -translate-x-1/2 -translate-y-1/2 overflow-y-auto pop animate-in fade-in zoom-in-95 p-5">
          <Dialog.Title className="text-base font-semibold">Tạo tin</Dialog.Title>
          <Dialog.Description className="mt-1 text-sm text-muted">Tin tự biến mất sau 24 giờ.</Dialog.Description>
          <form onSubmit={submit} className="mt-4 flex flex-col gap-3">
            <img src={draft.url} alt="Ảnh của tin" className="mx-auto aspect-9/16 h-64 rounded-2xl bg-app object-cover" />
            <textarea
              value={caption}
              onChange={(event) => setCaption(event.target.value)}
              rows={2}
              maxLength={500}
              readOnly={saving}
              aria-label="Chú thích của tin"
              placeholder="Thêm chú thích..."
              className="w-full resize-none rounded-lg bg-surface-2 p-3 text-sm text-ink outline-none placeholder:text-muted"
            />
            <VisibilitySelect value={visibility} onChange={setVisibility} options={STORY_VISIBILITY} label="Ai xem được tin" disabled={saving} className="self-start" />
            {error && <p role="alert" className="text-sm text-danger">{error}</p>}
            <div className="flex justify-end gap-2">
              <Button type="button" variant="secondary" disabled={saving} onClick={onClose}>Hủy</Button>
              <Button type="submit" disabled={saving}>{saving ? 'Đang đăng...' : 'Đăng tin'}</Button>
            </div>
          </form>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}

export default StoryCreateDialog
