CREATE TABLE idempotency_records (
    id UUID PRIMARY KEY,
    borrower_email VARCHAR(254) NOT NULL,
    idempotency_key VARCHAR(200) NOT NULL,
    book_id UUID NOT NULL,
    request_id UUID NOT NULL REFERENCES borrow_sagas(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_idempotency_user_key UNIQUE (borrower_email, idempotency_key)
);
