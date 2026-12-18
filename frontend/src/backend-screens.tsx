import { useEffect, useMemo, useRef, useState } from 'react'
import { ArrowRight, BookOpen, Check, Download, MapPin, Plus } from 'lucide-react'
import { api, type ApiBook, type ApiBorrowing, type ApiNotification, type ApiReservation, type ApiUser, type CirculationReport, type ReservationStatus } from './api'
import { Button, EmptyState, ErrorState, Field, LoadingState, Metric, PageHeading, Pagination, Panel, SearchableTable, SectionTitle, SelectButton, Status, Tabs } from './components'
import type { ScreenId } from './types'

type Props = {
  search: string
  onToast: (message: string) => void
  navigate: (id: ScreenId) => void
  onAction?: (action: string) => void
  accessToken?: string
  onSignIn?: () => void
  isMember?: boolean
}

const pageSize = 8
const dateLabel = (value: string) => new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(new Date(value))

export function BooksScreen({ search, onAction }: Props) {
  const [query, setQuery] = useState('')
  const [tab, setTab] = useState('All titles')
  const [category, setCategory] = useState('All categories')
  const [page, setPage] = useState(1)
  const [refresh, setRefresh] = useState(0)
  const [data, setData] = useState<ApiBook[]>([])
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)
  const activeQuery = (search || query).trim()

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    setError(false)
    const timer = window.setTimeout(() => {
      api.listBooks(activeQuery, page - 1, pageSize).then(result => {
        if (cancelled) return
        setData(result.content)
        setTotal(result.totalElements)
        setLoading(false)
      }).catch(() => { if (!cancelled) { setError(true); setLoading(false) } })
    }, activeQuery ? 250 : 0)
    return () => { cancelled = true; window.clearTimeout(timer) }
  }, [activeQuery, page, refresh])
  useEffect(() => {
    const refreshBooks = () => setRefresh(value => value + 1)
    window.addEventListener('libraflow:books-updated', refreshBooks)
    window.addEventListener('focus', refreshBooks)
    return () => {
      window.removeEventListener('libraflow:books-updated', refreshBooks)
      window.removeEventListener('focus', refreshBooks)
    }
  }, [])

  const categories = ['All categories', ...new Set(data.map(book => book.category).filter((value): value is string => Boolean(value)))]
  const rows = useMemo(() => data.filter(book =>
    (tab === 'All titles' || (tab === 'Available' ? book.availableCopies > 0 : book.availableCopies === 0)) &&
    (category === 'All categories' || book.category === category)
  ).map(book => [
    <div className="book-title-cell" key={book.id}><span className="row-icon"><BookOpen size={15}/></span><span><b>{book.title}</b><small>{book.author}</small></span></div>,
    book.category || '—', book.isbn, `${book.availableCopies} / ${book.totalCopies}`,
    <Status key={`${book.id}-status`}>{book.availableCopies ? 'Available' : 'On loan'}</Status>, ''
  ]), [data, tab, category])

  return <><PageHeading title="Book catalog" description="Manage titles, inventory, and availability across your library network." action={<Button onClick={() => onAction?.('Add New Book')}><Plus size={15}/>Add New Book</Button>}/>
    <div className="metrics-grid"><Metric icon="books" label="Titles in catalog" value={total.toLocaleString()}/><Metric icon="check" label="Available copies on this page" value={data.reduce((sum, book) => sum + book.availableCopies, 0).toLocaleString()} tone="green"/><Metric icon="borrowings" label="Total copies on this page" value={data.reduce((sum, book) => sum + book.totalCopies, 0).toLocaleString()}/></div>
    <Panel className="directory-panel"><SectionTitle title="All titles" subtitle="Live catalogue data from the LibraFlow book service."/><Tabs values={['All titles','Available','On loan']} active={tab} onChange={value => { setTab(value); setPage(1) }}/>
      <div className="table-toolbar"><Field placeholder="Search by title, author, or ISBN…" value={query} onChange={value => { setQuery(value); setPage(1) }}/><div className="toolbar-filters"><SelectButton value="All branches" options={['All branches']} icon="pin" onChange={() => undefined}/><SelectButton value={category} options={categories} icon="filter" onChange={value => { setCategory(value); setPage(1) }}/></div></div>
      {loading ? <LoadingState/> : error ? <ErrorState retry={() => setRefresh(value => value + 1)}/> : <SearchableTable columns={['Book title','Genre','ISBN','Copies available','Status','']} rows={rows} empty={rows.length === 0}/>}
      {!loading && !error && <Pagination current={page} total={total} onChange={setPage}/>}</Panel>
  </>
}

