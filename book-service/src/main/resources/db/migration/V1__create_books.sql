CREATE TABLE books (
    id UUID PRIMARY KEY,
    isbn VARCHAR(17) NOT NULL UNIQUE,
    title VARCHAR(200) NOT NULL,
    author VARCHAR(160) NOT NULL,
    publisher VARCHAR(160),
    published_year INTEGER,
    category VARCHAR(80),
    total_copies INTEGER NOT NULL,
    available_copies INTEGER NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT chk_books_copies CHECK (total_copies >= 0 AND available_copies >= 0 AND available_copies <= total_copies),
    CONSTRAINT chk_books_published_year CHECK (published_year IS NULL OR published_year BETWEEN 1 AND 9999)
);

CREATE INDEX idx_books_title ON books (LOWER(title));
CREATE INDEX idx_books_author ON books (LOWER(author));
