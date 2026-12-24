-- =====================================================================
-- 【演示数据 / DEMO SEED】实验室设备管理系统 示例数据
-- 警告：本文件全部为演示数据。所有账号密码均为 123456（BCrypt 散列），
-- 正式部署前必须修改全部账号密码，并删除示例用户、设备、借用、维修、
-- 耗材、公告与日志等演示业务数据，切勿带演示数据上线。
-- 执行顺序：先执行 database/schema.sql 建表，再执行本文件。
-- 重复执行语义：全部 INSERT 带 ON DUPLICATE KEY UPDATE，按主键 id 冲突时
-- 更新为本文件中的演示值，可重复执行并把演示数据重置回初始状态；
-- 不会删除文件中没有的、后来新增的业务数据。
-- 日期口径：固定日期（2026 年内）；两条 OVERDUE 记录应还时间早于
-- 2026-12-25，演示时即呈逾期状态。设备状态与借用/维修状态逻辑一致：
-- 待领用借用对应设备 PENDING_PICKUP，借出/续借待审批/归还待验收/逾期
-- 对应设备 BORROWED，维修中设备均有进行中维修单，报废设备有报废单。
-- =====================================================================

USE lab_equipment;


-- 角色（3）：系统管理员 / 实验室管理员 / 学生借用者

INSERT INTO sys_role (id, code, name, remark) VALUES
  (1, 'SYSTEM_ADMIN', '系统管理员', '账号权限、公告、日志与系统设置'),
  (2, 'LAB_ADMIN', '实验室管理员', '仅管理授权实验室的设备、借还审批与耗材'),
  (3, 'BORROWER', '学生借用者', '学生与教师统一为借用者角色')
ON DUPLICATE KEY UPDATE code = VALUES(code), name = VALUES(name), remark = VALUES(remark);


-- 用户（10）：1 系统管理员 + 3 实验室管理员 + 6 学生借用者
-- 演示账号 admin / labadmin / student 密码均为 123456，其余账号同为 123456，
-- 全部使用同一个完整 BCrypt 散列；phone/email 为示例值，非真实个人信息。

INSERT INTO sys_user (id, username, password_hash, real_name, phone, email, role_id, status) VALUES
  (1, 'admin', '$2b$10$PxJTLb3wV7g/mmCo9QSA4.MUTt1UKWLG4lnDSuWuq76Mxxhoxlmnq', '系统管理员', '13800000001', 'admin@example.edu.cn', 1, 1),
  (2, 'labadmin', '$2b$10$PxJTLb3wV7g/mmCo9QSA4.MUTt1UKWLG4lnDSuWuq76Mxxhoxlmnq', '张老师', '13800000002', 'labadmin@example.edu.cn', 2, 1),
  (3, 'labadmin2', '$2b$10$PxJTLb3wV7g/mmCo9QSA4.MUTt1UKWLG4lnDSuWuq76Mxxhoxlmnq', '李老师', '13800000003', 'labadmin2@example.edu.cn', 2, 1),
  (4, 'labadmin3', '$2b$10$PxJTLb3wV7g/mmCo9QSA4.MUTt1UKWLG4lnDSuWuq76Mxxhoxlmnq', '王老师', '13800000004', 'labadmin3@example.edu.cn', 2, 1),
  (5, 'student', '$2b$10$PxJTLb3wV7g/mmCo9QSA4.MUTt1UKWLG4lnDSuWuq76Mxxhoxlmnq', '示例学生', '13800000005', 'student@example.edu.cn', 3, 1),
  (6, 'student2', '$2b$10$PxJTLb3wV7g/mmCo9QSA4.MUTt1UKWLG4lnDSuWuq76Mxxhoxlmnq', '赵小明', '13800000006', 'student2@example.edu.cn', 3, 1),
  (7, 'student3', '$2b$10$PxJTLb3wV7g/mmCo9QSA4.MUTt1UKWLG4lnDSuWuq76Mxxhoxlmnq', '钱小红', '13800000007', 'student3@example.edu.cn', 3, 1),
  (8, 'student4', '$2b$10$PxJTLb3wV7g/mmCo9QSA4.MUTt1UKWLG4lnDSuWuq76Mxxhoxlmnq', '孙小刚', '13800000008', 'student4@example.edu.cn', 3, 1),
  (9, 'student5', '$2b$10$PxJTLb3wV7g/mmCo9QSA4.MUTt1UKWLG4lnDSuWuq76Mxxhoxlmnq', '周小丽', '13800000009', 'student5@example.edu.cn', 3, 1),
  (10, 'student6', '$2b$10$PxJTLb3wV7g/mmCo9QSA4.MUTt1UKWLG4lnDSuWuq76Mxxhoxlmnq', '吴小强', '13800000010', 'student6@example.edu.cn', 3, 1)
