-- 实验室设备管理系统 建表脚本（MySQL 8.0 / utf8mb4）
-- 说明：所有业务表含乐观锁 version 与逻辑删除 deleted；关键状态变更禁止物理删除。

CREATE DATABASE IF NOT EXISTS lab_equipment
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE lab_equipment;

-- 角色表：SYSTEM_ADMIN 系统管理员 / LAB_ADMIN 实验室管理员 / BORROWER 学生借用者
CREATE TABLE IF NOT EXISTS sys_role (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  code        VARCHAR(32)  NOT NULL COMMENT '角色编码',
  name        VARCHAR(64)  NOT NULL COMMENT '角色名称',
  remark      VARCHAR(255) DEFAULT NULL COMMENT '备注',
  version     INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除 0否 1是',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (code)
) ENGINE=InnoDB COMMENT='角色表';

-- 用户表：密码仅保存 BCrypt 加盐散列
CREATE TABLE IF NOT EXISTS sys_user (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  username      VARCHAR(64)  NOT NULL COMMENT '登录名',
  password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt 散列',
  real_name     VARCHAR(64)  DEFAULT NULL COMMENT '姓名',
  phone         VARCHAR(20)  DEFAULT NULL,
  email         VARCHAR(128) DEFAULT NULL,
  role_id       BIGINT       NOT NULL COMMENT '角色ID',
  status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  version       INT          NOT NULL DEFAULT 0,
  deleted       TINYINT      NOT NULL DEFAULT 0,
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_username (username),
  KEY idx_user_role (role_id),
  CONSTRAINT fk_user_role FOREIGN KEY (role_id) REFERENCES sys_role (id)
) ENGINE=InnoDB COMMENT='用户表';

-- 实验室表
CREATE TABLE IF NOT EXISTS laboratory (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  name        VARCHAR(128) NOT NULL COMMENT '实验室名称',
  location    VARCHAR(255) DEFAULT NULL COMMENT '位置',
  admin_id    BIGINT       DEFAULT NULL COMMENT '负责的实验室管理员用户ID',
  description VARCHAR(500) DEFAULT NULL,
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  version     INT          NOT NULL DEFAULT 0,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_lab_admin (admin_id),
  CONSTRAINT fk_lab_admin FOREIGN KEY (admin_id) REFERENCES sys_user (id)
) ENGINE=InnoDB COMMENT='实验室表';

-- 设备台账：一台实物一条记录
-- status: AVAILABLE可借 / PENDING_PICKUP待领用 / BORROWED借出 / MAINTENANCE维修中 / DISABLED停用 / SCRAPPED报废
CREATE TABLE IF NOT EXISTS equipment (
  id             BIGINT        NOT NULL AUTO_INCREMENT,
  code           VARCHAR(64)   NOT NULL COMMENT '设备编号（唯一）',
  name           VARCHAR(128)  NOT NULL COMMENT '设备名称',
  category       VARCHAR(64)   DEFAULT NULL COMMENT '分类',
  brand          VARCHAR(64)   DEFAULT NULL COMMENT '品牌',
  model          VARCHAR(64)   DEFAULT NULL COMMENT '型号',
  lab_id         BIGINT        NOT NULL COMMENT '所属实验室ID',
  purchase_date  DATE          DEFAULT NULL COMMENT '购置日期',
  original_value DECIMAL(12,2) DEFAULT NULL COMMENT '原值（元）',
  status         VARCHAR(32)   NOT NULL DEFAULT 'AVAILABLE' COMMENT '设备状态',
  version        INT           NOT NULL DEFAULT 0 COMMENT '乐观锁：审批/归还并发控制',
  deleted        TINYINT       NOT NULL DEFAULT 0,
  created_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_equipment_code (code),
  KEY idx_equipment_lab_status (lab_id, status),
  KEY idx_equipment_status (status),
  CONSTRAINT fk_equipment_lab FOREIGN KEY (lab_id) REFERENCES laboratory (id)
) ENGINE=InnoDB COMMENT='设备台账表';

-- 借用记录
-- status: PENDING_APPROVAL待审批 / REJECTED已驳回 / APPROVED_PENDING_PICKUP已通过待领用
--         BORROWED借出中 / RENEW_PENDING续借待审批 / RETURN_PENDING归还待验收
--         RETURNED已归还 / OVERDUE已逾期 / CANCELLED已取消
CREATE TABLE IF NOT EXISTS borrow_record (
  id                 BIGINT       NOT NULL AUTO_INCREMENT,
  equipment_id       BIGINT       NOT NULL COMMENT '设备ID',
  borrower_id        BIGINT       NOT NULL COMMENT '借用者用户ID',
  approver_id        BIGINT       DEFAULT NULL COMMENT '审批人用户ID',
  status             VARCHAR(32)  NOT NULL DEFAULT 'PENDING_APPROVAL' COMMENT '借用状态',
  apply_at           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  expected_return_at DATETIME     NOT NULL COMMENT '应还时间',
  pickup_at          DATETIME     DEFAULT NULL COMMENT '实际领用时间',
  return_apply_at    DATETIME     DEFAULT NULL COMMENT '归还登记时间',
  actual_return_at   DATETIME     DEFAULT NULL COMMENT '验收完成时间',
  renew_count        INT          NOT NULL DEFAULT 0 COMMENT '已续借次数',
  purpose            VARCHAR(500) DEFAULT NULL COMMENT '借用用途',
  reject_reason      VARCHAR(500) DEFAULT NULL COMMENT '驳回/取消原因',
  version            INT          NOT NULL DEFAULT 0,
  deleted            TINYINT      NOT NULL DEFAULT 0,
  created_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_borrow_equipment_status (equipment_id, status),
  KEY idx_borrow_borrower (borrower_id),
  KEY idx_borrow_expected_return (expected_return_at),
  CONSTRAINT fk_borrow_equipment FOREIGN KEY (equipment_id) REFERENCES equipment (id),
  CONSTRAINT fk_borrow_borrower FOREIGN KEY (borrower_id) REFERENCES sys_user (id),
  CONSTRAINT fk_borrow_approver FOREIGN KEY (approver_id) REFERENCES sys_user (id)
) ENGINE=InnoDB COMMENT='借用记录表';

