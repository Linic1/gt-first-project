// 演示数据层：模拟统一 API 契约的全部语义与状态机联动，持久化于 localStorage。
// 真实模式下不走这里；界面会明确标注“演示模式”，不冒充已连接后端。
import { buildSeed } from './seed.js'
import { EQUIPMENT_STATUS, BORROW_STATUS, REPAIR_STATUS, ROLES } from '../utils/constants.js'

const KEY = 'les_demo_db_v1'
let db = null
function load() {
  if (db) return db
  try {
    const raw = localStorage.getItem(KEY)
    db = raw ? JSON.parse(raw) : buildSeed()
  } catch { db = buildSeed() }
  save()
  return db
}
function save() { localStorage.setItem(KEY, JSON.stringify(db)) }
export function resetDemo() { db = buildSeed(); save(); return true }

const clone = v => JSON.parse(JSON.stringify(v))
const delay = (v, ms = 180) => new Promise(r => setTimeout(() => r(clone(v)), ms))
const fail = msg => Promise.reject(new Error(msg))
const nextId = () => ++load().seq
const now = () => new Date().toISOString()

export function currentDemoUser() {
  try { return JSON.parse(localStorage.getItem('les_user') || 'null') } catch { return null }
}
function me() { return currentDemoUser() || { id: 0, realName: '访客', roleCode: 'BORROWER' } }
function log(module, action, detail) {
  const d = load()
  d.logs.unshift({ id: nextId(), operatorName: me().realName, module, action, detail, ip: '127.0.0.1（演示）', createdAt: now() })
}
function notify(title, content, target = {}) {
  const d = load()
  d.notifications.unshift({ id: nextId(), targetRole: target.role || null, targetUserId: target.userId || null, title, content, read: false, createdAt: now() })
}
function page(list, { page = 1, size = 10 } = {}) {
  const total = list.length
  const start = (page - 1) * size
  return { records: clone(list.slice(start, start + size)), total, current: Number(page), size: Number(size) }
}
const kw = (v, k) => !k || String(v ?? '').toLowerCase().includes(String(k).toLowerCase())
function enrichLab(l) {
  const d = load()
  const eqs = d.equipment.filter(e => e.labId === l.id)
  return { ...l, equipmentCount: eqs.length, availableCount: eqs.filter(e => e.status === 'AVAILABLE').length, borrowedCount: eqs.filter(e => e.status === 'BORROWED').length }
}
function refreshOverdue() {
  const d = load(); let changed = false
  d.borrows.forEach(b => {
    if (['BORROWED', 'RENEW_PENDING'].includes(b.status) && new Date(b.expectedReturnAt) < new Date()) { b.status = 'OVERDUE'; changed = true }
  })
  if (changed) save()
}