ON DUPLICATE KEY UPDATE username = VALUES(username), password_hash = VALUES(password_hash), real_name = VALUES(real_name), phone = VALUES(phone), email = VALUES(email), role_id = VALUES(role_id), status = VALUES(status);


-- 实验室（4）：计算机实验室一、网络实验室归 labadmin(2)，
-- 电子实验室归 labadmin2(3)，嵌入式实验室归 labadmin3(4)

INSERT INTO laboratory (id, name, location, admin_id, description, status) VALUES
  (1, '计算机实验室一', '实验楼 301', 2, '承担程序设计、数据库等课程上机与毕业设计开发', 1),
  (2, '电子实验室', '实验楼 402', 3, '承担模拟电路、数字电路与电子测量实验', 1),
  (3, '嵌入式实验室', '实验楼 405', 4, '承担单片机、嵌入式系统与物联网实验', 1),
  (4, '网络实验室', '实验楼 308', 2, '承担计算机网络、路由交换与网络安全实验', 1)
ON DUPLICATE KEY UPDATE name = VALUES(name), location = VALUES(location), admin_id = VALUES(admin_id), description = VALUES(description), status = VALUES(status);


-- 设备（18）：覆盖全部 6 种状态
-- AVAILABLE 可借 x5 / PENDING_PICKUP 待领用 x2 / BORROWED 借出 x6
-- MAINTENANCE 维修中 x3 / DISABLED 停用 x1 / SCRAPPED 报废 x1；
-- 借出/待领用/维修中/报废设备均有对应的借用或维修单据。

INSERT INTO equipment (id, code, name, category, brand, model, lab_id, purchase_date, original_value, status) VALUES
  (1, 'EQ-2026-001', '台式计算机', '计算机设备', '联想', '启天 M455', 1, '2025-09-01', 5200.0, 'AVAILABLE'),
  (2, 'EQ-2026-002', '示波器', '电子测量', 'Tektronix', 'TBS1102C', 2, '2025-09-01', 6800.0, 'AVAILABLE'),
  (3, 'EQ-2026-003', '开发板套件', '嵌入式', '正点原子', 'STM32F407', 3, '2025-10-15', 980.0, 'AVAILABLE'),
  (4, 'EQ-2026-004', '路由器', '网络设备', '华为', 'AR2220', 4, '2025-08-20', 3600.0, 'AVAILABLE'),
  (5, 'EQ-2026-005', '笔记本电脑', '计算机设备', '戴尔', 'Latitude 5440', 1, '2025-09-10', 6500.0, 'PENDING_PICKUP'),
  (6, 'EQ-2026-006', '信号发生器', '电子测量', 'Rigol', 'DG1022Z', 2, '2025-09-01', 4200.0, 'PENDING_PICKUP'),
  (7, 'EQ-2026-007', '投影仪', '多媒体设备', '爱普生', 'CB-X49', 1, '2024-11-05', 4300.0, 'BORROWED'),
  (8, 'EQ-2026-008', '直流稳压电源', '电子测量', '固纬', 'GPS-3030DD', 2, '2025-03-12', 1500.0, 'BORROWED'),
  (9, 'EQ-2026-009', '单片机实验箱', '嵌入式', '普中', 'HC6800', 3, '2025-04-18', 760.0, 'BORROWED'),
  (10, 'EQ-2026-010', '交换机', '网络设备', '华为', 'S5735-L24T4S', 4, '2025-08-20', 2900.0, 'BORROWED'),
  (11, 'EQ-2026-011', '图形工作站', '计算机设备', '惠普', 'Z2 G9', 1, '2025-06-25', 12800.0, 'BORROWED'),
  (12, 'EQ-2026-012', '万用表', '电子测量', '优利德', 'UT61E+', 2, '2025-09-15', 450.0, 'BORROWED'),
  (13, 'EQ-2026-013', 'FPGA 开发板', '嵌入式', 'Xilinx', 'Basys3', 3, '2025-10-15', 2100.0, 'MAINTENANCE'),
  (14, 'EQ-2026-014', '频谱分析仪', '电子测量', 'Rigol', 'DSA815', 2, '2024-09-02', 15800.0, 'MAINTENANCE'),
  (15, 'EQ-2026-015', '老式 CRT 显示器', '计算机设备', '三星', 'SyncMaster 793DF', 4, '2016-05-10', 600.0, 'DISABLED'),
  (16, 'EQ-2026-016', '旧款信号源', '电子测量', '安捷伦', 'E4438C', 3, '2012-03-01', 22000.0, 'SCRAPPED'),
  (17, 'EQ-2026-017', '逻辑分析仪', '电子测量', 'Saleae', 'Logic Pro 8', 2, '2025-11-08', 3900.0, 'AVAILABLE'),
  (18, 'EQ-2026-018', '服务器', '计算机设备', '戴尔', 'PowerEdge R750', 1, '2023-07-19', 28500.0, 'MAINTENANCE')
