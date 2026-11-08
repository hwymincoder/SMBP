import * as reactionApi from '@/api/reactionApi'
import { EMPTY_REACTIONS } from '@/utils/feed'

export async function hydrateComments(comments) {
  const targets = comments
    .filter((comment) => !comment.deleted)
    .map((comment) => ({ targetType: 'COMMENT', targetId: comment.id }))
  const summaries = targets.length === 0
    ? []
    : await reactionApi.getReactionSummary(targets).then(({ data }) => data).catch(() => [])
  const byId = Object.fromEntries(summaries.map((summary) => [summary.targetId, summary]))
  return comments.map((comment) => ({ ...comment, reactions: byId[comment.id] ?? EMPTY_REACTIONS }))
}
