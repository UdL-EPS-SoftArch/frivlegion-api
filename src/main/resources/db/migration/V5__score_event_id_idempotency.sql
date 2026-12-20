ALTER TABLE score ADD COLUMN event_id VARCHAR(100);
ALTER TABLE score ADD CONSTRAINT uq_score_event_id UNIQUE (event_id);