export const demoApi = {
  // ---------- 认证 ----------
  async login({ username, password }) {
    const d = load()
    const u = d.users.find(x => x.username === username)
    if (!u || u.password !== password) return fail('用户名或密码错误（演示账号密码均为 123456）')
    if (u.status === 'DISABLED') return fail('账号已被停用，请联系系统管理员')
    const user = { id: u.id, username: u.username, realName: u.realName, roleCode: u.roleCode, roleName: u.roleName, phone: u.phone, email: u.email }
    log('系统', '登录', `${u.realName} 登录系统（演示模式）`); save()
    return delay({ token: 'demo-token-' + u.id + '-' + Date.now(), user })
  },
  async me() { const u = currentDemoUser(); return u ? delay(u) : fail('未登录') },
  async logout() { log('系统', '退出登录', `${me().realName} 退出登录`); save(); return delay(true) },
  async changePassword({ oldPassword, newPassword }) {
    const d = load(); const u = d.users.find(x => x.id === me().id)
    if (!u || u.password !== oldPassword) return fail('原密码不正确')
    u.password = newPassword; log('个人中心', '修改密码', '修改了登录密码'); save(); return delay(true)
  },
  async updateProfile(data) {
    const d = load(); const u = d.users.find(x => x.id === me().id)
    Object.assign(u, { realName: data.realName, phone: data.phone, email: data.email })
    log('个人中心', '修改资料', '更新个人资料'); save()
    return delay({ id: u.id, username: u.username, realName: u.realName, roleCode: u.roleCode, roleName: u.roleName, phone: u.phone, email: u.email })
  },

  // ---------- 仪表盘 / 统计 ----------
  async dashboardStats() {
    refreshOverdue(); const d = load()
    const eq = d.equipment
    return delay({
      equipmentTotal: eq.length,
      available: eq.filter(e => e.status === 'AVAILABLE').length,
      borrowed: eq.filter(e => e.status === 'BORROWED').length,
      maintenance: eq.filter(e => e.status === 'MAINTENANCE').length,
      pendingApproval: d.borrows.filter(b => b.status === 'PENDING_APPROVAL').length,
      overdue: d.borrows.filter(b => b.status === 'OVERDUE').length,
      repairPending: d.repairs.filter(r => ['PENDING', 'PROCESSING', 'SCRAP_PENDING'].includes(r.status)).length,
      lowStock: d.consumables.filter(c => c.stock <= c.warningThreshold).length,
      labTotal: d.laboratories.length,
      userTotal: d.users.length,
      borrowThisWeek: d.borrows.filter(b => Date.now() - new Date(b.applyAt) < 7 * 86400000).length,
      borrowLastWeek: d.borrows.filter(b => { const t = Date.now() - new Date(b.applyAt); return t >= 7 * 86400000 && t < 14 * 86400000 }).length,
      utilization: eq.length ? Math.round(eq.filter(e => ['BORROWED', 'PENDING_PICKUP'].includes(e.status)).length / eq.length * 100) : 0
    })
  },
  async dashboardCharts() {
    refreshOverdue(); const d = load()
    const days = [], counts = [], returns = []
    for (let i = 13; i >= 0; i--) {
      const date = new Date(Date.now() - i * 86400000)
      const key = date.toISOString().slice(0, 10)
      days.push(`${date.getMonth() + 1}/${date.getDate()}`)
      counts.push(d.borrows.filter(b => b.applyAt.slice(0, 10) === key).length)
      returns.push(d.borrows.filter(b => b.actualReturnAt && b.actualReturnAt.slice(0, 10) === key).length)
    }
    const statusDist = Object.keys(EQUIPMENT_STATUS).map(s => ({ name: EQUIPMENT_STATUS[s].label, value: d.equipment.filter(e => e.status === s).length, color: EQUIPMENT_STATUS[s].color })).filter(x => x.value > 0)
    const labUsage = d.laboratories.map(l => {
      const eqs = d.equipment.filter(e => e.labId === l.id)
      const used = eqs.filter(e => ['BORROWED', 'PENDING_PICKUP'].includes(e.status)).length
      return { name: l.name, total: eqs.length, used, rate: eqs.length ? Math.round(used / eqs.length * 100) : 0 }
    })
    const hotMap = {}
    d.borrows.forEach(b => { hotMap[b.equipmentName] = (hotMap[b.equipmentName] || 0) + 1 })
    const hot = Object.entries(hotMap).map(([name, value]) => ({ name, value })).sort((a, b) => b.value - a.value).slice(0, 6)
    return delay({ trend: { days, counts, returns }, statusDist, labUsage, hot })
  },
  async statsOverview() {
    refreshOverdue(); const d = load()
    const byStatus = (list, map) => Object.keys(map).map(s => ({ code: s, name: map[s].label, value: list.filter(x => x.status === s).length, color: map[s].color }))
    const byCategory = {}
    d.equipment.forEach(e => { byCategory[e.category] = (byCategory[e.category] || 0) + 1 })
    const byLab = d.laboratories.map(l => ({ name: l.name, value: d.equipment.filter(e => e.labId === l.id).length, borrowed: d.borrows.filter(b => b.labName === l.name).length }))
    const totalValue = d.equipment.reduce((s, e) => s + Number(e.originalValue || 0), 0)
    return delay({
      equipmentByStatus: byStatus(d.equipment, EQUIPMENT_STATUS),
      borrowByStatus: byStatus(d.borrows, BORROW_STATUS),
      repairByStatus: byStatus(d.repairs, REPAIR_STATUS),
      equipmentByCategory: Object.entries(byCategory).map(([name, value]) => ({ name, value })),
      byLab, totalValue,
      borrowTotal: d.borrows.length,
      returnedTotal: d.borrows.filter(b => b.status === 'RETURNED').length,
      overdueTotal: d.borrows.filter(b => b.status === 'OVERDUE').length,
      repairTotal: d.repairs.length,
      consumableTotal: d.consumables.length,
      lowStock: d.consumables.filter(c => c.stock <= c.warningThreshold).length
    })
  },

  // ---------- 设备 ----------
  async equipmentPage(params = {}) {
    const d = load()
    let list = d.equipment.filter(e =>
      (kw(e.name, params.keyword) || kw(e.code, params.keyword) || kw(e.brand, params.keyword) || kw(e.model, params.keyword)) &&
      (!params.status || e.status === params.status) &&
      (!params.labId || e.labId === Number(params.labId)) &&
      (!params.category || e.category === params.category))
    list = [...list].sort((a, b) => b.id - a.id)
    return delay(page(list, params))
  },
  async equipmentDetail(id) {
    const d = load(); const e = d.equipment.find(x => x.id === Number(id))
    if (!e) return fail('设备不存在')
    return delay({ ...e, borrowHistory: d.borrows.filter(b => b.equipmentId === e.id).sort((a, b) => b.id - a.id) })
  },
  async equipmentCreate(data) {
    const d = load()
    if (d.equipment.some(e => e.code === data.code)) return fail('设备编号已存在')
    const lab = d.laboratories.find(l => l.id === Number(data.labId))
    const e = { ...data, id: nextId(), labId: Number(data.labId), labName: lab?.name || '', status: data.status || 'AVAILABLE', createdAt: now() }
    d.equipment.unshift(e); log('设备台账', '新增设备', `新增 ${e.name}（${e.code}）`); save(); return delay(e)
  },
  async equipmentUpdate(id, data) {
    const d = load(); const e = d.equipment.find(x => x.id === Number(id))
    if (!e) return fail('设备不存在')
    const lab = d.laboratories.find(l => l.id === Number(data.labId))
    Object.assign(e, data, { labId: Number(data.labId), labName: lab?.name || e.labName })
    log('设备台账', '编辑设备', `编辑 ${e.name}（${e.code}）`); save(); return delay(e)
  },
  async equipmentDelete(id) {
    const d = load(); const e = d.equipment.find(x => x.id === Number(id))
    if (e && ['BORROWED', 'PENDING_PICKUP'].includes(e.status)) return fail('设备借出/待领用中，不能删除')
    d.equipment = d.equipment.filter(x => x.id !== Number(id))
    log('设备台账', '删除设备', `删除 ${e?.name}（${e?.code}）`); save(); return delay(true)
  },

  // ---------- 实验室 ----------
  async laboratories(params = {}) {
    const d = load()
    let list = d.laboratories.filter(l => kw(l.name, params.keyword) || kw(l.location, params.keyword)).map(enrichLab)
    return delay(params.page ? page(list, params) : list)
  },
  async laboratoryCreate(data) {
    const d = load(); const admin = d.users.find(u => u.id === Number(data.adminId))
    const l = { ...data, id: nextId(), adminId: Number(data.adminId) || null, adminName: admin?.realName || '', createdAt: now() }
    d.laboratories.push(l); log('实验室管理', '新增实验室', `新增 ${l.name}`); save(); return delay(enrichLab(l))
  },
  async laboratoryUpdate(id, data) {
    const d = load(); const l = d.laboratories.find(x => x.id === Number(id))
    const admin = d.users.find(u => u.id === Number(data.adminId))
    Object.assign(l, data, { adminId: Number(data.adminId) || null, adminName: admin?.realName || l.adminName })
    d.equipment.forEach(e => { if (e.labId === l.id) e.labName = l.name })
    log('实验室管理', '编辑实验室', `编辑 ${l.name}`); save(); return delay(enrichLab(l))
  },
  async laboratoryDelete(id) {
    const d = load()
    if (d.equipment.some(e => e.labId === Number(id))) return fail('该实验室下仍有设备，不能删除')
    const l = d.laboratories.find(x => x.id === Number(id))
    d.laboratories = d.laboratories.filter(x => x.id !== Number(id))
    log('实验室管理', '删除实验室', `删除 ${l?.name}`); save(); return delay(true)
  },

  // ---------- 用户 / 角色 ----------
  async users(params = {}) {
    const d = load()
    const list = d.users.filter(u => (kw(u.username, params.keyword) || kw(u.realName, params.keyword)) && (!params.roleCode || u.roleCode === params.roleCode))
      .map(({ password, ...rest }) => rest)
    return delay(params.page ? page(list, params) : list)
  },
  async roles() { return delay(load().roles) },
  async userCreate(data) {
    const d = load()
    if (d.users.some(u => u.username === data.username)) return fail('用户名已存在')
    const u = { ...data, id: nextId(), password: data.password || '123456', roleName: ROLES[data.roleCode] || data.roleCode, status: data.status || 'ENABLED', createdAt: now() }
    d.users.push(u); log('用户管理', '新增用户', `新增 ${u.realName}（${u.username}）`); save()
    const { password, ...rest } = u; return delay(rest)
  },
  async userUpdate(id, data) {
    const d = load(); const u = d.users.find(x => x.id === Number(id))
    const { password: newPwd, ...restData } = data
    Object.assign(u, restData, { roleName: ROLES[data.roleCode] || u.roleName })
    if (newPwd) u.password = newPwd
    log('用户管理', '编辑用户', `编辑 ${u.realName}（${u.username}）`); save()
    const { password, ...rest } = u; return delay(rest)
  },
  async userDelete(id) {
    const d = load()
    if (Number(id) === me().id) return fail('不能删除当前登录账号')
    const u = d.users.find(x => x.id === Number(id))
    d.users = d.users.filter(x => x.id !== Number(id))
    log('用户管理', '删除用户', `删除 ${u?.realName}`); save(); return delay(true)
  },
  async userResetPassword(id) {
    const d = load(); const u = d.users.find(x => x.id === Number(id))
    u.password = '123456'; log('用户管理', '重置密码', `重置 ${u.realName} 的密码为初始密码`); save(); return delay(true)
  },

  // ---------- 借用（状态机联动核心） ----------
  async borrowApply({ equipmentId, expectedReturnAt, purpose }) {
    const d = load(); const e = d.equipment.find(x => x.id === Number(equipmentId))
    if (!e) return fail('设备不存在')
    if (e.status !== 'AVAILABLE') return fail(`设备当前状态为「${EQUIPMENT_STATUS[e.status]?.label}」，不可申请借用`)
    if (d.borrows.some(b => b.equipmentId === e.id && b.borrowerId === me().id && ['PENDING_APPROVAL', 'APPROVED_PENDING_PICKUP'].includes(b.status))) return fail('你已有该设备的待处理申请')
    // 待审批不占用设备：设备状态保持 AVAILABLE
    const b = { id: nextId(), equipmentId: e.id, equipmentName: e.name, equipmentCode: e.code, labName: e.labName, borrowerId: me().id, borrowerName: me().realName, status: 'PENDING_APPROVAL', applyAt: now(), expectedReturnAt, actualReturnAt: null, pickupAt: null, purpose, approverName: '', remark: '', renewCount: 0, renewExpectedReturnAt: null, createdAt: now() }
    d.borrows.unshift(b)
    log('借用管理', '提交借用申请', `申请借用 ${e.name}（${e.code}）`)
    notify('新的借用申请待审批', `${me().realName} 申请借用 ${e.name}，请及时审批。`, { role: 'LAB_ADMIN' })
    save(); return delay(b)
  },
  async borrowMy(params = {}) {
    refreshOverdue(); const d = load()
    const list = d.borrows.filter(b => b.borrowerId === me().id && (!params.status || b.status === params.status) && (kw(b.equipmentName, params.keyword) || kw(b.equipmentCode, params.keyword)))
    return delay(params.page ? page(list, params) : list)
  },
  async borrowPage(params = {}) {
    refreshOverdue(); const d = load()
    const list = d.borrows.filter(b => (!params.status || b.status === params.status) && (kw(b.equipmentName, params.keyword) || kw(b.borrowerName, params.keyword) || kw(b.equipmentCode, params.keyword)))
    return delay(page(list, params))
  },
  async borrowAction(id, action, data = {}) {
    refreshOverdue(); const d = load()
    const b = d.borrows.find(x => x.id === Number(id))
    if (!b) return fail('借用记录不存在')
    const e = d.equipment.find(x => x.id === b.equipmentId)
    const setEq = s => { if (e) e.status = s }
    switch (action) {
      case 'approve':
        if (b.status !== 'PENDING_APPROVAL') return fail('仅待审批申请可审批')
        if (e && e.status !== 'AVAILABLE') return fail('设备已被占用，无法审批通过')
        b.status = 'APPROVED_PENDING_PICKUP'; b.approverName = me().realName; setEq('PENDING_PICKUP') // 审批通过锁定设备
        notify('借用审批通过', `${b.equipmentName} 已审批通过，请到${b.labName}领用。`, { userId: b.borrowerId }); break
      case 'reject':
        if (b.status !== 'PENDING_APPROVAL') return fail('仅待审批申请可驳回')
        b.status = 'REJECTED'; b.approverName = me().realName; b.remark = data.remark || ''
        notify('借用申请被驳回', `${b.equipmentName} 申请被驳回：${b.remark}`, { userId: b.borrowerId }); break
      case 'pickup':
        if (b.status !== 'APPROVED_PENDING_PICKUP') return fail('仅待领用记录可确认领用')
        b.status = 'BORROWED'; b.pickupAt = now(); setEq('BORROWED'); break
      case 'return-apply':
        if (!['BORROWED', 'OVERDUE', 'RENEW_PENDING'].includes(b.status)) return fail('当前状态不可登记归还')
        b.status = 'RETURN_PENDING'
        notify('归还待验收', `${b.borrowerName} 已登记归还 ${b.equipmentName}，请验收。`, { role: 'LAB_ADMIN' }); break
      case 'return-accept':
        if (b.status !== 'RETURN_PENDING') return fail('仅归还待验收记录可验收')
        b.status = 'RETURNED'; b.actualReturnAt = now(); b.remark = data.remark || b.remark
        if (data.damaged) { // 损坏转维修并生成维修单
          setEq('MAINTENANCE')
          d.repairs.unshift({ id: nextId(), equipmentId: b.equipmentId, equipmentName: b.equipmentName, equipmentCode: b.equipmentCode, labName: b.labName, reporterId: me().id, reporterName: me().realName, assigneeId: null, assigneeName: '', faultDescription: `归还验收发现损坏：${data.remark || '详见验收备注'}`, status: 'PENDING', source: 'RETURN_DAMAGED', result: '', createdAt: now(), finishedAt: null })
          notify('归还损坏转维修', `${b.equipmentName} 验收损坏，已生成维修工单。`, { role: 'LAB_ADMIN' })
        } else setEq('AVAILABLE')
        break
      case 'renew':
        if (!['BORROWED', 'OVERDUE'].includes(b.status)) return fail('仅借出中记录可申请续借')
        if (b.renewCount >= d.settings.maxRenewCount) return fail(`已达续借次数上限（${d.settings.maxRenewCount} 次）`)
        b.status = 'RENEW_PENDING'; b.renewExpectedReturnAt = data.expectedReturnAt
        notify('续借申请待审批', `${b.borrowerName} 申请续借 ${b.equipmentName}。`, { role: 'LAB_ADMIN' }); break
      case 'renew-approve':
        if (b.status !== 'RENEW_PENDING') return fail('仅续借待审批记录可审批')
        b.expectedReturnAt = b.renewExpectedReturnAt; b.renewCount += 1; b.renewExpectedReturnAt = null
        b.status = new Date(b.expectedReturnAt) < new Date() ? 'OVERDUE' : 'BORROWED'
        notify('续借审批通过', `${b.equipmentName} 续借通过，应还时间已更新。`, { userId: b.borrowerId }); break
      case 'renew-reject':
        if (b.status !== 'RENEW_PENDING') return fail('仅续借待审批记录可审批')
        b.renewExpectedReturnAt = null
        b.status = new Date(b.expectedReturnAt) < new Date() ? 'OVERDUE' : 'BORROWED'
        notify('续借申请被驳回', `${b.equipmentName} 续借申请被驳回。`, { userId: b.borrowerId }); break
      case 'cancel':
        if (!['PENDING_APPROVAL', 'APPROVED_PENDING_PICKUP'].includes(b.status)) return fail('当前状态不可取消')
        if (b.status === 'APPROVED_PENDING_PICKUP') setEq('AVAILABLE') // 释放锁定
        b.status = 'CANCELLED'; break
      default: return fail('未知操作')
    }
    log('借用管理', { approve: '审批通过', reject: '审批驳回', pickup: '确认领用', 'return-apply': '归还登记', 'return-accept': '归还验收', renew: '续借申请', 'renew-approve': '续借审批通过', 'renew-reject': '续借审批驳回', cancel: '取消申请' }[action], `${b.borrowerName} / ${b.equipmentName}（${b.equipmentCode}）`)
    save(); return delay(b)
  },

  // ---------- 维修 ----------
  async repairCreate({ equipmentId, faultDescription }) {
    const d = load(); const e = d.equipment.find(x => x.id === Number(equipmentId))
    if (!e) return fail('设备不存在')
    if (['SCRAPPED'].includes(e.status)) return fail('已报废设备不能报修')
    const r = { id: nextId(), equipmentId: e.id, equipmentName: e.name, equipmentCode: e.code, labName: e.labName, reporterId: me().id, reporterName: me().realName, assigneeId: null, assigneeName: '', faultDescription, status: 'PENDING', source: me().roleCode === 'BORROWER' ? 'BORROWER_REPORT' : 'ADMIN_REPORT', result: '', createdAt: now(), finishedAt: null }
    d.repairs.unshift(r); e.status = 'MAINTENANCE' // 报修即转维修中
    log('维修管理', '提交报修', `${e.name}：${faultDescription}`)
    notify('新的维修工单', `${e.name} 报修：${faultDescription}`, { role: 'LAB_ADMIN' })
    save(); return delay(r)
  },
  async repairPage(params = {}) {
    const d = load()
    const list = d.repairs.filter(r => (!params.status || r.status === params.status) && (kw(r.equipmentName, params.keyword) || kw(r.reporterName, params.keyword)))
    return delay(page(list, params))
  },
  async repairAction(id, action, data = {}) {
    const d = load(); const r = d.repairs.find(x => x.id === Number(id))
    if (!r) return fail('维修工单不存在')
    const e = d.equipment.find(x => x.id === r.equipmentId)
    switch (action) {
      case 'assign': {
        if (!['PENDING', 'PROCESSING'].includes(r.status)) return fail('当前状态不可派单')
        const a = d.users.find(u => u.id === Number(data.assigneeId))
        r.assigneeId = Number(data.assigneeId); r.assigneeName = a?.realName || ''; r.status = 'PROCESSING'
        if (e) e.status = 'MAINTENANCE'; break }
      case 'finish':
        if (!['PENDING', 'PROCESSING'].includes(r.status)) return fail('当前状态不可完成维修')
        r.status = 'FINISHED'; r.result = data.result || '维修完成'; r.finishedAt = now()
        if (e && e.status === 'MAINTENANCE') e.status = 'AVAILABLE' // 维修完成恢复可借
        notify('维修完成', `${r.equipmentName} 已维修完成，恢复可借。`, { userId: r.reporterId }); break
      case 'scrap-apply':
        if (!['PENDING', 'PROCESSING'].includes(r.status)) return fail('当前状态不可申请报废')
        r.status = 'SCRAP_PENDING'
        notify('报废申请待审批', `${r.equipmentName} 提交了报废申请。`, { role: 'SYSTEM_ADMIN' }); break
      case 'scrap-approve':
        if (r.status !== 'SCRAP_PENDING') return fail('仅报废待审批工单可审批')
        r.status = 'SCRAPPED'; r.result = data.result || '报废审批通过'; r.finishedAt = now()
        if (e) e.status = 'SCRAPPED'; break
      case 'scrap-reject':
        if (r.status !== 'SCRAP_PENDING') return fail('仅报废待审批工单可审批')
        r.status = 'PROCESSING'; break
      default: return fail('未知操作')
    }
    log('维修管理', { assign: '派单', finish: '完成维修', 'scrap-apply': '报废申请', 'scrap-approve': '报废审批通过', 'scrap-reject': '报废审批驳回' }[action], `${r.equipmentName}（${r.equipmentCode}）`)
    save(); return delay(r)
  },

  // ---------- 耗材 ----------
  async consumables(params = {}) {
    const d = load()
    const list = d.consumables.filter(c => (kw(c.name, params.keyword) || kw(c.spec, params.keyword)) && (!params.labId || c.labId === Number(params.labId)))
    return delay(params.page ? page(list, params) : list)
  },
  async consumableCreate(data) {
    const d = load(); const lab = d.laboratories.find(l => l.id === Number(data.labId))
    const c = { ...data, id: nextId(), labId: Number(data.labId), labName: lab?.name || '', stock: Number(data.stock) || 0, warningThreshold: Number(data.warningThreshold) || 0, createdAt: now() }
    d.consumables.unshift(c); log('耗材管理', '新增耗材', `新增 ${c.name}`); save(); return delay(c)
  },
  async consumableUpdate(id, data) {
    const d = load(); const c = d.consumables.find(x => x.id === Number(id))
    const lab = d.laboratories.find(l => l.id === Number(data.labId))
    Object.assign(c, data, { labId: Number(data.labId), labName: lab?.name || c.labName, stock: Number(data.stock), warningThreshold: Number(data.warningThreshold) })
    log('耗材管理', '编辑耗材', `编辑 ${c.name}`); save(); return delay(c)
  },
  async consumableDelete(id) {
    const d = load(); const c = d.consumables.find(x => x.id === Number(id))
    d.consumables = d.consumables.filter(x => x.id !== Number(id))
    log('耗材管理', '删除耗材', `删除 ${c?.name}`); save(); return delay(true)
  },
  async consumableFlow(id, type, { quantity, remark }) {
    const d = load(); const c = d.consumables.find(x => x.id === Number(id))
    if (!c) return fail('耗材不存在')
    const qty = Number(quantity)
    if (!qty || qty <= 0) return fail('数量必须大于 0')
    if (type === 'out' && qty > c.stock) return fail(`库存不足：当前库存 ${c.stock} ${c.unit}，无法出库 ${qty}`)
    const before = c.stock
    c.stock = type === 'in' ? c.stock + qty : c.stock - qty
    d.flows.unshift({ id: nextId(), consumableId: c.id, consumableName: c.name, type: type.toUpperCase(), quantity: qty, beforeStock: before, afterStock: c.stock, operatorName: me().realName, remark: remark || '', createdAt: now() })
    log('耗材管理', type === 'in' ? '耗材入库' : '耗材出库', `${c.name} ${type === 'in' ? '入库' : '出库'} ${qty} ${c.unit}，库存 ${before} → ${c.stock}`)
    if (c.stock <= c.warningThreshold) notify('耗材低库存预警', `${c.name} 库存仅剩 ${c.stock} ${c.unit}，低于预警阈值。`, { role: 'LAB_ADMIN' })
    save(); return delay(c)
  },
  async consumableFlows(params = {}) {
    const d = load()
    const list = d.flows.filter(f => kw(f.consumableName, params.keyword) && (!params.type || f.type === params.type))
    return delay(page(list, params))
  },
  async consumableWarnings() {
    const d = load()
    return delay(d.settings.warningEnabled ? d.consumables.filter(c => c.stock <= c.warningThreshold) : [])
  },

  // ---------- 公告 ----------
  async announcements(params = {}) {
    const d = load()
    const list = [...d.announcements].filter(a => kw(a.title, params.keyword))
      .sort((a, b) => (b.pinned - a.pinned) || (b.id - a.id))
    return delay(params.page ? page(list, params) : list)
  },
  async announcementCreate(data) {
    const d = load()
    const a = { ...data, id: nextId(), publisherName: me().realName, pinned: !!data.pinned, createdAt: now() }
    d.announcements.unshift(a); log('公告管理', '发布公告', `发布《${a.title}》`)
    notify('新公告', a.title, {}); save(); return delay(a)
  },
  async announcementUpdate(id, data) {
    const d = load(); const a = d.announcements.find(x => x.id === Number(id))
    Object.assign(a, data, { pinned: !!data.pinned })
    log('公告管理', '编辑公告', `编辑《${a.title}》`); save(); return delay(a)
  },
  async announcementDelete(id) {
    const d = load(); const a = d.announcements.find(x => x.id === Number(id))
    d.announcements = d.announcements.filter(x => x.id !== Number(id))
    log('公告管理', '删除公告', `删除《${a?.title}》`); save(); return delay(true)
  },

  // ---------- 日志 / 设置 / 通知 ----------
  async logsPage(params = {}) {
    const d = load()
    const list = d.logs.filter(l => (kw(l.operatorName, params.keyword) || kw(l.action, params.keyword) || kw(l.detail, params.keyword)) && (!params.module || l.module === params.module))
    return delay(page(list, params))
  },
  async settings() { return delay(load().settings) },
  async settingsUpdate(data) {
    const d = load(); Object.assign(d.settings, data)
    log('系统设置', '更新设置', '更新系统参数'); save(); return delay(d.settings)
  },
  async notifications() {
    const d = load(); const u = me()
    return delay(d.notifications.filter(n => (!n.targetRole && !n.targetUserId) || n.targetUserId === u.id || n.targetRole === u.roleCode))
  },
  async notificationRead(id) {
    const d = load(); const n = d.notifications.find(x => x.id === Number(id))
    if (n) n.read = true; save(); return delay(true)
  },
  async notificationsReadAll() {
    const d = load(); const u = me()
    d.notifications.forEach(n => { if ((!n.targetRole && !n.targetUserId) || n.targetUserId === u.id || n.targetRole === u.roleCode) n.read = true })
    save(); return delay(true)
  },
  // 导出用全量数据
  async exportEquipment() { return delay(load().equipment) },
  async exportBorrow() { refreshOverdue(); return delay(load().borrows) }
}
