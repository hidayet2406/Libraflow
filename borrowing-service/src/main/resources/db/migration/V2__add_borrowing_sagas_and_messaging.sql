CREATE TABLE borrow_sagas (
    id UUID PRIMARY KEY,
    book_id UUID NOT NULL,
    borrower_email VARCHAR(254) NOT NULL,
    status VARCHAR(32) NOT NULL,
    borrowing_id UUID,
    failure_reason VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT chk_borrow_sagas_status CHECK (status IN ('REQUESTED', 'BORROWED', 'REJECTED', 'CANCELLATION_REQUESTED', 'CANCELLED'))
);

CREATE INDEX idx_borrow_sagas_borrower ON borrow_sagas (borrower_email, created_at DESC);
CREATE TABLE processed_events (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(100) NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE TABLE outbox_events (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL UNIQUE,
    event_type VARCHAR(100) NOT NULL,
    topic VARCHAR(200) NOT NULL,
    partition_key VARCHAR(200) NOT NULL,
    payload TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE,
    attempts INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX idx_outbox_pending ON outbox_events (created_at) WHERE published_at IS NULL;
