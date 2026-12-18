export type ApiBook = {
  id: string
  isbn: string
  title: string
  author: string
  publisher: string | null
  publishedYear: number | null
  category: string | null
  totalCopies: number
  availableCopies: number
  createdAt: string
  updatedAt: string
}

export type ApiPage<T> = { content: T[]; totalElements: number; totalPages: number; number: number; size: number }
export type ApiUser = { id: string; fullName: string; email: string; role: 'USER' | 'ADMIN'; createdAt: string }
export type ApiSession = { accessToken: string; tokenType: string; expiresIn: number; user: ApiUser }
export type ApiBorrowing = { id: string; bookId: string; borrowerEmail: string; borrowedAt: string; dueAt: string; returnedAt: string | null; status: 'BORROWED' | 'RETURNED' }
export type BorrowRequest = { requestId: string; bookId: string; status: string; borrowingId: string | null; failureReason: string | null; createdAt: string; updatedAt: string }
export type ReservationStatus = 'QUEUED' | 'READY_FOR_PICKUP' | 'CANCELLED' | 'FULFILLED'
export type ApiReservation = { id: string; bookId: string; borrowerEmail: string; pickupBranch: string; status: ReservationStatus; requestedAt: string; pickupBy: string | null }
export type ApiNotification = { id: string; eventType: 'BookBorrowed' | 'BookReturned'; recipient: string; status: string; createdAt: string; bookId: string | null; borrowingId: string | null; readAt: string | null; unread: boolean }
export type CirculationReport = { from: string; to: string; checkouts: number; returns: number; netLoans: number; daily: { day: string; checkouts: number; returns: number }[] }
export type BookStats = { totalTitles: number; totalCopies: number; availableCopies: number }
export type BorrowingStats = { totalRecords: number; active: number; returned: number; dueToday: number; overdue: number; newThisMonth: number }
export type UserStats = { totalUsers: number; administrators: number; newThisMonth: number }

export class ApiError extends Error {
  constructor(message: string, readonly status: number) { super(message); this.name = 'ApiError' }
}

async function request<T>(path: string, options: RequestInit = {}, token?: string): Promise<T> {
  const headers = new Headers(options.headers)
  if (options.body && !headers.has('Content-Type')) headers.set('Content-Type', 'application/json')
  if (token) headers.set('Authorization', `Bearer ${token}`)
  const response = await fetch(`/api${path}`, { ...options, headers })
  if (!response.ok) {
    const body = await response.text()
    let message = body
    try { message = JSON.parse(body).message || JSON.parse(body).detail || body } catch { /* Keep the plain response text. */ }
    throw new ApiError(message || `Request failed (${response.status})`, response.status)
  }
  if (response.status === 204) return undefined as T
  return response.json() as Promise<T>
}

export const api = {
  listBooks: (query: string, page = 0, size = 8) => request<ApiPage<ApiBook>>(`/books?${new URLSearchParams({ ...(query ? { query } : {}), page: String(page), size: String(size) })}`),
  getBook: (id: string) => request<ApiBook>(`/books/${encodeURIComponent(id)}`),
  bookStats: () => request<BookStats>('/books/stats'),
  createBook: (book: { isbn: string; title: string; author: string; category: string; totalCopies: number; availableCopies: number }) => request<ApiBook>('/books', { method: 'POST', body: JSON.stringify(book) }),
  login: (email: string, password: string) => request<ApiSession>('/auth/login', { method: 'POST', body: JSON.stringify({ email, password }) }),
  register: (fullName: string, email: string, password: string) => request<ApiSession>('/auth/register', { method: 'POST', body: JSON.stringify({ fullName, email, password }) }),
  me: (token: string) => request<ApiUser>('/users/me', {}, token),
  myBorrowings: (token: string, page = 0) => request<ApiPage<ApiBorrowing>>(`/borrowings/me?page=${page}&size=20`, {}, token),
  allBorrowings: (token: string, page = 0) => request<ApiPage<ApiBorrowing>>(`/borrowings?page=${page}&size=20`, {}, token),
  borrowingStats: (token: string) => request<BorrowingStats>('/borrowings/stats', {}, token),
  borrow: (token: string, bookId: string) => request<BorrowRequest>('/borrowings', { method: 'POST', headers: { 'Idempotency-Key': crypto.randomUUID() }, body: JSON.stringify({ bookId }) }, token),
  borrowRequest: (token: string, requestId: string) => request<BorrowRequest>(`/borrowings/requests/${requestId}`, {}, token),
  returnBook: (token: string, borrowingId: string) => request<ApiBorrowing>(`/borrowings/${borrowingId}/return`, { method: 'POST' }, token),
  reservations: (token: string, member: boolean, page = 0) => request<ApiPage<ApiReservation>>(`/reservations${member ? '/me' : ''}?page=${page}&size=20`, {}, token),
  createReservation: (token: string, bookId: string, pickupBranch: string) => request<ApiReservation>('/reservations', { method: 'POST', body: JSON.stringify({ bookId, pickupBranch }) }, token),
  cancelReservation: (token: string, id: string) => request<ApiReservation>(`/reservations/${id}`, { method: 'DELETE' }, token),
  updateReservation: (token: string, id: string, status: ReservationStatus) => request<ApiReservation>(`/reservations/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }, token),
  users: (token: string, query: string, role: string, page = 0, size = 8) => request<ApiPage<ApiUser>>(`/users?${new URLSearchParams({ ...(query ? { query } : {}), ...(role ? { role } : {}), page: String(page), size: String(size) })}`, {}, token),
  createUser: (token: string, fullName: string, email: string, password: string) => request<ApiUser>('/users', { method: 'POST', body: JSON.stringify({ fullName, email, password }) }, token),
  userStats: (token: string) => request<UserStats>('/users/stats', {}, token),
  notifications: (token: string, page = 0, unreadOnly = false) => request<ApiPage<ApiNotification>>(`/notifications/me?page=${page}&size=20&unreadOnly=${unreadOnly}`, {}, token),
  unreadCount: (token: string) => request<{ unreadCount: number }>('/notifications/unread-count', {}, token),
  markNotificationRead: (token: string, id: string) => request<void>(`/notifications/${id}/read`, { method: 'PATCH' }, token),
  markAllNotificationsRead: (token: string) => request<{ unreadCount: number }>('/notifications/me/read-all', { method: 'POST' }, token),
  circulationReport: (token: string, from: string, to: string) => request<CirculationReport>(`/reports/circulation?from=${from}&to=${to}`, {}, token),
}

const TOKEN_KEY = 'libraflow.accessToken'
const USER_KEY = 'libraflow.user'

export function loadSession(): { token: string; user: ApiUser | null } {
  const token = localStorage.getItem(TOKEN_KEY) || ''
  try { return { token, user: JSON.parse(localStorage.getItem(USER_KEY) || 'null') as ApiUser | null } }
  catch { return { token, user: null } }
}

export function saveSession(session: ApiSession) {
  localStorage.setItem(TOKEN_KEY, session.accessToken)
  localStorage.setItem(USER_KEY, JSON.stringify(session.user))
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}
