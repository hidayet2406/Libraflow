CREATE TABLE borrowings (
    id UUID PRIMARY KEY,
    book_id UUID NOT NULL,
    borrower_email VARCHAR(254) NOT NULL,
    borrowed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    due_at TIMESTAMP WITH TIME ZONE NOT NULL,
    returned_at TIMESTAMP WITH TIME ZONE,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT chk_borrowings_status CHECK (status IN ('BORROWED', 'RETURNED')),
    CONSTRAINT chk_borrowings_due_date CHECK (due_at > borrowed_at)
);

CREATE INDEX idx_borrowings_borrower_email ON borrowings (borrower_email, borrowed_at DESC);
CREATE INDEX idx_borrowings_book_id ON borrowings (book_id);