export function CatalogScreen({ search, onToast, navigate, accessToken, onSignIn }: Props) {
  const [query, setQuery] = useState('')
  const [genre, setGenre] = useState('All genres')
  const [branch, setBranch] = useState('Central Library')
  const [sort, setSort] = useState('Title A–Z')
  const [books, setBooks] = useState<ApiBook[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)
  const [refresh, setRefresh] = useState(0)
  const [busyId, setBusyId] = useState('')
  const mounted = useRef(true)
  const activeQuery = (search || query).trim()

  useEffect(() => {
    mounted.current = true
    const refreshBooks = () => setRefresh(value => value + 1)
    window.addEventListener('libraflow:books-updated', refreshBooks)
    window.addEventListener('focus', refreshBooks)
    return () => {
      mounted.current = false
      window.removeEventListener('libraflow:books-updated', refreshBooks)
      window.removeEventListener('focus', refreshBooks)
    }
  }, [])

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    setError(false)
    const timer = window.setTimeout(() => api.listBooks(activeQuery, 0, 100).then(result => {
      if (!cancelled) { setBooks(result.content); setLoading(false) }
    }).catch(() => { if (!cancelled) { setError(true); setLoading(false) } }), activeQuery ? 250 : 0)
    return () => { cancelled = true; window.clearTimeout(timer) }
  }, [activeQuery, refresh])

  const genres = ['All genres', ...new Set(books.map(book => book.category).filter((value): value is string => Boolean(value)))]
  const shown = useMemo(() => books.filter(book => (genre === 'All genres' || book.category === genre))
    .sort((a, b) => sort === 'Title Z–A' ? b.title.localeCompare(a.title) : sort === 'Available now' ? b.availableCopies - a.availableCopies : a.title.localeCompare(b.title)), [books, genre, sort])

  async function requestBorrow(book: ApiBook) {
    if (!accessToken) { onSignIn?.(); return }
    setBusyId(book.id)
    try {
      let request = await api.borrow(accessToken, book.id)
      for (let attempt = 0; request.status === 'REQUESTED' && attempt < 45; attempt++) {
        await new Promise(resolve => window.setTimeout(resolve, 1000))
        request = await api.borrowRequest(accessToken, request.requestId)
      }
      window.dispatchEvent(new Event('libraflow:books-updated'))
      if (!mounted.current) return
      if (request.status === 'BORROWED') onToast('Book borrowed successfully.')
      else if (request.status === 'REQUESTED') onToast('The request is still processing. Check My borrowings shortly.')
      else onToast(request.failureReason || 'The borrowing request could not be completed.')
    } catch (error) {
      if (mounted.current) onToast(error instanceof Error ? error.message : 'Could not check the borrowing request.')
    } finally { if (mounted.current) setBusyId('') }
  }

  async function placeReservation(book: ApiBook) {
    if (!accessToken) { onSignIn?.(); return }
    setBusyId(book.id)
    try {
      const reservation = await api.createReservation(accessToken, book.id, branch)
      onToast(reservation.status === 'READY_FOR_PICKUP' ? `Reserved for pickup at ${branch}.` : 'Added to the reservation queue.')
      if (reservation.status === 'READY_FOR_PICKUP') window.dispatchEvent(new Event('libraflow:books-updated'))
    } catch (error) { onToast(error instanceof Error ? error.message : 'Could not place the reservation.') }
    finally { setBusyId('') }
  }

  return <><PageHeading title="Explore the catalog" description="Find your next read from the live library catalogue."/>
    <div className="member-glance"><span className="metric-icon"><BookOpen size={17}/></span><span><b>Your library at a glance</b><small>Your borrowing history and due dates appear in your account.</small></span><Button variant="secondary" onClick={() => navigate('borrowings')}>My borrowings</Button><Button variant="secondary" onClick={() => navigate('reservations')}>My reservations <ArrowRight size={13}/></Button></div>
    <Panel className="catalog-toolbar"><Field placeholder="Search by title, author, or ISBN…" value={query} onChange={setQuery}/><SelectButton value={branch} options={['Central Library','Riverside Branch','West End Branch']} icon="pin" onChange={setBranch}/><SelectButton value={genre} options={genres} icon="filter" onChange={setGenre}/></Panel>
    <div className="catalog-title"><div><h2>Library catalogue</h2><p>Availability and copy counts are loaded from the book service.</p></div><SelectButton value={sort} options={['Title A–Z','Title Z–A','Available now']} onChange={setSort}/></div>
    {loading ? <LoadingState/> : error ? <ErrorState retry={() => setRefresh(value => value + 1)}/> : shown.length === 0 ? <EmptyState title="No books in the catalogue yet" description="Try another search, or add titles from the book management screen."/> : <div className="catalog-grid">{shown.map((book, index) => <Panel className="catalog-card" key={book.id}>
      <div className={`book-cover ${['blue','sand','sage','rose'][index % 4]}`}><small>{(book.category || 'LIBRARY').toUpperCase()}</small><b>{book.title.split(' ').slice(0, 4).map((word, i) => <span key={`${word}-${i}`}>{word}</span>)}</b><i>{book.author}</i><div className="cover-art"><BookOpen size={28}/></div></div>
      <small className="genre-label">{book.category || 'Uncategorized'}</small><h3>{book.title}</h3><p>{book.author}</p><div className="card-rule"/><Status>{book.availableCopies > 0 ? `${book.availableCopies} available` : 'On loan'}</Status>
      <Button variant="secondary" onClick={() => requestBorrow(book)} disabled={Boolean(busyId) || book.availableCopies < 1}>{busyId === book.id ? 'Processing…' : book.availableCopies > 0 ? 'Borrow this book' : 'Unavailable'} <ArrowRight size={13}/></Button>
      <Button variant="quiet" onClick={() => placeReservation(book)} disabled={busyId === book.id}>{busyId === book.id ? 'Saving…' : 'Reserve pickup'} <ArrowRight size={13}/></Button>
    </Panel>)}</div>}
    <Panel className="pickup-banner"><span className="metric-icon"><MapPin size={16}/></span><span><b>Network inventory</b><small>Book availability is shared across the distributed library catalogue.</small></span></Panel>
  </>
}

