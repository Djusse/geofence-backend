-- =============================================================================
-- V4: images attached to platform objects (0..N images per object).
--   The binary lives on the API's file storage; this table keeps the metadata
--   and the public URL. Deleting an object cascades to its image rows.
-- =============================================================================

CREATE TABLE object_images (
    id            UUID PRIMARY KEY,
    object_id     UUID         NOT NULL,
    file_name     VARCHAR(255) NOT NULL,
    storage_path  VARCHAR(512) NOT NULL,
    url           VARCHAR(1024) NOT NULL,
    content_type  VARCHAR(100) NOT NULL,
    size_bytes    BIGINT       NOT NULL,
    sort_order    INTEGER      NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT fk_object_images_object FOREIGN KEY (object_id)
        REFERENCES platform_objects (id) ON DELETE CASCADE
);

CREATE INDEX idx_object_images_object ON object_images (object_id, sort_order);
