CREATE TABLE IF NOT EXISTS table_roller_tags (
    table_roller_id BIGINT NOT NULL,
    tag VARCHAR(255) NOT NULL,
    CONSTRAINT fk_table_roller_tags FOREIGN KEY (table_roller_id) REFERENCES table_rollers(id) ON DELETE CASCADE
);
