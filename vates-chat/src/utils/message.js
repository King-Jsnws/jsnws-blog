export const ROLE_LABELS = {
  owner: '站长',
  admin: '管理员',
  member: '成员'
}

export function messagePreview(message) {
  if (!message) return ''
  if (message.revoked) return '消息已撤回'
  if (message.type === 'image') return '[图片]'
  if (message.type === 'file') return `[文件] ${message.attachment?.name || ''}`
  if (message.type === 'code') return `[代码] ${(message.content || '').trim().slice(0, 32)}`
  if (message.type === 'sticker') return `[贴纸] ${message.content || ''}`
  if (message.type === 'poll') return `[投票] ${message.poll?.question || message.content || ''}`
  if (message.type === 'share') {
    const share = message.share || {}
    const label = share.kind === 'note' ? '说说' : share.kind === 'link' ? '友链' : '文章'
    return `[分享·${label}] ${share.title || message.content || ''}`
  }
  const text = (message.content || '')
    .replace(/```[\s\S]*?```/g, '[代码]')
    .replace(/[#>*`_[\]!]/g, '')
    .replace(/\n+/g, ' ')
    .trim()
  return text.length > 42 ? `${text.slice(0, 42)}…` : text
}

export function isSameDay(a, b) {
  const first = new Date(a)
  const second = new Date(b)
  return (
    first.getFullYear() === second.getFullYear() &&
    first.getMonth() === second.getMonth() &&
    first.getDate() === second.getDate()
  )
}
