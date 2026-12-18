package com.libraflow.bookservice.messaging.event;

public final class EventTypes {
    private EventTypes() { }
    public static final String BOOK_BORROW_REQUESTED = "BookBorrowRequested";
    public static final String BOOK_RESERVED = "BookReserved";
    public static final String BOOK_RESERVATION_FAILED = "BookReservationFailed";
    public static final String BOOK_RESERVATION_CANCELLED = "BookReservationCancelled";
    public static final String BOOK_RESERVATION_RELEASED = "BookReservationReleased";
}
