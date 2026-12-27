-- 与设备管理系统 sql/init.sql 中的台账、分类、维修工单表保持一致。
-- 本 Agent 只读取这些表，确认报修后才写入 device_repair。

CREATE TABLE IF NOT EXISTS device_category (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    parent_id     BIGINT       NOT NULL DEFAULT 0,
    category_name VARCHAR(64)  NOT NULL,
    order_num     INT          NOT NULL DEFAULT 1,
    remark        VARCHAR(255) DEFAULT NULL,
    create_time   DATETIME     DEFAULT NULL,
    update_time   DATETIME     DEFAULT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS device (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    device_code   VARCHAR(64)   NOT NULL COMMENT '设备编号',
    device_name   VARCHAR(100)  NOT NULL COMMENT '设备名称',
    category_id   BIGINT        DEFAULT NULL COMMENT '设备分类',
    dept_id       BIGINT        DEFAULT NULL COMMENT '归属班级部门',
    location_type TINYINT       NOT NULL DEFAULT 1 COMMENT '1-机房 2-教室 3-宿舍',
    room_name     VARCHAR(100)  DEFAULT NULL COMMENT '具体场所',
    brand         VARCHAR(64)   DEFAULT NULL,
    model         VARCHAR(100)  DEFAULT NULL,
    ip            VARCHAR(64)   DEFAULT NULL,
    mac           VARCHAR(64)   DEFAULT NULL,
    purchase_date DATE          DEFAULT NULL,
    price         DECIMAL(12,2) DEFAULT NULL,
    status        TINYINT       NOT NULL DEFAULT 1 COMMENT '1-在用 2-闲置 3-维修中 4-已报废',
    image_url     VARCHAR(500)  DEFAULT NULL COMMENT '设备图片（MinIO）',
    detail_html   MEDIUMTEXT    DEFAULT NULL COMMENT '设备详情（富文本）',
    remark        VARCHAR(500)  DEFAULT NULL,
    create_by     BIGINT        DEFAULT NULL COMMENT '创建人',
    del_flag      TINYINT       NOT NULL DEFAULT 0,
    create_time   DATETIME      DEFAULT NULL,
    update_time   DATETIME      DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_device_code (device_code),
    KEY idx_device_dept (dept_id),
    KEY idx_device_category (category_id)
);

CREATE TABLE IF NOT EXISTS device_repair (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    device_id     BIGINT        NOT NULL,
    dept_id       BIGINT        DEFAULT NULL,
    fault_desc    VARCHAR(500)  NOT NULL COMMENT '故障描述',
    repair_status TINYINT       NOT NULL DEFAULT 0 COMMENT '0-待处理 1-维修中 2-已完成',
    reporter      VARCHAR(64)   DEFAULT NULL COMMENT '报修人',
    repairer      VARCHAR(64)   DEFAULT NULL COMMENT '维修人',
    repair_time   DATETIME      DEFAULT NULL,
    cost          DECIMAL(12,2) DEFAULT NULL,
    result        VARCHAR(500)  DEFAULT NULL COMMENT '维修结果',
    create_time   DATETIME      DEFAULT NULL,
    update_time   DATETIME      DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_repair_device (device_id)
);
