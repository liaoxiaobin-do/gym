export const scheduleStatusMap: Record<string, { label: string; type: 'success' | 'info' | 'warning' | 'danger' }> = {
  OPEN: { label: '报名中', type: 'success' },
  CLOSED: { label: '已停报', type: 'warning' },
  CANCELLED: { label: '已取消', type: 'danger' },
}

export const bookingStatusMap: Record<string, { label: string; type: 'success' | 'info' | 'warning' | 'danger' }> = {
  CONFIRMED: { label: '已报名', type: 'success' },
  WAITLISTED: { label: '候补中', type: 'warning' },
  CANCELLED: { label: '已取消', type: 'info' },
  ATTENDED: { label: '已参加', type: 'success' },
}

export const roleLabelMap: Record<string, string> = {
  ADMIN: '管理员',
  COACH: '教练',
  MEMBER: '会员',
}

export function formatDateTime(value?: string) {
  if (!value) return '—'
  return value.replace('T', ' ').slice(0, 16)
}

export function formatDate(value?: string) {
  if (!value) return '—'
  return value.slice(0, 10)
}

export function toInputDateTime(value: Date) {
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${value.getFullYear()}-${pad(value.getMonth() + 1)}-${pad(value.getDate())}T${pad(value.getHours())}:${pad(value.getMinutes())}:00`
}
