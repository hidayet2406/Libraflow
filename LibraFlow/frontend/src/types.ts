export type ScreenId = 'dashboard' | 'books' | 'borrowings' | 'reservations' | 'users' | 'notifications' | 'reports' | 'settings' | 'catalog'
export type Notice = { id: number; title: string; description: string; time: string; type: 'alert' | 'calendar' | 'transfer' | 'user' | 'book' | 'check'; unread?: boolean; category: string }
export type Book = { title: string; author: string; genre: string; isbn: string; available: number; copies: number; status: string }
export type Loan = { title: string; loanId: string; member: string; branch: string; due: string; status: string }
export type Reservation = { title: string; id: string; member: string; branch: string; pickup: string; status: string }
export type UserRecord = { name: string; email: string; role: string; branch: string; joined: string; status: string }
