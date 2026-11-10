const MENTION_QUERY = /(?:^|\s)@([^@\n]{0,40})$/u

const escapeRegExp = (value) => value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')

export function normalizeName(value) {
  return (value ?? '')
    .normalize('NFD')
    .replace(/\p{M}/gu, '')
    .replace(/đ/gi, 'd')
    .toLowerCase()
}

export function mentionQueryAt(text, caret) {
  const match = MENTION_QUERY.exec(text.slice(0, caret))
  if (!match) {
    return null
  }
  return { query: match[1], start: caret - match[1].length - 1, end: caret }
}

export function insertMention(text, range, name) {
  const mention = `@${name} `
  return {
    text: text.slice(0, range.start) + mention + text.slice(range.end),
    caret: range.start + mention.length,
  }
}

export function mentionedIds(text, mentions) {
  return [...new Set(mentions.filter((person) => text.includes(`@${person.name}`)).map((person) => person.id))]
}

export function splitMentions(content, people) {
  const named = people.filter((person) => person.displayName)
  if (!content || named.length === 0) {
    return [content ?? '']
  }
  const byName = new Map(named.map((person) => [person.displayName, person]))
  const names = [...byName.keys()].sort((a, b) => b.length - a.length).map(escapeRegExp)
  return content
    .split(new RegExp(`(@(?:${names.join('|')}))`, 'u'))
    .filter(Boolean)
    .map((part) => (part.startsWith('@') && byName.get(part.slice(1))) || part)
}
