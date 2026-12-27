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
