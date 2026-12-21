import { useState } from 'react'
import { Dialog } from 'radix-ui'
import FormField from '@/components/common/FormField'
import { Button } from '@/components/ui/button'
import useAuthStore from '@/store/authSlice'
import useProfileStore from '@/store/profileSlice'
import { getErrorMessage } from '@/utils/apiError'

function EditProfileDialog({ user, onClose }) {
  const updateProfile = useAuthStore((s) => s.updateProfile)
  const put = useProfileStore((s) => s.put)
  const [displayName, setDisplayName] = useState(user.displayName ?? '')
  const [bio, setBio] = useState(user.bio ?? '')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState(null)

  const submit = async (event) => {
    event.preventDefault()
    setSaving(true)
    setError(null)
    try {
      const updated = await updateProfile({ displayName: displayName.trim(), bio })
      put(updated)
      onClose()
    } catch (saveError) {
      setError(getErrorMessage(saveError))
    } finally {
      setSaving(false)
    }
  }

  return (
    <Dialog.Root open onOpenChange={(open) => !open && onClose()}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 z-50 bg-black/50 animate-in fade-in" />
        <Dialog.Content className="fixed top-1/2 left-1/2 z-50 w-[calc(100%-32px)] max-w-md -translate-x-1/2 -translate-y-1/2 pop animate-in fade-in zoom-in-95 p-5">
          <Dialog.Title className="text-base font-semibold">Chỉnh sửa hồ sơ</Dialog.Title>
          <Dialog.Description className="mt-1 text-sm text-muted">Tên và giới thiệu hiển thị với mọi người.</Dialog.Description>
          <form onSubmit={submit} className="mt-4 flex flex-col gap-4">
            <FormField label="Tên hiển thị" id="displayName" required maxLength={255} value={displayName} onChange={(event) => setDisplayName(event.target.value)} />
            <div>
              <label htmlFor="bio" className="mb-1 block text-sm font-medium text-ink">Giới thiệu</label>
              <textarea
                id="bio"
                value={bio}
                maxLength={500}
                rows={3}
                onChange={(event) => setBio(event.target.value)}
                className="w-full resize-none rounded-lg border border-line bg-surface-2 p-3 text-sm text-ink outline-none focus:border-brand"
              />
            </div>
            {error && <p role="alert" className="text-sm text-danger">{error}</p>}
            <div className="flex justify-end gap-2">
              <Button variant="secondary" onClick={onClose}>Hủy</Button>
              <Button type="submit" disabled={saving}>{saving ? 'Đang lưu...' : 'Lưu'}</Button>
            </div>
          </form>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}

export default EditProfileDialog