ON DUPLICATE KEY UPDATE code = VALUES(code), name = VALUES(name), category = VALUES(category), brand = VALUES(brand), model = VALUES(model), lab_id = VALUES(lab_id), purchase_date = VALUES(purchase_date), original_value = VALUES(original_value), status = VALUES(status);


-- 借用记录（15）：覆盖全部 9 种状态
-- APPROVED_PENDING_PICKUP x2（设备 5/6 待领用）/ BORROWED x2（设备 7/12，
-- 其中记录 8 已续借 1 次）/ RENEW_PENDING x1（记录 4，续借目标时间在
-- renew_expected_return_at）/ RETURN_PENDING x1（记录 5）
-- OVERDUE x2（记录 6/7，应还时间早于 2026-12-25）/ PENDING_APPROVAL x2
-- REJECTED x1 / CANCELLED x1 / RETURNED x3（记录 15 为逾期后归还）

INSERT INTO borrow_record (id, equipment_id, borrower_id, approver_id, status, apply_at, expected_return_at, renew_expected_return_at, pickup_at, return_apply_at, actual_return_at, renew_count, purpose, reject_reason) VALUES
  (1, 5, 5, 2, 'APPROVED_PENDING_PICKUP', '2026-12-20 09:00:00', '2026-12-30 17:00:00', NULL, NULL, NULL, NULL, 0, '毕业设计系统联调演示', NULL),
  (2, 6, 6, 3, 'APPROVED_PENDING_PICKUP', '2026-12-21 10:30:00', '2026-12-29 17:00:00', NULL, NULL, NULL, NULL, 0, '电子测量课程实验', NULL),
  (3, 7, 7, 2, 'BORROWED', '2026-12-18 08:40:00', '2026-12-31 17:00:00', NULL, '2026-12-19 09:05:00', NULL, NULL, 0, '课程设计答辩投影', NULL),
  (4, 8, 8, 3, 'RENEW_PENDING', '2026-12-12 14:00:00', '2026-12-27 17:00:00', '2026-12-31 17:00:00', '2026-12-13 09:10:00', NULL, NULL, 0, '模拟电路综合实验', NULL),
  (5, 9, 9, 4, 'RETURN_PENDING', '2026-12-15 09:20:00', '2026-12-26 17:00:00', NULL, '2026-12-16 10:00:00', '2026-12-24 15:30:00', NULL, 0, '单片机课程实验', NULL),
  (6, 10, 10, 2, 'OVERDUE', '2026-11-28 11:00:00', '2026-12-15 17:00:00', NULL, '2026-11-29 09:00:00', NULL, NULL, 0, '网络组网实训', NULL),
  (7, 11, 5, 2, 'OVERDUE', '2026-12-01 09:15:00', '2026-12-18 17:00:00', NULL, '2026-12-02 09:30:00', NULL, NULL, 0, '三维建模课程作业', NULL),
  (8, 12, 6, 3, 'BORROWED', '2026-12-05 13:00:00', '2026-12-29 17:00:00', NULL, '2026-12-06 09:00:00', NULL, NULL, 1, '电路故障排查实验', NULL),
  (9, 1, 7, NULL, 'PENDING_APPROVAL', '2026-12-23 16:20:00', '2026-12-30 17:00:00', NULL, NULL, NULL, NULL, 0, '数据库课程上机补做', NULL),
  (10, 2, 8, NULL, 'PENDING_APPROVAL', '2026-12-24 09:45:00', '2026-12-31 17:00:00', NULL, NULL, NULL, NULL, 0, '示波器测量实验', NULL),
  (11, 17, 9, 3, 'REJECTED', '2026-12-10 10:00:00', '2026-12-20 17:00:00', NULL, NULL, NULL, NULL, 0, '数字电路波形分析', '该设备为教师科研专用，暂不外借学生'),
  (12, 3, 10, NULL, 'CANCELLED', '2026-12-08 15:00:00', '2026-12-22 17:00:00', NULL, NULL, NULL, NULL, 0, '嵌入式课程设计', '借用者主动取消：课程安排变更'),
  (13, 17, 5, 3, 'RETURNED', '2026-11-20 09:00:00', '2026-12-04 17:00:00', NULL, '2026-11-21 09:20:00', '2026-12-03 14:00:00', '2026-12-03 14:30:00', 0, '逻辑时序分析实验', NULL),
  (14, 4, 6, 2, 'RETURNED', '2026-11-25 10:10:00', '2026-12-09 17:00:00', NULL, '2026-11-26 09:00:00', '2026-12-08 16:00:00', '2026-12-08 16:20:00', 0, '路由协议配置实验', NULL),
  (15, 3, 7, 4, 'RETURNED', '2026-11-10 09:30:00', '2026-11-24 17:00:00', NULL, '2026-11-11 09:00:00', '2026-11-27 10:00:00', '2026-11-27 10:40:00', 0, 'STM32 外设驱动实验（逾期 3 天归还）', NULL)