export function BorrowingsScreen({ accessToken, onSignIn, isMember }: Props) {
  const [items, setItems] = useState<ApiBorrowing[]>([])
  const [bookNames, setBookNames] = useState<Record<string, string>>({})
  const [loading, setLoading] = useState(Boolean(accessToken))
  const [error, setError] = useState(false)
  const [refresh, setRefresh] = useState(0)
  const [busyId, setBusyId] = useState('')
  useEffect(() => {
    if (!accessToken) { setItems([]); setLoading(false); return }
    let cancelled = false
    setLoading(true); setError(false)
    const request = isMember ? api.myBorrowings(accessToken) : api.allBorrowings(accessToken)
    request.then(async result => {
      if (cancelled) return
      setItems(result.content)
      const bookIds = [...new Set(result.content.map(item => item.bookId))]
      const titles = await Promise.all(bookIds.map(async id => {
        try { return [id, (await api.getBook(id)).title] as const }
        catch { return [id, ''] as const }
      }))
      if (!cancelled) {
        setBookNames(current => ({ ...current, ...Object.fromEntries(titles.filter(([, title]) => title)) }))
        setLoading(false)
      }
    })
      .catch(() => { if (!cancelled) { setError(true); setLoading(false) } })
    return () => { cancelled = true }
  }, [accessToken, isMember, refresh])

  async function returnBook(id: string) {
    if (!accessToken) return
    setBusyId(id)
    try { await api.returnBook(accessToken, id); setRefresh(value => value + 1); window.dispatchEvent(new Event('libraflow:books-updated')) }
    catch { setError(true) }
    finally { setBusyId('') }
  }
  const rows = items.map(item => [<span key={item.id}><b>{bookNames[item.bookId] || `Book ${item.bookId.slice(0, 8)}`}</b><small className="cell-sub">{item.borrowerEmail} · {item.id.slice(0, 8)}</small></span>, '—', dateLabel(item.dueAt), <Status key={`${item.id}-status`}>{item.status === 'BORROWED' ? 'Borrowed' : 'Returned'}</Status>, item.status === 'BORROWED' && isMember ? <Button key={`${item.id}-return`} variant="secondary" onClick={() => returnBook(item.id)} disabled={busyId === item.id}>{busyId === item.id ? 'Returning…' : 'Return'}</Button> : '—'])

  return <><PageHeading title={isMember?'My borrowings':'Borrowings'} description="Track current loans and due dates from LibraFlow circulation records."/>
    <Panel className="directory-panel"><SectionTitle title="Borrowing history" subtitle="Records from the authenticated LibraFlow account."/>
      {!accessToken ? <div className="empty-state"><b>Sign in to view borrowing records</b><p>Log in with your library account to see current loans.</p><Button onClick={onSignIn}>Sign in</Button></div> : loading ? <LoadingState/> : error ? <ErrorState retry={() => setRefresh(value => value + 1)}/> : <SearchableTable columns={['Book / borrower','Branch','Due date','Status','Action']} rows={rows} empty={rows.length === 0}/>}
    </Panel>
  </>
}

