import type { Book, Loan, Notice, Reservation, UserRecord } from './types'

export const branches = ['Central Library', 'Riverside Branch', 'West End Branch']
export const books: Book[] = [
  { title: 'The Midnight Library', author: 'Matt Haig', genre: 'Fiction', isbn: '9780525559474', available: 12, copies: 18, status: 'Available' },
  { title: 'Atomic Habits', author: 'James Clear', genre: 'Self-development', isbn: '9780735211292', available: 24, copies: 32, status: 'Available' },
  { title: 'The Design of Everyday Things', author: 'Don Norman', genre: 'Design', isbn: '9780465050659', available: 8, copies: 15, status: 'Available' },
  { title: 'Pachinko', author: 'Min Jin Lee', genre: 'Historical fiction', isbn: '9781455563937', available: 6, copies: 14, status: 'Available' },
  { title: 'The Creative Act', author: 'Rick Rubin', genre: 'Creativity', isbn: '9780593652886', available: 0, copies: 8, status: 'On loan' },
  { title: 'Educated', author: 'Tara Westover', genre: 'Memoir', isbn: '9780399590504', available: 11, copies: 16, status: 'Available' },
  { title: 'Deep Work', author: 'Cal Newport', genre: 'Productivity', isbn: '9781455586691', available: 15, copies: 22, status: 'Available' },
  { title: 'The House in the Cerulean Sea', author: 'TJ Klune', genre: 'Fantasy', isbn: '9781250217288', available: 4, copies: 10, status: 'Available' },
]

export const loans: Loan[] = [
  { title: 'The Midnight Library', loanId: 'LN-20381', member: 'Maya Chen', branch: branches[0], due: 'Dec 24, 2026', status: 'Borrowed' },
  { title: 'Atomic Habits', loanId: 'LN-20219', member: 'Library member', branch: branches[1], due: 'Dec 12, 2026', status: 'Returned' },
  { title: 'The Design of Everyday Things', loanId: 'LN-20117', member: 'Noah Williams', branch: branches[2], due: 'Dec 9, 2026', status: 'Overdue' },
  { title: 'Pachinko', loanId: 'LN-20365', member: 'Amara Patel', branch: branches[0], due: 'Dec 23, 2026', status: 'Borrowed' },
  { title: 'The Creative Act', loanId: 'LN-20352', member: 'Luis Rivera', branch: branches[1], due: 'Dec 22, 2026', status: 'Borrowed' },
  { title: 'Educated', loanId: 'LN-20128', member: 'Iris Park', branch: branches[2], due: 'Dec 10, 2026', status: 'Due today' },
  { title: 'Deep Work', loanId: 'LN-20096', member: 'Priya Shah', branch: branches[0], due: 'Dec 8, 2026', status: 'Overdue' },
  { title: 'The House in the Cerulean Sea', loanId: 'LN-20311', member: 'Eli Carter', branch: branches[1], due: 'Dec 20, 2026', status: 'Borrowed' },
]

export const reservations: Reservation[] = [
  { title: 'The Creative Act', id: 'RS-01844', member: 'Library member', branch: branches[0], pickup: '—', status: 'Queued' },
  { title: 'Pachinko', id: 'RS-01837', member: 'Amara Patel', branch: branches[2], pickup: 'Dec 13, 2026', status: 'Ready for pickup' },
  { title: 'Deep Work', id: 'RS-01821', member: 'Maya Chen', branch: branches[1], pickup: '—', status: 'In transit' },
  { title: 'The Midnight Library', id: 'RS-01815', member: 'Noah Williams', branch: branches[0], pickup: 'Dec 12, 2026', status: 'Ready for pickup' },
  { title: 'Educated', id: 'RS-01811', member: 'Iris Park', branch: branches[1], pickup: '—', status: 'Queued' },
  { title: 'Atomic Habits', id: 'RS-01798', member: 'Luis Rivera', branch: branches[2], pickup: '—', status: 'In transit' },
  { title: 'The House in the Cerulean Sea', id: 'RS-01792', member: 'Eli Carter', branch: branches[1], pickup: 'Dec 11, 2026', status: 'Ready for pickup' },
  { title: 'The Design of Everyday Things', id: 'RS-01775', member: 'Priya Shah', branch: branches[0], pickup: '—', status: 'Queued' },
]

export const users: UserRecord[] = []

export const initialNotices: Notice[] = [
  { id: 1, title: 'Overdue loan at West End Branch', description: 'Noah Williams’s loan for The Design of Everyday Things was due yesterday.', time: '12 min ago', type: 'alert', unread: true, category: 'Circulation' },
  { id: 2, title: 'Reservation ready for pickup', description: 'Pachinko is ready for Amara Patel at West End Branch through Dec 13.', time: '46 min ago', type: 'calendar', unread: true, category: 'Reservations' },
  { id: 3, title: 'Transfer dispatched', description: 'A copy of Deep Work is on its way to Riverside Branch for Maya Chen.', time: '1 hr ago', type: 'transfer', unread: true, category: 'Circulation' },
  { id: 4, title: 'New member invited', description: 'Iris Park was invited to join West End Branch.', time: '2 hr ago', type: 'user', category: 'System' },
  { id: 5, title: 'Inventory reconciliation completed', description: 'Central Library reconciled 6,120 catalog copies.', time: '4:24 PM', type: 'book', category: 'System' },
  { id: 6, title: 'Branch sync completed', description: 'All three branches successfully synced catalog and circulation records.', time: '3:10 PM', type: 'check', category: 'System' },
]