ON DUPLICATE KEY UPDATE equipment_id = VALUES(equipment_id), borrower_id = VALUES(borrower_id), approver_id = VALUES(approver_id), status = VALUES(status), apply_at = VALUES(apply_at), expected_return_at = VALUES(expected_return_at), renew_expected_return_at = VALUES(renew_expected_return_at), pickup_at = VALUES(pickup_at), return_apply_at = VALUES(return_apply_at), actual_return_at = VALUES(actual_return_at), renew_count = VALUES(renew_count), purpose = VALUES(purpose), reject_reason = VALUES(reject_reason);


-- 维修/报废记录（6）：覆盖全部 5 种状态
-- PROCESSING（设备 13 维修中）/ PENDING 待派单（设备 14 已下线维修中）
-- SCRAP_PENDING（设备 18 维修中待报废审批）/ SCRAPPED（设备 16 已报废）
-- FINISHED x2（设备 1/17 已修复恢复可借）

INSERT INTO repair_record (id, equipment_id, reporter_id, assignee_id, fault_description, status, reported_at, finished_at, result) VALUES
  (1, 13, 4, 4, 'FPGA 开发板上电无反应，电源指示灯不亮', 'PROCESSING', '2026-12-19 10:00:00', NULL, NULL),
  (2, 14, 3, NULL, '频谱分析仪测量噪声底异常偏高，待派单检测', 'PENDING', '2026-12-22 14:30:00', NULL, NULL),
  (3, 18, 2, 2, '服务器 RAID 阵列两块硬盘离线，维修成本接近残值，申请报废', 'SCRAP_PENDING', '2026-12-17 09:00:00', NULL, NULL),
  (4, 16, 4, 4, '旧款信号源射频输出模块损坏，厂家已停产无配件', 'SCRAPPED', '2026-11-05 10:00:00', '2026-11-12 15:00:00', '报废审批通过，按资产处置流程下账'),
  (5, 1, 2, 2, '台式计算机无法开机，疑似电源故障', 'FINISHED', '2026-11-18 09:00:00', '2026-11-20 11:00:00', '更换电源后恢复正常，验收通过'),
  (6, 17, 3, 3, '逻辑分析仪 USB 接口接触不良', 'FINISHED', '2026-12-01 13:00:00', '2026-12-03 10:00:00', '更换接口排线后恢复正常，验收通过')
