-- Store what changed, not only that something changed.
ALTER TABLE change_event ADD COLUMN diff TEXT;