function SignInRequired({ onSignIn, description = 'Sign in to access live LibraFlow records.' }: { onSignIn?: () => void; description?: string }) {
  return <div className="empty-state"><b>Sign in required</b><p>{description}</p><Button onClick={onSignIn}>Sign in</Button></div>
}

export function UsersScreen({ accessToken, onSignIn, search, onAction }: Props) {
  const [query, setQuery] = useState('')
  const [role, setRole] = useState('All roles')
  const [page, setPage] = useState(1)
  const [refresh, setRefresh] = useState(0)
  const [users, setUsers] = useState<ApiUser[]>([])
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(Boolean(accessToken))
  const [error, setError] = useState(false)
  const activeQuery = (search || query).trim()
  useEffect(() => {
    if (!accessToken) { setUsers([]); setLoading(false); return }
    let cancelled = false
    setLoading(true); setError(false)
    api.users(accessToken, activeQuery, role === 'All roles' ? '' : role, page - 1).then(result => {
      if (!cancelled) { setUsers(result.content); setTotal(result.totalElements); setLoading(false) }
    }).catch(() => { if (!cancelled) { setError(true); setLoading(false) } })
    return () => { cancelled = true }
  }, [accessToken, activeQuery, role, page, refresh])
  useEffect(() => { const listener = () => setRefresh(value => value + 1); window.addEventListener('libraflow:users-updated', listener); return () => window.removeEventListener('libraflow:users-updated', listener) }, [])
  const rows = users.map(user => [<span key={user.id}><b>{user.fullName}</b><small className="cell-sub">{user.email}</small></span>, user.role === 'ADMIN' ? 'Administrator' : 'Member', '—', dateLabel(user.createdAt), <Status key={`${user.id}-status`}>Active</Status>, ''])
  return <><PageHeading title="Users" description="Manage registered library accounts." action={<Button onClick={() => onAction?.('Register User')}><Plus size={15}/>Register User</Button>}/>
    <Panel className="directory-panel"><SectionTitle title="User directory" subtitle="Live user records; access is limited to administrators."/><div className="table-toolbar"><Field placeholder="Search by name or email…" value={query} onChange={value => { setQuery(value); setPage(1) }}/><div className="toolbar-filters"><SelectButton value={role} options={['All roles','USER','ADMIN']} onChange={value => { setRole(value); setPage(1) }}/></div></div>
      {!accessToken ? <SignInRequired onSignIn={onSignIn} description="Sign in with an administrator account to view the user directory."/> : loading ? <LoadingState/> : error ? <ErrorState retry={() => setRefresh(value => value + 1)}/> : <SearchableTable columns={['Name and email','Role','Home branch','Joined','Status','']} rows={rows} empty={rows.length === 0}/>}
      {accessToken && !loading && !error && <Pagination current={page} total={total} onChange={setPage}/>}</Panel>
  </>
}