ON DUPLICATE KEY UPDATE equipment_id = VALUES(equipment_id), reporter_id = VALUES(reporter_id), assignee_id = VALUES(assignee_id), fault_description = VALUES(fault_description), status = VALUES(status), reported_at = VALUES(reported_at), finished_at = VALUES(finished_at), result = VALUES(result);


-- 耗材（10）：其中杜邦线、焊锡丝、网线水晶头 3 种库存低于预警阈值

INSERT INTO consumable (id, name, spec, unit, lab_id, stock, warning_threshold) VALUES
  (1, '杜邦线', '20cm 母对母 40P', '包', 2, 8, 10),
  (2, '电阻包', '1/4W 混装 600 只', '盒', 2, 30, 5),
  (3, '焊锡丝', '0.8mm 无铅 500g', '卷', 2, 3, 5),
  (4, '网线水晶头', 'RJ45 六类', '盒', 4, 2, 4),
  (5, '网线', '六类非屏蔽 305m', '箱', 4, 6, 2),
  (6, 'A4 打印纸', '70g 500 张/包', '包', 1, 25, 5),
  (7, '墨盒', 'HP 680 黑色', '个', 1, 7, 3),
  (8, 'STM32 芯片', 'STM32F103C8T6', '片', 3, 40, 10),
  (9, '面包板', '830 孔', '块', 3, 18, 5),
  (10, '纽扣电池', 'CR2032', '粒', 3, 60, 20)
ON DUPLICATE KEY UPDATE name = VALUES(name), spec = VALUES(spec), unit = VALUES(unit), lab_id = VALUES(lab_id), stock = VALUES(stock), warning_threshold = VALUES(warning_threshold);

-- 耗材出入库流水（15）：IN 入库 / OUT 领用出库，quantity 为正数

INSERT INTO consumable_flow (id, consumable_id, type, quantity, operator_id, remark, created_at) VALUES
  (1, 1, 'IN', 20, 3, '学期初采购入库', '2026-09-05 09:00:00'),
  (2, 1, 'OUT', 12, 3, '电子测量实验领用（赵小明）', '2026-12-10 10:00:00'),
  (3, 2, 'IN', 10, 3, '学期初采购入库', '2026-09-05 09:05:00'),
  (4, 2, 'OUT', 3, 3, '模拟电路实验领用', '2026-11-15 14:00:00'),
  (5, 3, 'IN', 5, 3, '采购入库', '2026-09-06 09:00:00'),
  (6, 3, 'OUT', 2, 3, '焊接实训领用', '2026-12-02 15:00:00'),
  (7, 4, 'IN', 5, 2, '采购入库', '2026-09-07 09:00:00'),
  (8, 4, 'OUT', 3, 2, '网络布线实训领用', '2026-12-05 10:30:00'),
  (9, 5, 'IN', 8, 2, '采购入库', '2026-09-07 09:10:00'),
  (10, 5, 'OUT', 2, 2, '综合布线实验领用', '2026-11-20 13:00:00'),
  (11, 6, 'IN', 30, 2, '办公耗材入库', '2026-09-08 09:00:00'),
  (12, 6, 'OUT', 5, 2, '实验报告打印领用', '2026-12-12 09:30:00'),
  (13, 8, 'IN', 50, 4, '嵌入式课程采购入库', '2026-09-09 09:00:00'),
  (14, 8, 'OUT', 10, 4, '单片机实验领用', '2026-12-08 14:00:00'),
  (15, 9, 'OUT', 6, 4, '电路搭建实验领用', '2026-12-09 11:00:00')