-- 维修/报废记录 status: PENDING待派单 / PROCESSING维修中 / FINISHED已完成 / SCRAP_PENDING报废待审批 / SCRAPPED已报废
CREATE TABLE IF NOT EXISTS repair_record (
  id                BIGINT       NOT NULL AUTO_INCREMENT,
  equipment_id      BIGINT       NOT NULL,
  reporter_id       BIGINT       NOT NULL COMMENT '报修人',
  assignee_id       BIGINT       DEFAULT NULL COMMENT '维修负责人',
  fault_description VARCHAR(1000) NOT NULL COMMENT '故障描述',
  status            VARCHAR(32)  NOT NULL DEFAULT 'PENDING',
  reported_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  finished_at       DATETIME     DEFAULT NULL,
  result            VARCHAR(1000) DEFAULT NULL COMMENT '维修结果/验收结论',
  version           INT          NOT NULL DEFAULT 0,
  deleted           TINYINT      NOT NULL DEFAULT 0,
  created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_repair_equipment (equipment_id),
  KEY idx_repair_status (status),
  CONSTRAINT fk_repair_equipment FOREIGN KEY (equipment_id) REFERENCES equipment (id),
  CONSTRAINT fk_repair_reporter FOREIGN KEY (reporter_id) REFERENCES sys_user (id),
  CONSTRAINT fk_repair_assignee FOREIGN KEY (assignee_id) REFERENCES sys_user (id)
) ENGINE=InnoDB COMMENT='维修报废记录表';

-- 耗材表
CREATE TABLE IF NOT EXISTS consumable (
  id                BIGINT       NOT NULL AUTO_INCREMENT,
  name              VARCHAR(128) NOT NULL COMMENT '耗材名称',
  spec              VARCHAR(128) DEFAULT NULL COMMENT '规格',
  unit              VARCHAR(16)  DEFAULT NULL COMMENT '单位',
  lab_id            BIGINT       NOT NULL COMMENT '所属实验室ID',
  stock             INT          NOT NULL DEFAULT 0 COMMENT '当前库存',
  warning_threshold INT          NOT NULL DEFAULT 0 COMMENT '库存预警阈值',
  version           INT          NOT NULL DEFAULT 0,
  deleted           TINYINT      NOT NULL DEFAULT 0,
  created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_consumable_lab (lab_id),
  CONSTRAINT fk_consumable_lab FOREIGN KEY (lab_id) REFERENCES laboratory (id)
) ENGINE=InnoDB COMMENT='耗材表';

-- 耗材出入库流水 type: IN入库 / OUT领用出库
CREATE TABLE IF NOT EXISTS consumable_flow (
  id            BIGINT      NOT NULL AUTO_INCREMENT,
  consumable_id BIGINT      NOT NULL,
  type          VARCHAR(8)  NOT NULL COMMENT 'IN/OUT',
  quantity      INT         NOT NULL COMMENT '数量（正数）',
  operator_id   BIGINT      NOT NULL COMMENT '操作人',
  remark        VARCHAR(500) DEFAULT NULL,
  version       INT         NOT NULL DEFAULT 0,
  deleted       TINYINT     NOT NULL DEFAULT 0,
  created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_flow_consumable (consumable_id, created_at),
  CONSTRAINT fk_flow_consumable FOREIGN KEY (consumable_id) REFERENCES consumable (id),
  CONSTRAINT fk_flow_operator FOREIGN KEY (operator_id) REFERENCES sys_user (id)
) ENGINE=InnoDB COMMENT='耗材出入库流水表';

-- 公告表
CREATE TABLE IF NOT EXISTS announcement (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  title        VARCHAR(200) NOT NULL,
  content      TEXT         DEFAULT NULL,
  publisher_id BIGINT       NOT NULL COMMENT '发布人',
  pinned       TINYINT      NOT NULL DEFAULT 0 COMMENT '是否置顶',
  version      INT          NOT NULL DEFAULT 0,
  deleted      TINYINT      NOT NULL DEFAULT 0,
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_announcement_pinned_time (pinned, created_at),
  CONSTRAINT fk_announcement_publisher FOREIGN KEY (publisher_id) REFERENCES sys_user (id)
) ENGINE=InnoDB COMMENT='公告表';

-- 操作日志表
CREATE TABLE IF NOT EXISTS operation_log (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  operator_id BIGINT       DEFAULT NULL COMMENT '操作人（系统任务为空）',
  action      VARCHAR(64)  NOT NULL COMMENT '动作，如 BORROW_APPROVE',
  target_type VARCHAR(64)  DEFAULT NULL COMMENT '对象类型，如 equipment',
  target_id   BIGINT       DEFAULT NULL COMMENT '对象ID',
  detail      VARCHAR(1000) DEFAULT NULL COMMENT '变更说明（操作人/时间/原因）',
  ip          VARCHAR(64)  DEFAULT NULL,
  version     INT          NOT NULL DEFAULT 0,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_log_operator_time (operator_id, created_at),
  KEY idx_log_target (target_type, target_id),
  CONSTRAINT fk_log_operator FOREIGN KEY (operator_id) REFERENCES sys_user (id)
) ENGINE=InnoDB COMMENT='操作日志表';