export function ReservationsScreen({ accessToken, onSignIn, isMember, search, onToast }: Props) {
  const [items, setItems] = useState<ApiReservation[]>([])
  const [books, setBooks] = useState<ApiBook[]>([])
  const [loading, setLoading] = useState(Boolean(accessToken))
  const [error, setError] = useState(false)
  const [busyId, setBusyId] = useState('')
  const [refresh, setRefresh] = useState(0)
  useEffect(() => {
    if (!accessToken) { setItems([]); setLoading(false); return }
    let cancelled = false
    setLoading(true); setError(false)
    Promise.all([api.reservations(accessToken, Boolean(isMember)), api.listBooks('', 0, 100)]).then(([result, inventory]) => {
      if (!cancelled) { setItems(result.content); setBooks(inventory.content); setLoading(false) }
    }).catch(() => { if (!cancelled) { setError(true); setLoading(false) } })
    return () => { cancelled = true }
  }, [accessToken, isMember, refresh])
  const bookNames = new Map(books.map(book => [book.id, book.title]))
  const shown = items.filter(item => `${bookNames.get(item.bookId) || item.bookId} ${item.borrowerEmail} ${item.pickupBranch} ${item.id}`.toLowerCase().includes(search.toLowerCase()))
  async function update(id: string, status: ReservationStatus | 'CANCELLED') {
    if (!accessToken) return
    setBusyId(id)
    try { if (status === 'CANCELLED') await api.cancelReservation(accessToken, id); else await api.updateReservation(accessToken, id, status); setRefresh(value => value + 1); onToast('Reservation updated.') }
    catch (reason) { onToast(reason instanceof Error ? reason.message : 'Could not update this reservation.') }
    finally { setBusyId('') }
  }
  const rows = shown.map(item => [<span key={item.id}><b>{bookNames.get(item.bookId) || `Book ${item.bookId.slice(0, 8)}`}</b><small className="cell-sub">{item.id.slice(0, 8)} · {item.borrowerEmail}</small></span>, item.borrowerEmail, item.pickupBranch, item.pickupBy ? dateLabel(item.pickupBy) : '—', <Status key={`${item.id}-status`}>{item.status.replace(/_/g, ' ')}</Status>, item.status === 'QUEUED' && !isMember ? <Button key={`${item.id}-ready`} variant="secondary" onClick={() => update(item.id, 'READY_FOR_PICKUP')} disabled={busyId === item.id}>Mark ready</Button> : item.status !== 'CANCELLED' && item.status !== 'FULFILLED' ? <Button key={`${item.id}-cancel`} variant="secondary" onClick={() => update(item.id, 'CANCELLED')} disabled={busyId === item.id}>Cancel</Button> : '—'])
  return <><PageHeading title={isMember?'My reservations':'Reservations'} description="Track hold queue status and pickup windows."/>
    <Panel className="directory-panel"><SectionTitle title="Hold requests" subtitle="Reservations are stored by the borrowing service."/>
      {!accessToken ? <SignInRequired onSignIn={onSignIn} description="Sign in to view and manage reservation records."/> : loading ? <LoadingState/> : error ? <ErrorState retry={() => setRefresh(value => value + 1)}/> : <SearchableTable columns={['Book title','Member','Pickup branch','Pickup by','Status','Action']} rows={rows} empty={rows.length === 0}/>}
    </Panel>
  </>
}

function noticeText(item: ApiNotification, bookName?: string) {
  const title = item.eventType === 'BookBorrowed' ? 'Book borrowed' : 'Book returned'
  const book = bookName || (item.bookId ? `Book ${item.bookId.slice(0, 8)}` : 'A library book')
  return { title, description: `${book} was ${item.eventType === 'BookBorrowed' ? 'borrowed' : 'returned'}.`, time: dateLabel(item.createdAt) }
}

export function NotificationsScreen({ accessToken, onSignIn, search, onToast }: Props) {
  const [items, setItems] = useState<ApiNotification[]>([])
  const [books, setBooks] = useState<ApiBook[]>([])
  const [tab, setTab] = useState('All activity')
  const [unread, setUnread] = useState(0)
  const [loading, setLoading] = useState(Boolean(accessToken))
  const [error, setError] = useState(false)
  const [refresh, setRefresh] = useState(0)
  useEffect(() => {
    if (!accessToken) { setItems([]); setLoading(false); return }
    let cancelled = false
    setLoading(true); setError(false)
    Promise.all([api.notifications(accessToken), api.unreadCount(accessToken), api.listBooks('', 0, 100)]).then(([page, count, inventory]) => {
      if (!cancelled) { setItems(page.content); setUnread(count.unreadCount); setBooks(inventory.content); setLoading(false) }
    }).catch(() => { if (!cancelled) { setError(true); setLoading(false) } })
    return () => { cancelled = true }
  }, [accessToken, refresh])
  const bookNames = new Map(books.map(book => [book.id, book.title]))
  const shown = items.filter(item => (tab !== 'Unread' || item.unread) && (() => { const text=noticeText(item, item.bookId ? bookNames.get(item.bookId) : undefined); return `${text.title} ${text.description}`.toLowerCase().includes(search.toLowerCase()) })())
  async function markRead(id: string) { if (!accessToken) return; try { await api.markNotificationRead(accessToken,id); setRefresh(value=>value+1) } catch { onToast('Could not update the notification.') } }
  async function markAllRead() { if (!accessToken) return; try { await api.markAllNotificationsRead(accessToken); setRefresh(value=>value+1) } catch { onToast('Could not update notifications.') } }
  return <><PageHeading title="Notifications" description="Your delivered circulation updates." action={<Button variant="secondary" onClick={markAllRead} disabled={!accessToken || unread===0}><Check size={14}/>Mark all as read</Button>}/>
    <Panel className="inbox-panel"><SectionTitle title="Activity inbox" subtitle="Borrowing and return messages delivered to your account." action={<span className="unread-count">{unread} unread</span>}/><Tabs values={['All activity','Unread']} active={tab} onChange={setTab}/>
      {!accessToken ? <SignInRequired onSignIn={onSignIn} description="Sign in to view notifications for your account."/> : loading ? <LoadingState/> : error ? <ErrorState retry={() => setRefresh(value => value+1)}/> : shown.length===0 ? <EmptyState title="No notifications yet" description="Borrow and return events sent to your account appear here."/> : shown.map(item => {const text=noticeText(item,item.bookId?bookNames.get(item.bookId):undefined); return <button className={`notice-row ${item.unread?'unread':''}`} key={item.id} onClick={()=>item.unread&&markRead(item.id)}><span className="notice-icon calendar"><Check size={16}/></span><span className="notice-copy"><b>{text.title}</b><small>{text.description}</small></span><span className="notice-time">{text.time}</span>{item.unread&&<i className="unread-dot"/>}</button>})}
    </Panel>
  </>
}