ON DUPLICATE KEY UPDATE consumable_id = VALUES(consumable_id), type = VALUES(type), quantity = VALUES(quantity), operator_id = VALUES(operator_id), remark = VALUES(remark), created_at = VALUES(created_at);

-- 公告（5）：含 2 条置顶

INSERT INTO announcement (id, title, content, publisher_id, pinned, created_at) VALUES
  (1, '实验室设备管理系统上线通知', '实验室设备管理系统已上线，借用设备请提前在系统提交申请，审批通过后凭通知到对应实验室领用。', 1, 1, '2026-09-01 08:00:00'),
  (2, '期末设备归还提醒', '请各位同学于本学期结束前归还全部借出设备，逾期未还将按实验室管理规定处理。', 1, 1, '2026-12-20 08:30:00'),
  (3, '电子实验室开放时间调整', '电子实验室自下周起开放时间调整为 8:00-21:00，周末开放需提前预约。', 3, 0, '2026-12-15 10:00:00'),
  (4, '耗材领用规范说明', '耗材领用须由实验室管理员登记出库流水，个人不得私自取用；库存不足请提前报备。', 2, 0, '2026-11-28 09:00:00'),
  (5, '嵌入式实验室新增开发板', '嵌入式实验室新增 STM32F407 开发板套件一批，已登记入台账，欢迎借用。', 4, 0, '2026-10-20 14:00:00')
ON DUPLICATE KEY UPDATE title = VALUES(title), content = VALUES(content), publisher_id = VALUES(publisher_id), pinned = VALUES(pinned), created_at = VALUES(created_at);

-- 操作日志（10）：关键状态变更留痕示例，operator_id 为空表示系统任务

INSERT INTO operation_log (id, operator_id, action, target_type, target_id, detail, ip, created_at) VALUES
  (1, 1, 'USER_CREATE', 'sys_user', 2, '系统管理员开通实验室管理员账号 labadmin', '127.0.0.1', '2026-09-01 08:10:00'),
  (2, 2, 'EQUIPMENT_CREATE', 'equipment', 5, '张老师登记设备 EQ-2026-005 笔记本电脑', '127.0.0.1', '2026-09-10 09:00:00'),
  (3, 5, 'BORROW_APPLY', 'borrow_record', 1, '示例学生提交借用申请：笔记本电脑', '127.0.0.1', '2026-12-20 09:00:00'),
  (4, 2, 'BORROW_APPROVE', 'borrow_record', 1, '张老师审批通过借用申请，设备转为待领用', '127.0.0.1', '2026-12-20 11:00:00'),
  (5, 3, 'BORROW_REJECT', 'borrow_record', 11, '李老师驳回借用申请：教师科研专用设备暂不外借', '127.0.0.1', '2026-12-10 15:00:00'),
  (6, 8, 'BORROW_RENEW_APPLY', 'borrow_record', 4, '孙小刚申请续借至 2026-12-31', '127.0.0.1', '2026-12-23 10:00:00'),
  (7, 9, 'BORROW_RETURN_APPLY', 'borrow_record', 5, '周小丽登记归还单片机实验箱，待管理员验收', '127.0.0.1', '2026-12-24 15:30:00'),
  (8, NULL, 'BORROW_OVERDUE', 'borrow_record', 6, '系统逾期扫描：交换机借用已逾期，应还 2026-12-15', NULL, '2026-12-16 00:05:00'),
  (9, 3, 'CONSUMABLE_OUT', 'consumable', 1, '李老师登记杜邦线出库 12 包，库存低于预警阈值', '127.0.0.1', '2026-12-10 10:00:00'),
  (10, 4, 'REPAIR_CREATE', 'repair_record', 1, '王老师报修 FPGA 开发板并接单维修', '127.0.0.1', '2026-12-19 10:00:00')
ON DUPLICATE KEY UPDATE operator_id = VALUES(operator_id), action = VALUES(action), target_type = VALUES(target_type), target_id = VALUES(target_id), detail = VALUES(detail), ip = VALUES(ip), created_at = VALUES(created_at);
