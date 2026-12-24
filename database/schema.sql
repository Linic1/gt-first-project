-- =====================================================================
-- 实验室设备管理系统 建表脚本（MySQL 8.0 / InnoDB / utf8mb4）
-- 云南工商学院毕业设计《基于 SpringBoot+Vue 的实验室设备管理系统设计与实现》
--
-- 【重复执行语义】
--   本脚本全部使用 CREATE DATABASE / CREATE TABLE IF NOT EXISTS，可重复执行：
--   已存在的库与表会被跳过，不会删表、不会清空数据，重复执行是安全的。
--   但要注意：IF NOT EXISTS 只判断"表是否存在"，不会给已存在的旧表补加
--   新增列或新增索引。若数据库是按旧版脚本建的，升级时须手工执行下方
--   【已有库升级语句】中的 ALTER（每条只执行一次；重复执行会因列/索引
--   已存在而报错，属正常现象，可忽略或先用 SHOW COLUMNS / SHOW INDEX 确认）。
--
-- 【已有库升级语句】（新装库无需执行，建表语句已包含这些列与索引）
--   ALTER TABLE borrow_record
--     ADD COLUMN renew_expected_return_at DATETIME NULL
--       COMMENT '续借待审批目标应还时间（审批通过后写入 expected_return_at 并清空本列）'
--       AFTER expected_return_at;
--   ALTER TABLE borrow_record
--     ADD KEY idx_borrow_status_expected (status, expected_return_at);
--   ALTER TABLE operation_log
--     ADD KEY idx_log_created (created_at);
--
-- 【通用约定】
--   所有业务表含乐观锁 version、逻辑删除 deleted（0 未删 / 1 已删）、
--   created_at、updated_at。关键状态变更禁止物理删除，统一走逻辑删除，
--   以保证借用、维修、流水、日志等历史记录可追溯。
--   状态字段使用 VARCHAR 枚举字符串（与后端枚举类取值一致），
--   合法取值见各表注释与 docs/数据库设计.md 的状态枚举表。
-- =====================================================================

CREATE DATABASE IF NOT EXISTS lab_equipment
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE lab_equipment;

