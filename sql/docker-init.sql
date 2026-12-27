-- Docker 初始化：设备管理系统同结构表 + 演示台账 + Agent 表
CREATE DATABASE IF NOT EXISTS device_management DEFAULT CHARACTER SET utf8mb4;
USE device_management;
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

-- 演示数据来自设备管理系统 sql/init.sql 的分类、台账与维修工单，编号与主键保持一致。

INSERT INTO device_category (id, parent_id, category_name, order_num, remark, create_time, update_time) VALUES
(1, 0, '计算机设备', 1, '台式机、笔记本、服务器等', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(11, 1, '台式计算机', 1, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(12, 1, '笔记本电脑', 2, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(13, 1, '服务器', 3, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(2, 0, '多媒体设备', 2, '教室多媒体', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(21, 2, '投影仪', 1, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(22, 2, '电子白板', 2, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(23, 2, '音响设备', 3, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(3, 0, '网络设备', 3, '机房与内部网络', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(31, 3, '交换机', 1, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(32, 3, '无线AP', 2, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(4, 0, '宿舍设备', 4, '学生宿舍公共设备', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(41, 4, '空调', 1, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(42, 4, '智能门锁', 2, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(43, 4, '洗衣机', 3, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(5, 0, '办公设备', 5, '打印复印设备', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(51, 5, '打印机', 1, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO device (device_code, device_name, category_id, dept_id, location_type, room_name, brand, model, ip, mac, purchase_date, price, status, image_url, detail_html, remark, create_by, del_flag, create_time, update_time) VALUES
('SB-2024-0001','教学台式计算机','11',1101,1,'实训楼A305机房','联想','启天M450','192.168.10.11','00-1A-2B-3C-4D-01','2024-09-01',4200.00,1,NULL,'<h3>设备简介</h3><p>联想启天 M450 教学终端，配置 i5-12400 / 16G / 512G SSD，用于 24 级计科 1 班程序设计实训。</p><ul><li>安装 JDK21、IDEA、MySQL8 等开发环境</li><li>每周一、三、五 08:00-17:30 开放</li></ul>','机房主力机型',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0002','教学台式计算机','11',1101,1,'实训楼A305机房','联想','启天M450','192.168.10.12','00-1A-2B-3C-4D-02','2024-09-01',4200.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0003','教学台式计算机','11',1101,1,'实训楼A305机房','联想','启天M450','192.168.10.13','00-1A-2B-3C-4D-03','2024-09-01',4200.00,3,NULL,'<h3>故障说明</h3><p>开机后显示器无信号，疑似显卡接触不良，已提交维修工单。</p>','报修中',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0004','教室多媒体中控','22',1101,2,'教学楼B201教室','希沃','F86EC','192.168.11.21','00-1A-2B-3C-4D-04','2024-08-20',15800.00,1,NULL,NULL,'24级计科1班固定教室',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0005','宿舍空调','41',1101,3,'6号宿舍楼412','格力','KFR-35GW','-','00-1A-2B-3C-4D-05','2023-07-10',2800.00,1,NULL,NULL,'学生宿舍',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0006','智能门锁','42',1101,3,'6号宿舍楼412','德施曼','Q5','-','00-1A-2B-3C-4D-06','2024-03-15',1200.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0007','教学台式计算机','11',1102,1,'实训楼A306机房','惠普','ProDesk 400 G9','192.168.10.21','00-1A-2B-3C-4D-07','2024-09-01',4350.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0008','教学台式计算机','11',1102,1,'实训楼A306机房','惠普','ProDesk 400 G9','192.168.10.22','00-1A-2B-3C-4D-08','2024-09-01',4350.00,2,NULL,NULL,'备用机',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0009','投影仪','21',1102,2,'教学楼B202教室','爱普生','CB-X50','-','00-1A-2B-3C-4D-09','2023-09-10',5200.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0010','宿舍空调','41',1102,3,'6号宿舍楼415','美的','KFR-35GW','-','00-1A-2B-3C-4D-10','2023-07-10',2650.00,3,NULL,NULL,'制冷效果差，已报修',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0011','教学台式计算机','11',1103,1,'实训楼A307机房','联想','启天M450','192.168.10.31','00-1A-2B-3C-4D-11','2024-09-01',4200.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0012','服务器','13',1103,1,'实训楼A307机房','戴尔','PowerEdge R750','192.168.10.30','00-1A-2B-3C-4D-12','2024-06-01',68000.00,1,NULL,'<h3>服务器用途</h3><p>承载班级实训用的 MySQL / Redis / MinIO 服务，供学生练习部署。</p>','实训服务器',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0013','无线AP','32',1103,2,'教学楼B203教室','华为','AP263','192.168.11.31','00-1A-2B-3C-4D-13','2024-05-12',900.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0014','教学台式计算机','11',1201,1,'实训楼C401机房','联想','ThinkCentre M720','192.168.20.11','00-1A-2B-3C-4D-14','2024-09-10',4500.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0015','教学台式计算机','11',1201,1,'实训楼C401机房','联想','ThinkCentre M720','192.168.20.12','00-1A-2B-3C-4D-15','2024-09-10',4500.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0016','笔记本电脑','12',1201,2,'教学楼C302教室','联想','小新Pro 16','-','00-1A-2B-3C-4D-16','2024-10-01',6200.00,1,NULL,NULL,'教师备课借用',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0017','智能门锁','42',1201,3,'7号宿舍楼301','凯迪仕','K20','-','00-1A-2B-3C-4D-17','2024-03-15',1100.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0018','教学台式计算机','11',1202,1,'实训楼C402机房','惠普','ProDesk 400 G9','192.168.20.21','00-1A-2B-3C-4D-18','2024-09-10',4350.00,3,NULL,NULL,'主板故障待更换',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0019','投影仪','21',1202,2,'教学楼C303教室','爱普生','CB-X50','-','00-1A-2B-3C-4D-19','2023-09-10',5200.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0020','洗衣机','43',1202,3,'7号宿舍楼305','海尔','EG100','-','00-1A-2B-3C-4D-20','2023-10-01',2100.00,2,NULL,NULL,'待移机',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0021','教学台式计算机','11',1301,1,'实训楼D201机房','联想','启天M450','192.168.30.11','00-1A-2B-3C-4D-21','2024-09-15',4200.00,1,NULL,'<h3>大数据实训终端</h3><p>预装 Hadoop、Spark、Python3.13 环境，用于 25 级大数据 2 班实训。</p>','大数据实训',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0022','教学台式计算机','11',1301,1,'实训楼D201机房','联想','启天M450','192.168.30.12','00-1A-2B-3C-4D-22','2024-09-15',4200.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0023','服务器','13',1301,1,'实训楼D201机房','浪潮','NF5280M6','192.168.30.10','00-1A-2B-3C-4D-23','2024-06-01',72000.00,1,NULL,NULL,'大数据集群节点',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0024','电子白板','22',1301,2,'教学楼D301教室','希沃','F86EC','-','00-1A-2B-3C-4D-24','2024-08-20',15800.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0025','宿舍空调','41',1301,3,'8号宿舍楼201','格力','KFR-35GW','-','00-1A-2B-3C-4D-25','2023-07-10',2800.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0026','教学台式计算机','11',1302,1,'实训楼D202机房','联想','启天M450','192.168.30.21','00-1A-2B-3C-4D-26','2024-09-15',4200.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0027','交换机','31',1302,1,'实训楼D202机房','华为','S5735-L24T4S','192.168.30.1','00-1A-2B-3C-4D-27','2024-06-20',3600.00,1,NULL,NULL,'机房核心交换',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0028','智能门锁','42',1302,3,'8号宿舍楼205','德施曼','Q5','-','00-1A-2B-3C-4D-28','2024-03-15',1200.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0029','教学台式计算机','11',1401,1,'实训楼E301机房','戴尔','OptiPlex 7010','192.168.40.11','00-1A-2B-3C-4D-29','2024-09-20',4600.00,1,NULL,'<h3>云计算实训终端</h3><p>预装 openEuler 虚拟机、Docker、Kubernetes 实验环境。</p>','云计算实训',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0030','教学台式计算机','11',1401,1,'实训楼E301机房','戴尔','OptiPlex 7010','192.168.40.12','00-1A-2B-3C-4D-30','2024-09-20',4600.00,3,NULL,NULL,'蓝屏无法启动',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0031','服务器','13',1401,1,'实训楼E301机房','华为','2288H V6','192.168.40.10','00-1A-2B-3C-4D-31','2024-06-01',86000.00,1,NULL,NULL,'云平台实验服务器',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0032','投影仪','21',1401,2,'教学楼E201教室','爱普生','CB-X50','-','00-1A-2B-3C-4D-32','2023-09-10',5200.00,4,NULL,NULL,'灯泡老化已报废',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0033','教学台式计算机','11',1402,1,'实训楼E302机房','戴尔','OptiPlex 7010','192.168.40.21','00-1A-2B-3C-4D-33','2024-09-20',4600.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0034','无线AP','32',1402,2,'教学楼E202教室','华为','AP263','192.168.41.21','00-1A-2B-3C-4D-34','2024-05-12',900.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0035','洗衣机','43',1402,3,'9号宿舍楼110','海尔','EG100','-','00-1A-2B-3C-4D-35','2023-10-01',2100.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0036','台式计算机','11',2101,1,'实训楼F101机房','联想','启天M450','192.168.50.11','00-1A-2B-3C-4D-36','2024-09-01',4200.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0037','电子白板','22',2101,2,'教学楼F201教室','希沃','F86EC','-','00-1A-2B-3C-4D-37','2024-08-20',15800.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0038','空调','41',2101,3,'10号宿舍楼302','美的','KFR-35GW','-','00-1A-2B-3C-4D-38','2023-07-10',2650.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0039','台式计算机','11',2201,1,'实训楼F102机房','惠普','ProDesk 400 G9','192.168.50.21','00-1A-2B-3C-4D-39','2024-09-01',4350.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0040','打印机','51',2201,2,'教学楼F202教室','惠普','LaserJet M17','-','00-1A-2B-3C-4D-40','2024-04-01',1500.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0041','台式计算机','11',3101,1,'实训楼G101机房','联想','启天M450','192.168.60.11','00-1A-2B-3C-4D-41','2024-09-01',4200.00,2,NULL,NULL,'闲置待调配',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
('SB-2024-0042','投影仪','21',3101,2,'教学楼G201教室','爱普生','CB-X50','-','00-1A-2B-3C-4D-42','2023-09-10',5200.00,1,NULL,NULL,NULL,1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
INSERT INTO device_repair (device_id, dept_id, fault_desc, repair_status, reporter, repairer, repair_time, cost, result, create_time, update_time) VALUES
(3, 1101, '开机后显示器无信号，疑似显卡接触不良', 1, '王强', '赵师傅', NULL, NULL, NULL, '2026-12-25 08:00:00', CURRENT_TIMESTAMP),
(10, 1102, '空调制冷效果差，出风不凉', 1, '刘敏', '李师傅', NULL, NULL, NULL, '2026-12-22 08:00:00', CURRENT_TIMESTAMP),
(18, 1202, '设备无法开机，主板电容鼓包', 1, '周杰', '赵师傅', NULL, NULL, NULL, '2026-12-19 08:00:00', CURRENT_TIMESTAMP),
(30, 1401, '系统蓝屏，重启后无法进入桌面', 2, '黄磊', '李师傅', '2026-12-24 08:00:00', 380.00, '更换内存条后恢复正常', '2026-12-15 08:00:00', CURRENT_TIMESTAMP),
(32, 1401, '投影仪亮度严重下降，画面偏黄', 2, '黄磊', '赵师傅', '2026-12-07 08:00:00', 0.00, '灯泡老化，已按报废流程处理', '2026-12-02 08:00:00', CURRENT_TIMESTAMP),
(8, 1102, '键盘部分按键失灵', 2, '刘敏', '李师傅', '2026-11-17 08:00:00', 120.00, '更换键盘', '2026-11-12 08:00:00', CURRENT_TIMESTAMP),
(20, 1202, '洗衣机脱水时异响', 0, '孙悦', NULL, NULL, NULL, NULL, '2026-12-26 08:00:00', CURRENT_TIMESTAMP),
(41, 3101, '设备无法联网，网线接口松动', 0, '马超', NULL, NULL, NULL, NULL, '2026-12-27 03:00:00', CURRENT_TIMESTAMP),
(1, 1101, '系统运行缓慢，疑似硬盘老化', 2, '王强', '赵师傅', '2026-10-18 08:00:00', 450.00, '更换固态硬盘并重装系统', '2026-10-13 08:00:00', CURRENT_TIMESTAMP),
(26, 1302, '交换机端口指示灯异常', 1, '杨帆', '李师傅', NULL, NULL, NULL, '2026-12-12 08:00:00', CURRENT_TIMESTAMP);

-- Agent 自有表：会话记忆、工具轨迹、待确认报修提案。
-- 这些表不属于设备管理系统原库，部署时追加到同一数据库即可。

CREATE TABLE IF NOT EXISTS agent_session (
    id                    VARCHAR(64)  NOT NULL,
    summary               TEXT         DEFAULT NULL COMMENT '压缩后的早期对话摘要',
    compressed_until_seq  INT          NOT NULL DEFAULT 0 COMMENT '已压缩到的消息序号',
    create_time           DATETIME     DEFAULT NULL,
    update_time           DATETIME     DEFAULT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS agent_message (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    session_id  VARCHAR(64)  NOT NULL,
    seq         INT          NOT NULL,
    role        VARCHAR(16)  NOT NULL COMMENT 'user / assistant',
    content     TEXT         NOT NULL,
    create_time DATETIME     DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_agent_message_session (session_id, seq)
);

CREATE TABLE IF NOT EXISTS agent_tool_trace (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    session_id     VARCHAR(64)   NOT NULL,
    turn_seq       INT           DEFAULT NULL,
    tool_name      VARCHAR(64)   NOT NULL,
    arguments      TEXT          DEFAULT NULL,
    success        TINYINT       NOT NULL COMMENT '1-成功 0-失败',
    error_message  VARCHAR(1000) DEFAULT NULL,
    duration_ms    BIGINT        NOT NULL,
    attempt        INT           NOT NULL DEFAULT 1,
    create_time    DATETIME      DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_tool_trace_session (session_id)
);

CREATE TABLE IF NOT EXISTS agent_repair_proposal (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    session_id  VARCHAR(64)  DEFAULT NULL,
    device_id   BIGINT       NOT NULL,
    fault_desc  VARCHAR(500) NOT NULL,
    reporter    VARCHAR(64)  DEFAULT NULL,
    status      TINYINT      NOT NULL DEFAULT 0 COMMENT '0-待确认 1-已确认 2-已拒绝',
    repair_id   BIGINT       DEFAULT NULL COMMENT '确认后写入 device_repair 的工单ID',
    create_time DATETIME     DEFAULT NULL,
    update_time DATETIME     DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_proposal_session (session_id),
    KEY idx_proposal_device (device_id)
);
