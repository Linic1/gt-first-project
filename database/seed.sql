-- 示例数据（仅用于本地演示，正式部署请修改账号密码并删除示例业务数据）
USE lab_equipment;

INSERT INTO sys_role (id, code, name, remark) VALUES
  (1, 'SYSTEM_ADMIN', '系统管理员', '账号权限、字典、公告、日志与备份'),
  (2, 'LAB_ADMIN', '实验室管理员', '仅管理授权实验室的设备与耗材'),
  (3, 'BORROWER', '学生借用者', '学生与教师统一为借用者角色')
ON DUPLICATE KEY UPDATE name = VALUES(name);

-- 示例账号密码均为 123456 的 BCrypt 散列（演示用，务必修改）
INSERT INTO sys_user (id, username, password_hash, real_name, role_id) VALUES
  (1, 'admin',   '$2b$10$PxJTLb3wV7g/mmCo9QSA4.MUTt1UKWLG4lnDSuWuq76Mxxhoxlmnq0rQ', '系统管理员', 1),
  (2, 'labadmin','$2b$10$PxJTLb3wV7g/mmCo9QSA4.MUTt1UKWLG4lnDSuWuq76Mxxhoxlmnq', '实验室管理员', 2),
  (3, 'student', '$2b$10$PxJTLb3wV7g/mmCo9QSA4.MUTt1UKWLG4lnDSuWuq76Mxxhoxlmnq', '示例学生', 3)
ON DUPLICATE KEY UPDATE real_name = VALUES(real_name);

INSERT INTO laboratory (id, name, location, admin_id, description) VALUES
  (1, '计算机实验室一', '实验楼 301', 2, '示例实验室'),
  (2, '电子实验室', '实验楼 402', 2, '示例实验室')
ON DUPLICATE KEY UPDATE name = VALUES(name);

INSERT INTO equipment (id, code, name, category, brand, model, lab_id, purchase_date, original_value, status) VALUES
  (1, 'EQ-2026-001', '示波器', '电子测量', 'Tektronix', 'TBS1102', 2, '2025-09-01', 6800.00, 'AVAILABLE'),
  (2, 'EQ-2026-002', '信号发生器', '电子测量', 'Rigol', 'DG1022', 2, '2025-09-01', 4200.00, 'AVAILABLE'),
  (3, 'EQ-2026-003', '开发板套件', '嵌入式', '正点原子', 'STM32F407', 1, '2025-10-15', 980.00, 'MAINTENANCE')
ON DUPLICATE KEY UPDATE name = VALUES(name);

INSERT INTO consumable (id, name, spec, unit, lab_id, stock, warning_threshold) VALUES
  (1, '杜邦线', '20cm 母对母', '包', 2, 8, 10),
  (2, '电阻包', '1/4W 混装', '盒', 2, 30, 5)
ON DUPLICATE KEY UPDATE stock = VALUES(stock);

INSERT INTO announcement (id, title, content, publisher_id, pinned) VALUES
  (1, '系统上线通知', '实验室设备管理系统已上线，借用设备请提前提交申请。', 1, 1)
ON DUPLICATE KEY UPDATE title = VALUES(title);
