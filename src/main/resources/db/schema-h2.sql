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
    device_code   VARCHAR(64)   NOT NULL,
    device_name   VARCHAR(100)  NOT NULL,
    category_id   BIGINT        DEFAULT NULL,
    dept_id       BIGINT        DEFAULT NULL,
    location_type TINYINT       NOT NULL DEFAULT 1,
    room_name     VARCHAR(100)  DEFAULT NULL,
    brand         VARCHAR(64)   DEFAULT NULL,
    model         VARCHAR(100)  DEFAULT NULL,
    ip            VARCHAR(64)   DEFAULT NULL,
    mac           VARCHAR(64)   DEFAULT NULL,
    purchase_date DATE          DEFAULT NULL,
    price         DECIMAL(12,2) DEFAULT NULL,
    status        TINYINT       NOT NULL DEFAULT 1,
    image_url     VARCHAR(500)  DEFAULT NULL,
    detail_html   CLOB          DEFAULT NULL,
    remark        VARCHAR(500)  DEFAULT NULL,
    create_by     BIGINT        DEFAULT NULL,
    del_flag      TINYINT       NOT NULL DEFAULT 0,
    create_time   DATETIME      DEFAULT NULL,
    update_time   DATETIME      DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE (device_code)
);

CREATE TABLE IF NOT EXISTS device_repair (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    device_id     BIGINT        NOT NULL,
    dept_id       BIGINT        DEFAULT NULL,
    fault_desc    VARCHAR(500)  NOT NULL,
    repair_status TINYINT       NOT NULL DEFAULT 0,
    reporter      VARCHAR(64)   DEFAULT NULL,
    repairer      VARCHAR(64)   DEFAULT NULL,
    repair_time   DATETIME      DEFAULT NULL,
    cost          DECIMAL(12,2) DEFAULT NULL,
    result        VARCHAR(500)  DEFAULT NULL,
    create_time   DATETIME      DEFAULT NULL,
    update_time   DATETIME      DEFAULT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS agent_session (
    id                    VARCHAR(64)  NOT NULL,
    summary               CLOB         DEFAULT NULL,
    compressed_until_seq  INT          NOT NULL DEFAULT 0,
    create_time           DATETIME     DEFAULT NULL,
    update_time           DATETIME     DEFAULT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS agent_message (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    session_id  VARCHAR(64)  NOT NULL,
    seq         INT          NOT NULL,
    role        VARCHAR(16)  NOT NULL,
    content     CLOB         NOT NULL,
    create_time DATETIME     DEFAULT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS agent_tool_trace (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    session_id     VARCHAR(64)   NOT NULL,
    turn_seq       INT           DEFAULT NULL,
    tool_name      VARCHAR(64)   NOT NULL,
    arguments      CLOB          DEFAULT NULL,
    success        TINYINT       NOT NULL,
    error_message  VARCHAR(1000) DEFAULT NULL,
    duration_ms    BIGINT        NOT NULL,
    attempt        INT           NOT NULL DEFAULT 1,
    create_time    DATETIME      DEFAULT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS agent_repair_proposal (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    session_id  VARCHAR(64)  DEFAULT NULL,
    device_id   BIGINT       NOT NULL,
    fault_desc  VARCHAR(500) NOT NULL,
    reporter    VARCHAR(64)  DEFAULT NULL,
    status      TINYINT      NOT NULL DEFAULT 0,
    repair_id   BIGINT       DEFAULT NULL,
    create_time DATETIME     DEFAULT NULL,
    update_time DATETIME     DEFAULT NULL,
    PRIMARY KEY (id)
);
