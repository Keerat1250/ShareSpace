-- Adds resource photos to an existing ShareSpace database. Run it once.
-- It only adds an empty column: no table is dropped and no row is changed.
-- New databases created with schema.sql already have this column.
USE share_space;

ALTER TABLE resources ADD COLUMN image_filename VARCHAR(100) NULL;
