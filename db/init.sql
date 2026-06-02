CREATE TABLE IF NOT EXISTS orders (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_name  VARCHAR(100) NOT NULL,
    product_name VARCHAR(200) NOT NULL,
    category   VARCHAR(50)  NOT NULL,
    amount     INT          NOT NULL,
    status     VARCHAR(20)  NOT NULL,
    order_date TIMESTAMP    NOT NULL
);

CREATE TABLE IF NOT EXISTS excel_jobs (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    status       VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    file_path    VARCHAR(500),
    created_at   TIMESTAMP    NOT NULL,
    started_at   TIMESTAMP    NULL,
    completed_at TIMESTAMP    NULL,
    INDEX idx_excel_jobs_status_created (status, created_at),
    INDEX idx_excel_jobs_created (created_at)
);
