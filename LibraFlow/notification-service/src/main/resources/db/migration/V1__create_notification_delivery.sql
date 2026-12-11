CREATE TABLE notification_delivery (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(40) NOT NULL,
    recipient VARCHAR(254) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