-- ---------------------------------------------------------------------
-- 角色表：SYSTEM_ADMIN 系统管理员 / LAB_ADMIN 实验室管理员 / BORROWER 学生借用者
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_role (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  code        VARCHAR(32)  NOT NULL COMMENT '角色编码：SYSTEM_ADMIN/LAB_ADMIN/BORROWER',
  name        VARCHAR(64)  NOT NULL COMMENT '角色名称',
  remark      VARCHAR(255) DEFAULT NULL COMMENT '备注',
  version     INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- ---------------------------------------------------------------------
-- 用户表：密码仅保存 BCrypt 加盐散列，禁止明文；status=0 禁用后不可登录
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_user (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  username      VARCHAR(64)  NOT NULL COMMENT '登录名（唯一）',
  password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码散列',
  real_name     VARCHAR(64)  DEFAULT NULL COMMENT '姓名',
  phone         VARCHAR(20)  DEFAULT NULL COMMENT '联系电话',
  email         VARCHAR(128) DEFAULT NULL COMMENT '电子邮箱',
  role_id       BIGINT       NOT NULL COMMENT '角色ID（外键 sys_role.id）',
  status        TINYINT      NOT NULL DEFAULT 1 COMMENT '账号状态：1启用 0禁用',
  version       INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  deleted       TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_username (username),
  KEY idx_user_role (role_id),
  CONSTRAINT fk_user_role FOREIGN KEY (role_id) REFERENCES sys_role (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ---------------------------------------------------------------------
-- 实验室表：admin_id 为负责该实验室的实验室管理员（LAB_ADMIN）用户ID
-- 实验室管理员仅可管理 admin_id 指向本人的实验室（后端做归属校验）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS laboratory (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  name        VARCHAR(128) NOT NULL COMMENT '实验室名称',
  location    VARCHAR(255) DEFAULT NULL COMMENT '位置（楼栋/房间）',
  admin_id    BIGINT       DEFAULT NULL COMMENT '负责的实验室管理员用户ID（外键 sys_user.id）',
  description VARCHAR(500) DEFAULT NULL COMMENT '实验室简介',
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
  version     INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_lab_admin (admin_id),
  CONSTRAINT fk_lab_admin FOREIGN KEY (admin_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验室表';

-- ---------------------------------------------------------------------
-- 设备台账：一台实物一条记录，code 为唯一设备编号
-- status: AVAILABLE可借 / PENDING_PICKUP待领用 / BORROWED借出
--         MAINTENANCE维修中 / DISABLED停用 / SCRAPPED报废
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS equipment (
  id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  code           VARCHAR(64)   NOT NULL COMMENT '设备编号（唯一）',
  name           VARCHAR(128)  NOT NULL COMMENT '设备名称',
  category       VARCHAR(64)   DEFAULT NULL COMMENT '分类',
  brand          VARCHAR(64)   DEFAULT NULL COMMENT '品牌',
  model          VARCHAR(64)   DEFAULT NULL COMMENT '型号',
  lab_id         BIGINT        NOT NULL COMMENT '所属实验室ID（外键 laboratory.id）',
  purchase_date  DATE          DEFAULT NULL COMMENT '购置日期',
  original_value DECIMAL(12,2) DEFAULT NULL COMMENT '原值（元）',
  status         VARCHAR(32)   NOT NULL DEFAULT 'AVAILABLE' COMMENT '设备状态：AVAILABLE/PENDING_PICKUP/BORROWED/MAINTENANCE/DISABLED/SCRAPPED',
  version        INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本（审批/归还并发控制）',
  deleted        TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  created_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_equipment_code (code),
  KEY idx_equipment_lab_status (lab_id, status),
  KEY idx_equipment_status (status),
  CONSTRAINT fk_equipment_lab FOREIGN KEY (lab_id) REFERENCES laboratory (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备台账表';

-- ---------------------------------------------------------------------
-- 借用记录：申请状态与设备状态分开维护，通过业务规则联动
-- status: PENDING_APPROVAL待审批 / REJECTED已驳回
--         APPROVED_PENDING_PICKUP已通过待领用 / BORROWED借出中
--         RENEW_PENDING续借待审批 / RETURN_PENDING归还待验收
--         RETURNED已归还 / OVERDUE已逾期 / CANCELLED已取消
-- 续借流程：借用者申请续借时把目标应还时间写入 renew_expected_return_at
--   并置 status=RENEW_PENDING；审批通过后把该值写入 expected_return_at、
--   renew_count+1、清空 renew_expected_return_at、status 回到 BORROWED；
--   审批驳回则仅清空 renew_expected_return_at，status 回到 BORROWED，
--   原 expected_return_at 不变（未获批前按原到期日计算逾期）。
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS borrow_record (
  id                       BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  equipment_id             BIGINT       NOT NULL COMMENT '设备ID（外键 equipment.id）',
  borrower_id              BIGINT       NOT NULL COMMENT '借用者用户ID（外键 sys_user.id）',
  approver_id              BIGINT       DEFAULT NULL COMMENT '审批人用户ID（外键 sys_user.id）',
  status                   VARCHAR(32)  NOT NULL DEFAULT 'PENDING_APPROVAL' COMMENT '借用状态（见表头注释枚举）',
  apply_at                 DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  expected_return_at       DATETIME     NOT NULL COMMENT '应还时间（当前生效）',
  renew_expected_return_at DATETIME     DEFAULT NULL COMMENT '续借待审批目标应还时间（无待审批续借时为 NULL）',
  pickup_at                DATETIME     DEFAULT NULL COMMENT '实际领用时间',
  return_apply_at          DATETIME     DEFAULT NULL COMMENT '归还登记时间',
  actual_return_at         DATETIME     DEFAULT NULL COMMENT '验收完成时间',
  renew_count              INT          NOT NULL DEFAULT 0 COMMENT '已续借次数',
  purpose                  VARCHAR(500) DEFAULT NULL COMMENT '借用用途',
  reject_reason            VARCHAR(500) DEFAULT NULL COMMENT '驳回/取消原因',
  version                  INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  deleted                  TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  created_at               DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at               DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_borrow_equipment_status (equipment_id, status),
  KEY idx_borrow_borrower (borrower_id),
  KEY idx_borrow_expected_return (expected_return_at),
  KEY idx_borrow_status_expected (status, expected_return_at),
  CONSTRAINT fk_borrow_equipment FOREIGN KEY (equipment_id) REFERENCES equipment (id),
  CONSTRAINT fk_borrow_borrower FOREIGN KEY (borrower_id) REFERENCES sys_user (id),
  CONSTRAINT fk_borrow_approver FOREIGN KEY (approver_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='借用记录表';

-- ---------------------------------------------------------------------
-- 维修/报废记录
-- status: PENDING待派单 / PROCESSING维修中 / FINISHED已完成
--         SCRAP_PENDING报废待审批 / SCRAPPED已报废
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS repair_record (
  id                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  equipment_id      BIGINT        NOT NULL COMMENT '设备ID（外键 equipment.id）',
  reporter_id       BIGINT        NOT NULL COMMENT '报修人用户ID（外键 sys_user.id）',
  assignee_id       BIGINT        DEFAULT NULL COMMENT '维修负责人用户ID（外键 sys_user.id）',
  fault_description VARCHAR(1000) NOT NULL COMMENT '故障描述',
  status            VARCHAR(32)   NOT NULL DEFAULT 'PENDING' COMMENT '维修状态：PENDING/PROCESSING/FINISHED/SCRAP_PENDING/SCRAPPED',
  reported_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '报修时间',
  finished_at       DATETIME      DEFAULT NULL COMMENT '维修完成/报废审批时间',
  result            VARCHAR(1000) DEFAULT NULL COMMENT '维修结果/验收结论/报废原因',
  version           INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  deleted           TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  created_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_repair_equipment (equipment_id),
  KEY idx_repair_status (status),
  CONSTRAINT fk_repair_equipment FOREIGN KEY (equipment_id) REFERENCES equipment (id),
  CONSTRAINT fk_repair_reporter FOREIGN KEY (reporter_id) REFERENCES sys_user (id),
  CONSTRAINT fk_repair_assignee FOREIGN KEY (assignee_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='维修报废记录表';

-- ---------------------------------------------------------------------
-- 耗材表：stock 低于 warning_threshold 时触发库存预警
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS consumable (
  id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  name              VARCHAR(128) NOT NULL COMMENT '耗材名称',
  spec              VARCHAR(128) DEFAULT NULL COMMENT '规格',
  unit              VARCHAR(16)  DEFAULT NULL COMMENT '计量单位',
  lab_id            BIGINT       NOT NULL COMMENT '所属实验室ID（外键 laboratory.id）',
  stock             INT          NOT NULL DEFAULT 0 COMMENT '当前库存',
  warning_threshold INT          NOT NULL DEFAULT 0 COMMENT '库存预警阈值（库存低于此值预警）',
  version           INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本（出入库并发扣减控制）',
  deleted           TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_consumable_lab (lab_id),
  CONSTRAINT fk_consumable_lab FOREIGN KEY (lab_id) REFERENCES laboratory (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='耗材表';

-- ---------------------------------------------------------------------
-- 耗材出入库流水：type IN入库 / OUT领用出库，quantity 恒为正数，
-- 方向由 type 区分；出库须在同一事务内校验并扣减 consumable.stock
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS consumable_flow (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  consumable_id BIGINT       NOT NULL COMMENT '耗材ID（外键 consumable.id）',
  type          VARCHAR(8)   NOT NULL COMMENT '流水类型：IN入库 / OUT领用出库',
  quantity      INT          NOT NULL COMMENT '数量（正数）',
  operator_id   BIGINT       NOT NULL COMMENT '操作人用户ID（外键 sys_user.id）',
  remark        VARCHAR(500) DEFAULT NULL COMMENT '备注（如领用人/课程/采购单号）',
  version       INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  deleted       TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（流水发生时间）',
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_flow_consumable (consumable_id, created_at),
  CONSTRAINT fk_flow_consumable FOREIGN KEY (consumable_id) REFERENCES consumable (id),
  CONSTRAINT fk_flow_operator FOREIGN KEY (operator_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='耗材出入库流水表';

-- ---------------------------------------------------------------------
-- 公告表：pinned=1 置顶，列表按 pinned DESC, created_at DESC 排序
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS announcement (
  id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  title        VARCHAR(200) NOT NULL COMMENT '公告标题',
  content      TEXT         DEFAULT NULL COMMENT '公告正文',
  publisher_id BIGINT       NOT NULL COMMENT '发布人用户ID（外键 sys_user.id）',
  pinned       TINYINT      NOT NULL DEFAULT 0 COMMENT '是否置顶：1是 0否',
  version      INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  deleted      TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_announcement_pinned_time (pinned, created_at),
  CONSTRAINT fk_announcement_publisher FOREIGN KEY (publisher_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告表';

-- ---------------------------------------------------------------------
-- 操作日志表：关键状态变更全程留痕（操作人/时间/对象/原因）
-- operator_id 为空表示系统定时任务（如逾期扫描）触发
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS operation_log (
  id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  operator_id BIGINT        DEFAULT NULL COMMENT '操作人用户ID（系统任务为空，外键 sys_user.id）',
  action      VARCHAR(64)   NOT NULL COMMENT '动作编码，如 BORROW_APPROVE / EQUIPMENT_DISABLE',
  target_type VARCHAR(64)   DEFAULT NULL COMMENT '对象类型，如 equipment / borrow_record',
  target_id   BIGINT        DEFAULT NULL COMMENT '对象ID',
  detail      VARCHAR(1000) DEFAULT NULL COMMENT '变更说明（操作人/时间/原因）',
  ip          VARCHAR(64)   DEFAULT NULL COMMENT '操作来源 IP',
  version     INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  deleted     TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  updated_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_log_operator_time (operator_id, created_at),
  KEY idx_log_target (target_type, target_id),
  KEY idx_log_created (created_at),
  CONSTRAINT fk_log_operator FOREIGN KEY (operator_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';
