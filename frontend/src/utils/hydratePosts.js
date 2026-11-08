import * as commentApi from '@/api/commentApi'
import * as reactionApi from '@/api/reactionApi'
import * as userApi from '@/api/userApi'
import { normalizeFeedItem } from '@/utils/feed'

async function loadAuthors(posts) {
  const ids = [...new Set(posts.map((post) => post.authorId))]
  const { data } = await userApi.getUsers(ids)
  return Object.fromEntries(data.profiles.map((profile) => [profile.id, profile]))
}

async function loadReactions(posts) {
  const targets = posts.map((post) => ({ targetType: 'POST', targetId: post.postId }))
  const { data } = await reactionApi.getReactionSummary(targets)
  return Object.fromEntries(data.map((summary) => [summary.targetId, summary]))
}

async function loadCommentCounts(posts) {
  const results = await Promise.allSettled(posts.map((post) => commentApi.getCommentCount(post.postId)))
  return Object.fromEntries(
    results.filter((result) => result.status === 'fulfilled').map((result) => [result.value.data.postId, result.value.data.count]),
  )
}

export async function hydratePosts(posts) {
  if (posts.length === 0) {
    return []
  }
  const [authors, reactions, comments] = await Promise.all([
    loadAuthors(posts).catch(() => ({})),
    loadReactions(posts).catch(() => ({})),
    loadCommentCounts(posts),
  ])
  return posts.map((post) => {
    const author = authors[post.authorId]
    return normalizeFeedItem({
      ...post,
      author: author && { id: author.id, displayName: author.displayName, avatarUrl: author.avatarUrl },
      reactions: reactions[post.postId],
      commentCount: comments[post.postId],
    })
  })
}
