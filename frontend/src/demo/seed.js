// 演示数据种子：与 database/seed.sql 对应并扩展（admin/labadmin/student 密码均为 123456）
// 日期相对“今天”生成，保证借用趋势、逾期提醒在任何时间演示都成立。
const day = 86400000
const at = (offsetDays, hour = 10) => {
  const d = new Date(Date.now() + offsetDays * day)
  d.setHours(hour, 0, 0, 0)
  return d.toISOString()
}
const dateOnly = offsetDays => at(offsetDays).slice(0, 10)

export function buildSeed() {
  const roles = [
    { id: 1, code: 'SYSTEM_ADMIN', name: '系统管理员', remark: '账号权限、字典、公告、日志与备份' },
    { id: 2, code: 'LAB_ADMIN', name: '实验室管理员', remark: '管理授权实验室的设备与耗材' },
    { id: 3, code: 'BORROWER', name: '学生借用者', remark: '学生与教师统一为借用者角色' }
  ]
  const users = [
    { id: 1, username: 'admin', password: '123456', realName: '系统管理员', roleCode: 'SYSTEM_ADMIN', roleName: '系统管理员', phone: '13800000001', email: 'admin@lab.edu.cn', status: 'ENABLED', createdAt: at(-120) },
    { id: 2, username: 'labadmin', password: '123456', realName: '李老师', roleCode: 'LAB_ADMIN', roleName: '实验室管理员', phone: '13800000002', email: 'labadmin@lab.edu.cn', status: 'ENABLED', createdAt: at(-110) },
    { id: 3, username: 'student', password: '123456', realName: '张同学', roleCode: 'BORROWER', roleName: '学生借用者', phone: '13800000003', email: 'student@lab.edu.cn', status: 'ENABLED', createdAt: at(-100) },
    { id: 4, username: 'wangwu', password: '123456', realName: '王五', roleCode: 'BORROWER', roleName: '学生借用者', phone: '13800000004', email: 'wangwu@lab.edu.cn', status: 'ENABLED', createdAt: at(-90) },
    { id: 5, username: 'zhaoliu', password: '123456', realName: '赵六', roleCode: 'BORROWER', roleName: '学生借用者', phone: '13800000005', email: 'zhaoliu@lab.edu.cn', status: 'ENABLED', createdAt: at(-85) },
    { id: 6, username: 'chenqi', password: '123456', realName: '陈七', roleCode: 'BORROWER', roleName: '学生借用者', phone: '13800000006', email: 'chenqi@lab.edu.cn', status: 'ENABLED', createdAt: at(-80) },
    { id: 7, username: 'zhou8', password: '123456', realName: '周八', roleCode: 'BORROWER', roleName: '学生借用者', phone: '13800000007', email: 'zhou8@lab.edu.cn', status: 'ENABLED', createdAt: at(-70) },
    { id: 8, username: 'labadmin2', password: '123456', realName: '刘老师', roleCode: 'LAB_ADMIN', roleName: '实验室管理员', phone: '13800000008', email: 'labadmin2@lab.edu.cn', status: 'ENABLED', createdAt: at(-65) },
    { id: 9, username: 'sun9', password: '123456', realName: '孙九', roleCode: 'BORROWER', roleName: '学生借用者', phone: '13800000009', email: 'sun9@lab.edu.cn', status: 'ENABLED', createdAt: at(-60) },
    { id: 10, username: 'disabled1', password: '123456', realName: '停用账号示例', roleCode: 'BORROWER', roleName: '学生借用者', phone: '13800000010', email: 'disabled@lab.edu.cn', status: 'DISABLED', createdAt: at(-50) }
  ]
  const laboratories = [
    { id: 1, name: '计算机实验室一', location: '实验楼 301', adminId: 2, adminName: '李老师', capacity: 60, description: '软件开发、嵌入式与操作系统实验', createdAt: at(-100) },
    { id: 2, name: '电子实验室', location: '实验楼 402', adminId: 2, adminName: '李老师', capacity: 48, description: '模拟/数字电路、电子测量实验', createdAt: at(-100) },
    { id: 3, name: '网络工程实验室', location: '实验楼 405', adminId: 8, adminName: '刘老师', capacity: 40, description: '路由交换、网络安全与综合布线', createdAt: at(-95) },
    { id: 4, name: '智能制造实验室', location: '实训中心 1F', adminId: 8, adminName: '刘老师', capacity: 32, description: '3D 打印、激光雕刻与机械加工', createdAt: at(-90) }
  ]
  const eq = (id, code, name, category, brand, model, labId, value, status, desc) => ({
    id, code, name, category, brand, model, labId,
    labName: laboratories.find(l => l.id === labId).name,
    purchaseDate: dateOnly(-200 + id * 5), originalValue: value, status,
    description: desc || '', createdAt: at(-90 + id)
  })
  const equipment = [
    eq(1, 'EQ-2026-001', '示波器', '电子测量', 'Tektronix', 'TBS1102', 2, 6800, 'AVAILABLE', '100MHz 双通道数字示波器'),
    eq(2, 'EQ-2026-002', '信号发生器', '电子测量', 'Rigol', 'DG1022', 2, 4200, 'AVAILABLE', '双通道函数/任意波形发生器'),
    eq(3, 'EQ-2026-003', '开发板套件', '嵌入式', '正点原子', 'STM32F407', 1, 980, 'MAINTENANCE', 'STM32F407 探索者开发板'),
    eq(4, 'EQ-2026-004', '示波器', '电子测量', 'Keysight', 'DSOX1202G', 2, 12500, 'BORROWED', '200MHz 示波器，含波形发生器'),
    eq(5, 'EQ-2026-005', '逻辑分析仪', '电子测量', 'Saleae', 'Logic Pro 16', 2, 5600, 'AVAILABLE', '16 通道逻辑分析仪'),
    eq(6, 'EQ-2026-006', '树莓派套件', '嵌入式', 'Raspberry Pi', '5 8GB', 1, 650, 'PENDING_PICKUP', '含电源、散热与 64G 存储卡'),
    eq(7, 'EQ-2026-007', 'Jetson 开发套件', '嵌入式', 'NVIDIA', 'Orin Nano', 1, 3200, 'BORROWED', '边缘 AI 推理开发套件'),
    eq(8, 'EQ-2026-008', '高性能工作站', '计算机', '联想', 'ThinkStation P360', 1, 18900, 'AVAILABLE', 'i7 / 32G / RTX 4060'),
    eq(9, 'EQ-2026-009', '交换机', '网络设备', '华为', 'S5735', 3, 8900, 'AVAILABLE', '48 口千兆三层交换机'),
    eq(10, 'EQ-2026-010', '路由器', '网络设备', '思科', 'ISR 4331', 3, 15600, 'BORROWED', '企业级集成多业务路由器'),
    eq(11, 'EQ-2026-011', '无线 AP', '网络设备', 'TP-LINK', 'TL-AP1907GC', 3, 1200, 'AVAILABLE', 'Wi-Fi 6 双频吸顶 AP'),
    eq(12, 'EQ-2026-012', '3D 打印机', '机械加工', '拓竹', 'P1S', 4, 3999, 'AVAILABLE', '封闭式高速 3D 打印机'),
    eq(13, 'EQ-2026-013', '激光雕刻机', '机械加工', 'xTool', 'D1 Pro', 4, 4599, 'MAINTENANCE', '10W 半导体激光雕刻机'),
    eq(14, 'EQ-2026-014', '数控铣床', '机械加工', '西门子', 'CNC-6040', 4, 68000, 'DISABLED', '年度检修停用中'),
    eq(15, 'EQ-2026-015', '万用表', '电子测量', 'Fluke', '15B+', 2, 890, 'AVAILABLE', '数字万用表'),
    eq(16, 'EQ-2026-016', '直流电源', '电子测量', '固纬', 'GPS-3030D', 2, 2100, 'OVERDUE_PLACEHOLDER', '双路直流稳压电源'),
    eq(17, 'EQ-2026-017', '焊接工作台', '电子测量', '快克', 'QUICK 861DW', 2, 1350, 'AVAILABLE', '热风拆焊台'),
    eq(18, 'EQ-2026-018', '旧投影仪', '其他', '爱普生', 'EB-C05S', 1, 2800, 'SCRAPPED', '灯泡老化，已报废'),
    eq(19, 'EQ-2026-019', '无人机套件', '嵌入式', '大疆', 'RoboMaster TT', 4, 1599, 'AVAILABLE', '教育编程无人机'),
    eq(20, 'EQ-2026-020', '频谱分析仪', '电子测量', 'Rigol', 'DSA832', 2, 23800, 'RETURN_PENDING_PLACEHOLDER', '3.2GHz 频谱分析仪')
  ]
  equipment[15].status = 'BORROWED' // 逾期借用占用
  equipment[19].status = 'BORROWED' // 归还待验收占用

  const uName = id => users.find(u => u.id === id)?.realName || ''
  const eName = id => equipment.find(e => e.id === id)?.name || ''
  const eCode = id => equipment.find(e => e.id === id)?.code || ''
  const eLab = id => equipment.find(e => e.id === id)?.labName || ''
  const bw = (id, equipmentId, borrowerId, status, applyOff, expectOff, purpose, extra = {}) => ({
    id, equipmentId, equipmentName: eName(equipmentId), equipmentCode: eCode(equipmentId), labName: eLab(equipmentId),
    borrowerId, borrowerName: uName(borrowerId), status,
    applyAt: at(applyOff, 9), expectedReturnAt: at(expectOff, 17),
    actualReturnAt: extra.actualReturnAt || null, pickupAt: extra.pickupAt || null,
    purpose, approverName: extra.approverName || '', remark: extra.remark || '',
    renewCount: extra.renewCount || 0, renewExpectedReturnAt: extra.renewExpectedReturnAt || null,
    createdAt: at(applyOff, 9)
  })
  const borrows = [
    bw(1, 1, 3, 'PENDING_APPROVAL', -1, 5, '数字电路课程设计波形测量'),
    bw(2, 5, 4, 'PENDING_APPROVAL', 0, 6, '嵌入式大作业时序分析'),
    bw(3, 6, 3, 'APPROVED_PENDING_PICKUP', -2, 4, 'Linux 驱动实验', { approverName: '李老师' }),
    bw(4, 4, 3, 'BORROWED', -6, 3, '毕业设计信号采集', { approverName: '李老师', pickupAt: at(-5) }),
    bw(5, 7, 5, 'BORROWED', -4, 4, '边缘 AI 目标检测实验', { approverName: '李老师', pickupAt: at(-3) }),
    bw(6, 10, 6, 'RENEW_PENDING', -10, 1, '网络综合实验拓扑搭建', { approverName: '刘老师', pickupAt: at(-9), renewCount: 0, renewExpectedReturnAt: at(8, 17) }),
    bw(7, 20, 3, 'RETURN_PENDING', -8, 0, '射频实验频谱观测', { approverName: '李老师', pickupAt: at(-7) }),
    bw(8, 16, 7, 'OVERDUE', -14, -3, '电源电路调试', { approverName: '李老师', pickupAt: at(-13) }),
    bw(9, 2, 3, 'RETURNED', -20, -13, '模电实验', { approverName: '李老师', pickupAt: at(-19), actualReturnAt: at(-14) }),
    bw(10, 8, 4, 'RETURNED', -18, -11, '深度学习模型训练', { approverName: '李老师', pickupAt: at(-17), actualReturnAt: at(-12) }),
    bw(11, 9, 5, 'RETURNED', -16, -9, 'VLAN 划分实验', { approverName: '刘老师', pickupAt: at(-15), actualReturnAt: at(-10) }),
    bw(12, 12, 6, 'RETURNED', -12, -5, '创新创业项目样机打印', { approverName: '刘老师', pickupAt: at(-11), actualReturnAt: at(-6) }),
    bw(13, 15, 3, 'REJECTED', -9, -2, '个人维修使用', { approverName: '李老师', remark: '用途与教学无关，请补充课程说明后重新申请' }),
    bw(14, 11, 7, 'CANCELLED', -7, 0, '无线覆盖测试', { remark: '计划变更，主动取消' }),
    bw(15, 19, 9, 'RETURNED', -5, 2, '无人机编程社团活动', { approverName: '刘老师', pickupAt: at(-4), actualReturnAt: at(-1) }),
    bw(16, 17, 4, 'RETURNED', -3, 4, '焊接实训', { approverName: '李老师', pickupAt: at(-2), actualReturnAt: at(-1) }),
    bw(17, 1, 5, 'RETURNED', -2, 5, '示波器基础实验', { approverName: '李老师', pickupAt: at(-2), actualReturnAt: at(-1) })
  ]
  const repairs = [
    { id: 1, equipmentId: 3, equipmentName: eName(3), equipmentCode: eCode(3), labName: eLab(3), reporterId: 3, reporterName: '张同学', assigneeId: 2, assigneeName: '李老师', faultDescription: '上电无反应，电源指示灯不亮', status: 'PROCESSING', source: 'BORROWER_REPORT', result: '', createdAt: at(-3), finishedAt: null },
    { id: 2, equipmentId: 13, equipmentName: eName(13), equipmentCode: eCode(13), labName: eLab(4) && eLab(13), reporterId: 8, reporterName: '刘老师', assigneeId: null, assigneeName: '', faultDescription: '激光功率明显衰减，切割不透', status: 'PENDING', source: 'ADMIN_REPORT', result: '', createdAt: at(-1), finishedAt: null },
    { id: 3, equipmentId: 15, equipmentName: eName(15), equipmentCode: eCode(15), labName: eLab(15), reporterId: 4, reporterName: '王五', assigneeId: 2, assigneeName: '李老师', faultDescription: '表笔接触不良', status: 'FINISHED', source: 'BORROWER_REPORT', result: '更换表笔，校准合格', createdAt: at(-15), finishedAt: at(-13) },
    { id: 4, equipmentId: 18, equipmentName: eName(18), equipmentCode: eCode(18), labName: eLab(18), reporterId: 2, reporterName: '李老师', assigneeId: 2, assigneeName: '李老师', faultDescription: '投影灯泡老化，画面严重偏色，维修成本高于残值', status: 'SCRAPPED', source: 'ADMIN_REPORT', result: '报废审批通过', createdAt: at(-30), finishedAt: at(-25) },
    { id: 5, equipmentId: 9, equipmentName: eName(9), equipmentCode: eCode(9), labName: eLab(9), reporterId: 5, reporterName: '赵六', assigneeId: 8, assigneeName: '刘老师', faultDescription: '两个端口无法协商千兆', status: 'FINISHED', source: 'BORROWER_REPORT', result: '更换端口模块，恢复正常', createdAt: at(-11), finishedAt: at(-9) },
    { id: 6, equipmentId: 14, equipmentName: eName(14), equipmentCode: eCode(14), labName: eLab(14), reporterId: 8, reporterName: '刘老师', assigneeId: null, assigneeName: '', faultDescription: '主轴异响，申请评估报废或大修', status: 'SCRAP_PENDING', source: 'ADMIN_REPORT', result: '', createdAt: at(-2), finishedAt: null }
  ]
  const consumables = [
    { id: 1, name: '杜邦线', spec: '20cm 母对母', unit: '包', labId: 2, labName: '电子实验室', stock: 8, warningThreshold: 10, createdAt: at(-60) },
    { id: 2, name: '电阻包', spec: '1/4W 混装', unit: '盒', labId: 2, labName: '电子实验室', stock: 30, warningThreshold: 5, createdAt: at(-60) },
    { id: 3, name: '焊锡丝', spec: '0.8mm 500g', unit: '卷', labId: 2, labName: '电子实验室', stock: 3, warningThreshold: 5, createdAt: at(-55) },
    { id: 4, name: 'PLA 打印耗材', spec: '1.75mm 白色 1kg', unit: '卷', labId: 4, labName: '智能制造实验室', stock: 16, warningThreshold: 4, createdAt: at(-50) },
    { id: 5, name: '网线', spec: '六类 305m', unit: '箱', labId: 3, labName: '网络工程实验室', stock: 2, warningThreshold: 2, createdAt: at(-48) },
    { id: 6, name: '水晶头', spec: 'RJ45 六类', unit: '盒', labId: 3, labName: '网络工程实验室', stock: 45, warningThreshold: 10, createdAt: at(-48) },
    { id: 7, name: 'STM32 芯片', spec: 'STM32F103C8T6', unit: '片', labId: 1, labName: '计算机实验室一', stock: 120, warningThreshold: 30, createdAt: at(-45) },
    { id: 8, name: '面包板', spec: '830 孔', unit: '块', labId: 2, labName: '电子实验室', stock: 26, warningThreshold: 10, createdAt: at(-40) },
    { id: 9, name: '锂电池', spec: '18650 2600mAh', unit: '节', labId: 4, labName: '智能制造实验室', stock: 4, warningThreshold: 10, createdAt: at(-35) },
    { id: 10, name: '热熔胶棒', spec: '11mm 透明', unit: '包', labId: 4, labName: '智能制造实验室', stock: 18, warningThreshold: 5, createdAt: at(-30) }
  ]
  const flows = [
    { id: 1, consumableId: 1, consumableName: '杜邦线', type: 'OUT', quantity: 2, beforeStock: 10, afterStock: 8, operatorName: '李老师', remark: '模电实验领用', createdAt: at(-2) },
    { id: 2, consumableId: 3, consumableName: '焊锡丝', type: 'OUT', quantity: 2, beforeStock: 5, afterStock: 3, operatorName: '李老师', remark: '焊接实训', createdAt: at(-3) },
    { id: 3, consumableId: 4, consumableName: 'PLA 打印耗材', type: 'IN', quantity: 10, beforeStock: 6, afterStock: 16, operatorName: '刘老师', remark: '学期采购入库', createdAt: at(-6) },
    { id: 4, consumableId: 7, consumableName: 'STM32 芯片', type: 'OUT', quantity: 30, beforeStock: 150, afterStock: 120, operatorName: '李老师', remark: '嵌入式课程发放', createdAt: at(-8) },
    { id: 5, consumableId: 5, consumableName: '网线', type: 'OUT', quantity: 1, beforeStock: 3, afterStock: 2, operatorName: '刘老师', remark: '综合布线实验', createdAt: at(-4) }
  ]
  const announcements = [
    { id: 1, title: '系统上线通知', content: '实验室设备管理系统已上线，借用设备请提前提交申请，审批通过后凭通知到对应实验室领用。', publisherName: '系统管理员', pinned: true, createdAt: at(-20) },
    { id: 2, title: '期末设备归还提醒', content: '请各位同学于期末考试周前归还全部借用设备，逾期将影响后续借用资格。', publisherName: '李老师', pinned: true, createdAt: at(-3) },
    { id: 3, title: '电子实验室开放时间调整', content: '电子实验室（实验楼 402）本学期开放时间为周一至周五 8:30–21:30，周末需提前预约。', publisherName: '李老师', pinned: false, createdAt: at(-6) },
    { id: 4, title: '3D 打印机使用培训', content: '智能制造实验室将于本周四下午举办 3D 打印机安全使用培训，未参加培训者不得独立操作。', publisherName: '刘老师', pinned: false, createdAt: at(-8) },
    { id: 5, title: '耗材领用规范', content: '耗材领用须登记用途与数量，低库存耗材请提前告知实验室管理员补货。', publisherName: '系统管理员', pinned: false, createdAt: at(-12) }
  ]
  const logs = [
    { id: 1, operatorName: '张同学', module: '借用管理', action: '提交借用申请', detail: '申请借用 示波器（EQ-2026-001）', ip: '192.168.1.21', createdAt: at(-1, 9) },
    { id: 2, operatorName: '李老师', module: '借用管理', action: '审批通过', detail: '通过 张同学 对 树莓派套件 的借用申请', ip: '192.168.1.10', createdAt: at(-2, 11) },
    { id: 3, operatorName: '李老师', module: '耗材管理', action: '耗材出库', detail: '杜邦线 出库 2 包', ip: '192.168.1.10', createdAt: at(-2, 14) },
    { id: 4, operatorName: '系统管理员', module: '公告管理', action: '发布公告', detail: '发布《期末设备归还提醒》', ip: '192.168.1.2', createdAt: at(-3, 9) },
    { id: 5, operatorName: '刘老师', module: '维修管理', action: '提交报修', detail: '激光雕刻机 激光功率衰减', ip: '192.168.1.12', createdAt: at(-1, 15) },
    { id: 6, operatorName: '周八', module: '借用管理', action: '设备逾期', detail: '直流电源 已逾期 3 天', ip: '192.168.1.33', createdAt: at(-1, 8) },
    { id: 7, operatorName: '系统管理员', module: '用户管理', action: '停用账号', detail: '停用账号 disabled1', ip: '192.168.1.2', createdAt: at(-5, 10) },
    { id: 8, operatorName: '赵六', module: '借用管理', action: '归还设备', detail: '归还 交换机 并通过验收', ip: '192.168.1.25', createdAt: at(-10, 16) }
  ]
  const notifications = [
    { id: 1, targetRole: 'LAB_ADMIN', targetUserId: null, title: '新的借用申请待审批', content: '张同学 申请借用 示波器，请及时审批。', read: false, createdAt: at(-1, 9) },
    { id: 2, targetRole: null, targetUserId: 3, title: '借用审批通过', content: '树莓派套件 已审批通过，请到计算机实验室一领用。', read: false, createdAt: at(-2, 11) },
    { id: 3, targetRole: null, targetUserId: 7, title: '设备逾期提醒', content: '直流电源 已逾期，请尽快归还。', read: false, createdAt: at(-1, 8) },
    { id: 4, targetRole: 'SYSTEM_ADMIN', targetUserId: null, title: '报废申请待审批', content: '数控铣床 提交了报废申请，等待审批。', read: false, createdAt: at(-2, 13) },
    { id: 5, targetRole: 'LAB_ADMIN', targetUserId: null, title: '耗材低库存预警', content: '杜邦线、焊锡丝、锂电池 库存低于预警阈值。', read: true, createdAt: at(-3, 9) }
  ]
  const settings = {
    systemName: '实验室设备管理系统', maxBorrowDays: 14, maxRenewCount: 2,
    warningEnabled: true, overdueRemindDays: 2, allowBorrowerRepair: true,
    schoolName: '云南工商学院'
  }
  return { roles, users, laboratories, equipment, borrows, repairs, consumables, flows, announcements, logs, notifications, settings, seq: 1000 }
}
