export const EMPTY_REACTIONS = { counts: {}, total: 0, viewerReaction: null }

export function normalizeFeedItem(item) {
  return {
    ...item,
    author: item.author ?? { id: item.authorId, displayName: null, avatarUrl: null },
    reactions: item.reactions ?? EMPTY_REACTIONS,
    commentCount: item.commentCount ?? 0,
    source: item.source ?? null,
    reasons: item.reasons ?? [],
    socialContext: item.socialContext ?? null,
    seenBefore: item.seenBefore ?? false,
  }
}
