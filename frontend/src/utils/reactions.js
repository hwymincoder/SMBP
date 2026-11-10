export const REACTIONS = [
  { type: 'LIKE', emoji: '👍', label: 'Thích' },
  { type: 'LOVE', emoji: '❤️', label: 'Yêu thích' },
  { type: 'HAHA', emoji: '😆', label: 'Haha' },
  { type: 'WOW', emoji: '😮', label: 'Wow' },
  { type: 'SAD', emoji: '😢', label: 'Buồn' },
  { type: 'ANGRY', emoji: '😠', label: 'Phẫn nộ' },
]

export function reactionOf(type) {
  return REACTIONS.find((reaction) => reaction.type === type) ?? null
}

export function topReactions(counts, limit = 3) {
  return Object.entries(counts)
    .filter(([, count]) => count > 0)
    .sort((a, b) => b[1] - a[1])
    .slice(0, limit)
    .map(([type]) => reactionOf(type))
    .filter(Boolean)
}

export function applyReaction(summary, next) {
  const counts = { ...summary.counts }
  const previous = summary.viewerReaction
  if (previous) {
    counts[previous] = Math.max(0, (counts[previous] ?? 0) - 1)
  }
  if (next) {
    counts[next] = (counts[next] ?? 0) + 1
  }
  return {
    counts,
    total: summary.total + (next ? 1 : 0) - (previous ? 1 : 0),
    viewerReaction: next,
  }
}
