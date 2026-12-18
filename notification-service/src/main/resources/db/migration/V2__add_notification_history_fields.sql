ALTER TABLE notification_delivery ADD COLUMN book_id UUID;
ALTER TABLE notification_delivery ADD COLUMN borrowing_id UUID;
ALTER TABLE notification_delivery ADD COLUMN read_at TIMESTAMPTZ;

CREATE INDEX idx_notification_recipient_date ON notification_delivery (recipient, created_at DESC);