export function ReportsScreen({ accessToken, onSignIn }: Props) {
  const [report, setReport] = useState<CirculationReport | null>(null)
  const [from, setFrom] = useState(() => { const date=new Date();date.setDate(date.getDate()-6);return date.toISOString().slice(0,10) })
  const [to, setTo] = useState(() => new Date().toISOString().slice(0,10))
  const [loading, setLoading] = useState(Boolean(accessToken))
  const [error, setError] = useState(false)
  const [refresh, setRefresh] = useState(0)
  useEffect(() => {
    if (!accessToken) { setReport(null); setLoading(false); return }
    let cancelled=false;setLoading(true);setError(false)
    api.circulationReport(accessToken,from,to).then(value=>{if(!cancelled){setReport(value);setLoading(false)}}).catch(()=>{if(!cancelled){setError(true);setLoading(false)}})
    return()=>{cancelled=true}
  },[accessToken,from,to,refresh])
  function exportReport(){if(!report)return;const csv=['Date,Checkouts,Returns',...report.daily.map(day=>`${day.day},${day.checkouts},${day.returns}`)].join('\n');const url=URL.createObjectURL(new Blob([csv],{type:'text/csv'}));const anchor=document.createElement('a');anchor.href=url;anchor.download='libraflow-circulation-report.csv';anchor.click();URL.revokeObjectURL(url)}
  return <><PageHeading title="Reports" description="Circulation totals calculated from borrowing and return records." action={<Button onClick={exportReport} disabled={!report}><Download size={14}/>Export report</Button>}/>
    <Panel className="report-filters"><label className="select-button">From<input aria-label="Report from date" type="date" value={from} onChange={event=>setFrom(event.target.value)}/></label><label className="select-button">To<input aria-label="Report to date" type="date" value={to} onChange={event=>setTo(event.target.value)}/></label><small>All network records · UTC</small></Panel>
    {!accessToken ? <Panel><SignInRequired onSignIn={onSignIn} description="Sign in with an administrator account to view circulation reports."/></Panel> : loading ? <LoadingState/> : error ? <ErrorState retry={()=>setRefresh(value=>value+1)}/> : report&&<><div className="metrics-grid report-metrics"><Metric icon="borrowings" label="Checkouts" value={report.checkouts.toLocaleString()}/><Metric icon="books" label="Returns" value={report.returns.toLocaleString()}/><Metric icon="check" label="Net loans" value={report.netLoans.toLocaleString()}/><Metric icon="calendar" label="Days in range" value={report.daily.length.toString()}/></div><Panel><SectionTitle title="Daily circulation" subtitle={`${report.from} – ${report.to}`}/><div className="report-daily-list">{report.daily.map(day=><div className="share-row" key={day.day}><div><span>{day.day}</span><b>{day.checkouts} checkouts · {day.returns} returns</b></div><i><em style={{width:`${report.checkouts?Math.max(4,day.checkouts/report.checkouts*100):0}%`}}/></i></div>)}</div></Panel></>}
  </>
}
