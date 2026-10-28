-- Run once before deploying the case document API to production.
ALTER TABLE case_documents
    ADD COLUMN content_type VARCHAR(100) NOT NULL DEFAULT 'application/octet-stream',
    ADD COLUMN file_size_bytes BIGINT NOT NULL DEFAULT 0;
