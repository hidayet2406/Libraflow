CREATE TABLE reservations (
    id UUID PRIMARY KEY,
    book_id UUID NOT NULL,
    borrower_email VARCHAR(254) NOT NULL,
    pickup_branch VARCHAR(120) NOT NULL,
    status VARCHAR(24) NOT NULL,
    requested_at TIMESTAMPTZ NOT NULL,
    pickup_by TIMESTAMPTZ,
    CONSTRAINT chk_reservations_status CHECK (status IN ('QUEUED', 'READY_FOR_PICKUP', 'CANCELLED', 'FULFILLED'))
);

CREATE INDEX idx_reservations_user_date ON reservations (borrower_email, requested_at DESC);
CREATE INDEX idx_reservations_book_status ON reservations (book_id, status);
