import { useState } from 'react'
import { DropdownMenu } from 'radix-ui'
import { Check, Ellipsis, UserPlus, X } from 'lucide-react'
import ConfirmDialog from '@/components/common/ConfirmDialog'
import { Button } from '@/components/ui/button'
import useFriendStore from '@/store/friendSlice'
import { getErrorMessage } from '@/utils/apiError'

function RelationshipActions({ userId, relationship, onChanged, size }) {
  const send = useFriendStore((s) => s.send)
  const accept = useFriendStore((s) => s.accept)
  const decline = useFriendStore((s) => s.decline)
  const cancel = useFriendStore((s) => s.cancel)
  const unfriend = useFriendStore((s) => s.unfriend)
  const block = useFriendStore((s) => s.block)
  const unblock = useFriendStore((s) => s.unblock)
  const [busy, setBusy] = useState(false)
  const [confirm, setConfirm] = useState(null)
  const [error, setError] = useState(null)

  if (!relationship || relationship.status === 'SELF') {
    return null
  }

  const run = async (action) => {
    setConfirm(null)
    setBusy(true)
    setError(null)
    try {
      await action()
      onChanged?.()
    } catch (actionError) {
      setError(getErrorMessage(actionError))
    } finally {
      setBusy(false)
    }
  }

  const { status, requestId, blockedByMe } = relationship

  return (
    <div className="flex flex-col items-end gap-1">
      <div className="flex flex-wrap items-center justify-end gap-2">
        {status === 'NONE' && (
          <Button size={size} disabled={busy} onClick={() => run(() => send(userId))}><UserPlus size={15} /> Kết bạn</Button>
        )}
        {status === 'OUTGOING' && (
          <Button size={size} variant="secondary" disabled={busy} onClick={() => run(() => cancel(requestId))}><X size={15} /> Hủy lời mời</Button>
        )}
        {status === 'INCOMING' && (
          <>
            <Button size={size} disabled={busy} onClick={() => run(() => accept(requestId))}><Check size={15} /> Chấp nhận</Button>
            <Button size={size} variant="secondary" disabled={busy} onClick={() => run(() => decline(requestId))}>Từ chối</Button>
          </>
        )}
        {status === 'FRIENDS' && (
          <Button size={size} variant="secondary" disabled={busy} onClick={() => setConfirm('unfriend')}><Check size={15} /> Bạn bè</Button>
        )}
        {status === 'BLOCKED' && blockedByMe && (
          <Button size={size} variant="secondary" disabled={busy} onClick={() => run(() => unblock(userId))}>Bỏ chặn</Button>
        )}
        {status !== 'BLOCKED' && (
          <DropdownMenu.Root>
            <DropdownMenu.Trigger aria-label="Tùy chọn khác" className="grid size-8 place-items-center rounded-lg bg-white/10 outline-none hover:bg-white/15">
              <Ellipsis size={16} />
            </DropdownMenu.Trigger>
            <DropdownMenu.Portal>
              <DropdownMenu.Content align="end" className="z-40 min-w-36 rounded-lg border border-line bg-surface p-1 shadow-xl text-sm">
                <DropdownMenu.Item onSelect={() => setConfirm('block')} className="cursor-pointer rounded-lg px-3 py-2 text-red-400 outline-none data-highlighted:bg-white/10">
                  Chặn
                </DropdownMenu.Item>
              </DropdownMenu.Content>
            </DropdownMenu.Portal>
          </DropdownMenu.Root>
        )}
      </div>
      {error && <p role="alert" className="text-xs text-red-400">{error}</p>}

      <ConfirmDialog
        open={confirm === 'unfriend'}
        title="Hủy kết bạn?"
        description="Bài viết của hai người sẽ bị xóa khỏi bảng tin của nhau."
        confirmLabel="Hủy kết bạn"
        onConfirm={() => run(() => unfriend(userId))}
        onCancel={() => setConfirm(null)}
      />
      <ConfirmDialog
        open={confirm === 'block'}
        title="Chặn người này?"
        description="Hai người sẽ không còn là bạn bè, không thể gửi lời mời và không thấy bài viết của nhau."
        confirmLabel="Chặn"
        onConfirm={() => run(() => block(userId))}
        onCancel={() => setConfirm(null)}
      />
    </div>
  )
}

export default RelationshipActions
