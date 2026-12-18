CREATE TABLE IF NOT EXISTS kv (
    k VARCHAR(50) PRIMARY KEY,
    v CLOB
);
CREATE TABLE IF NOT EXISTS events (
    id  BIGINT AUTO_INCREMENT PRIMARY KEY,
    k   VARCHAR(1000) NOT NULL,
    s   VARCHAR(10)   NOT NULL,
    t   BIGINT        NOT NULL,
    txt VARCHAR(4000),
    src VARCHAR(20),
    UNIQUE (k, s, t)
);
-- 전문(Tmax) 화면: 레이아웃, 호출 이력
CREATE TABLE IF NOT EXISTS tp_layout (
    name VARCHAR(200) PRIMARY KEY,
    def  CLOB,
    at   BIGINT
);
CREATE TABLE IF NOT EXISTS tp_log (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    at      BIGINT,
    service VARCHAR(100),
    req     CLOB,
    res     CLOB,
    ms      BIGINT,
    err     VARCHAR(2000)
);
