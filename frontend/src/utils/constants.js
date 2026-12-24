export const EQUIPMENT_STATUS = {
  AVAILABLE: { label: '可借', type: 'success', color: '#22c55e' },
  PENDING_PICKUP: { label: '待领用', type: 'warning', color: '#f59e0b' },
  BORROWED: { label: '借出', type: 'primary', color: '#3b82f6' },
  MAINTENANCE: { label: '维修中', type: 'danger', color: '#ef4444' },
  DISABLED: { label: '停用', type: 'info', color: '#94a3b8' },
  SCRAPPED: { label: '报废', type: 'info', color: '#64748b' }
}
export const BORROW_STATUS = {
  PENDING_APPROVAL: { label: '待审批', type: 'warning', color: '#f59e0b' },
  REJECTED: { label: '已驳回', type: 'danger', color: '#ef4444' },
  APPROVED_PENDING_PICKUP: { label: '待领用', type: 'primary', color: '#06b6d4' },
  BORROWED: { label: '借出中', type: 'primary', color: '#3b82f6' },
  RENEW_PENDING: { label: '续借待审批', type: 'warning', color: '#f97316' },
  RETURN_PENDING: { label: '归还待验收', type: 'warning', color: '#eab308' },
  RETURNED: { label: '已归还', type: 'success', color: '#22c55e' },
  OVERDUE: { label: '已逾期', type: 'danger', color: '#dc2626' },
  CANCELLED: { label: '已取消', type: 'info', color: '#94a3b8' }
}
export const REPAIR_STATUS = {
  PENDING: { label: '待派单', type: 'warning', color: '#f59e0b' },
  PROCESSING: { label: '维修中', type: 'primary', color: '#3b82f6' },
  FINISHED: { label: '已完成', type: 'success', color: '#22c55e' },
  SCRAP_PENDING: { label: '报废待审批', type: 'danger', color: '#f97316' },
  SCRAPPED: { label: '已报废', type: 'info', color: '#64748b' }
}
export const ROLES = {
  SYSTEM_ADMIN: '系统管理员',
  LAB_ADMIN: '实验室管理员',
  BORROWER: '学生借用者'
}
export const CATEGORIES = ['电子测量', '嵌入式', '计算机', '网络设备', '机械加工', '光学仪器', '化学分析', '其他']
export function statusMeta(map, code) { return map[code] || { label: code || '-', type: 'info', color: '#94a3b8' } }
export function fmtDate(v) {
  if (!v) return '-'
  const d = new Date(v)
  if (isNaN(d)) return String(v).slice(0, 16).replace('T', ' ')
  const p = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`
}
export function fmtDay(v) { return fmtDate(v).slice(0, 10) }
export function fmtMoney(v) { return v == null ? '-' : '¥' + Number(v).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }
