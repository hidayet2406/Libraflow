import { useState } from 'react'
import { ArrowDown, ArrowLeft, ArrowRight, ArrowUpRight, Bell, BookOpen, Check, ChevronDown, CircleHelp, Command, Filter, LayoutDashboard, Library, LogOut, Menu, MoreHorizontal, Plus, Search, Settings, ShieldCheck, Users, X, Repeat2, CalendarDays, ChartNoAxesColumnIncreasing, MapPin, UserRound, Download, Clock3, ArrowDownUp, Inbox, Sparkles, type LucideIcon } from 'lucide-react'
import type { ReactNode } from 'react'
import type { ScreenId } from './types'
import type { ApiUser } from './api'

export const iconMap: Record<string, LucideIcon> = { dashboard: LayoutDashboard, books: BookOpen, borrowings: Repeat2, reservations: CalendarDays, users: Users, notifications: Bell, reports: ChartNoAxesColumnIncreasing, settings: Settings, catalog: Library, search: Search, pin: MapPin, help: CircleHelp, plus: Plus, user: UserRound, filter: Filter, download: Download, shield: ShieldCheck, clock: Clock3, sort: ArrowDownUp, inbox: Inbox, sparkle: Sparkles, check: Check, calendar: CalendarDays }

export function Icon({ name, size = 16, className = '' }: { name: string; size?: number; className?: string }) {
  const I = iconMap[name] ?? BookOpen
  return <I size={size} strokeWidth={1.8} className={className} aria-hidden="true" />
}

const adminNav: { id: ScreenId; label: string; icon: string; group: string }[] = [
  { id: 'dashboard', label: 'Dashboard', icon: 'dashboard', group: 'WORKSPACE' },
  { id: 'books', label: 'Books', icon: 'books', group: 'WORKSPACE' },
  { id: 'borrowings', label: 'Borrowings', icon: 'borrowings', group: 'WORKSPACE' },
  { id: 'reservations', label: 'Reservations', icon: 'reservations', group: 'WORKSPACE' },
  { id: 'users', label: 'Users', icon: 'users', group: 'WORKSPACE' },
  { id: 'notifications', label: 'Notifications', icon: 'notifications', group: 'MANAGEMENT' },
  { id: 'reports', label: 'Reports', icon: 'reports', group: 'MANAGEMENT' },
  { id: 'settings', label: 'Settings', icon: 'settings', group: 'MANAGEMENT' },
]
const memberNav: { id: ScreenId; label: string; icon: string; group: string }[] = [
  { id: 'catalog', label: 'Explore catalog', icon: 'books', group: 'LIBRARY' },
  { id: 'borrowings', label: 'My borrowings', icon: 'borrowings', group: 'LIBRARY' },
  { id: 'reservations', label: 'My reservations', icon: 'reservations', group: 'LIBRARY' },
  { id: 'notifications', label: 'Notifications', icon: 'notifications', group: 'ACCOUNT' },
  { id: 'settings', label: 'Account settings', icon: 'settings', group: 'ACCOUNT' },
]

export function Sidebar({ screen, navigate, open, close, isMember, authUser, onSignIn, onSignOut }: { screen: ScreenId; navigate: (id: ScreenId) => void; open: boolean; close: () => void; isMember: boolean; authUser?: ApiUser | null; onSignIn?: () => void; onSignOut?: () => void }) {
  const nav = isMember ? memberNav : adminNav
  return <>
    {open && <button className="mobile-scrim" aria-label="Close menu" onClick={close} />}
    <aside className={`sidebar ${open ? 'sidebar-open' : ''}`}>
      <div className="sidebar-top">
        <button className="brand" onClick={() => navigate(isMember ? 'catalog' : 'dashboard')} aria-label="LibraFlow home"><span className="brand-icon"><Library size={20} /></span><span>LibraFlow</span></button>
        <button className="workspace-switch"><span className="workspace-mark"><MapPin size={15} /></span><span className="workspace-copy"><b>{isMember ? 'Central Library' : 'Metro Library Network'}</b><small>{isMember ? 'Home branch' : 'All branches'}</small></span><ChevronDown size={14} /></button>
        {['WORKSPACE', 'MANAGEMENT'].map((g) => {
          const items = nav.filter((item) => item.group === (isMember ? (g === 'WORKSPACE' ? 'LIBRARY' : 'ACCOUNT') : g))
          if (!items.length) return null
          return <div className="nav-group" key={g}><div className="nav-label">{isMember ? (g === 'WORKSPACE' ? 'LIBRARY' : 'ACCOUNT') : g}</div>{items.map((item) => <button key={item.id} onClick={() => { navigate(item.id); close() }} className={`nav-item ${screen === item.id ? 'active' : ''}`}><Icon name={item.icon} size={16} /><span>{item.label}</span>{item.id === 'notifications' && !isMember && <b className="nav-count">3</b>}</button>)}</div>
        })}
      </div>
      <div className="sidebar-bottom"><button className="profile-button" onClick={onSignIn}><span className="avatar"><img src="/assets/profile-placeholder.jpg" alt=""/></span><span className="profile-copy"><b>{authUser?.fullName || 'Guest'}</b><small>{authUser ? authUser.role === 'ADMIN' ? 'Administrator account' : 'Library account' : 'Not signed in'}</small></span><ChevronDown size={14} /></button><button className="logout" onClick={authUser ? onSignOut : onSignIn}><LogOut size={15} />{authUser ? 'Log out' : 'Sign in'}</button></div>
    </aside>
  </>
}

export function Topbar({ setSearch, onMenu, search, isMember, authUser, onSignIn, onSignOut }: { setSearch: (v: string) => void; onMenu: () => void; search: string; isMember: boolean; authUser?: ApiUser | null; onSignIn?: () => void; onSignOut?: () => void }) {
  const [profileOpen,setProfileOpen]=useState(false)
  const name = authUser?.fullName || 'Guest'
  const role = authUser ? authUser.role === 'ADMIN' ? 'Administrator account' : 'Library account' : 'Not signed in'
  return <header className="topbar"><button className="mobile-menu icon-button" onClick={onMenu} aria-label="Open menu"><Menu size={20} /></button><button className="mobile-brand brand"><span className="brand-icon"><Library size={18} /></span><b>LibraFlow</b></button><label className="global-search"><Search size={16} /><input aria-label="Search books, members, or records" placeholder={isMember ? 'Search the catalog…' : 'Search books, members, or records…'} value={search} onChange={(e) => setSearch(e.target.value)} /><kbd><Command size={10} /> K</kbd></label><div className="top-actions"><button className="icon-button" aria-label="Help" title="Help"><CircleHelp size={18} /></button><button className="icon-button notification-button" aria-label="Notifications" title="Notifications"><Bell size={18} /><i /></button><span className="top-divider" /><div className="profile-wrap"><button className="top-profile" aria-label="Account menu" onClick={()=>setProfileOpen(o=>!o)}><span className="avatar"><img src="/assets/profile-placeholder.jpg" alt=""/></span><span><b>{name}</b><small>{role}</small></span><ChevronDown size={14} /></button>{profileOpen&&<div className="profile-menu"><b>{name}</b><small>{role}</small>{authUser ? <button onClick={()=>{setProfileOpen(false);onSignOut?.()}}>Sign out</button> : <button onClick={()=>{setProfileOpen(false);onSignIn?.()}}>Sign in to your account</button>}</div>}</div></div></header>
}

export function Button({ children, onClick, variant = 'primary', className = '', type = 'button', disabled = false }: { children: ReactNode; onClick?: () => void; variant?: 'primary' | 'secondary' | 'quiet'; className?: string; type?: 'button' | 'submit'; disabled?: boolean }) { return <button type={type} className={`button ${variant} ${className}`} onClick={onClick} disabled={disabled}>{children}</button> }
export function PageHeading({ title, description, action }: { title: string; description: string; action?: ReactNode }) { return <div className="page-heading"><div><div className="breadcrumb"><span>{title === 'Explore the catalog' ? 'Library' : 'Workspace'}</span><span>/</span><b>{title === 'Explore the catalog' ? 'Explore catalog' : title}</b></div><h1>{title}</h1><p>{description}</p></div>{action && <div className="heading-action">{action}</div>}</div> }
export function Panel({ children, className = '' }: { children: ReactNode; className?: string }) { return <section className={`panel ${className}`}>{children}</section> }
export function Metric({ icon, label, value, trend, tone = 'blue' }: { icon: string; label: string; value: string; trend?: string; tone?: 'blue' | 'green' | 'violet' }) { return <div className="metric-card"><div className="metric-title"><span className={`metric-icon ${tone}`}><Icon name={icon} size={16} /></span><span>{label}</span></div><strong>{value}</strong>{trend && <small className="trend"><ArrowUpRight size={13} />{trend} <span>vs. last month</span></small>}</div> }
export function Status({ children }: { children: string }) { const style = children.toLowerCase().includes('overdue') ? 'red' : children.toLowerCase().includes('today') ? 'amber' : children.toLowerCase().includes('ready') || children.toLowerCase().includes('available') || children.toLowerCase().includes('active') || children.toLowerCase().includes('returned') ? 'green' : children.toLowerCase().includes('invite') || children.toLowerCase().includes('transit') ? 'violet' : 'blue'; return <span className={`status ${style}`}><i />{children}</span> }
export function Tabs({ values, active, onChange }: { values: string[]; active: string; onChange: (v: string) => void }) { return <div className="tabs" role="tablist">{values.map((value) => <button key={value} role="tab" aria-selected={active === value} onClick={() => onChange(value)} className={active === value ? 'selected' : ''}>{value}</button>)}</div> }
export function Field({ placeholder, value, onChange, ariaLabel }: { placeholder: string; value: string; onChange: (v: string) => void; ariaLabel?: string }) { return <label className="table-search"><Search size={14} /><input aria-label={ariaLabel || placeholder} placeholder={placeholder} value={value} onChange={(e) => onChange(e.target.value)} /></label> }
export function SelectButton({ value, options, onChange, icon }: { value: string; options: string[]; onChange: (v: string) => void; icon?: string }) { return <label className="select-button">{icon && <Icon name={icon} size={14} />}<select value={value} onChange={(e) => onChange(e.target.value)} aria-label={value}>{options.map((opt) => <option key={opt}>{opt}</option>)}</select><ChevronDown size={13} /></label> }
export function Pagination({ current, total, onChange }: { current: number; total: number; onChange: (n: number) => void }) { return <div className="pagination"><span>Showing {total === 0 ? '0' : `${(current-1)*8+1}–${Math.min(current*8, total)}`} · {total.toLocaleString()} results</span><div><button onClick={() => onChange(Math.max(1, current - 1))} disabled={current === 1}><ArrowLeft size={13} />Previous</button><b>{current}</b><button onClick={() => onChange(current + 1)} disabled={current*8>=total}><span className="next-label">Next</span><ArrowRight size={13} /></button></div></div> }
export function Toast({ message, close }: { message: string; close: () => void }) { if (!message) return null; return <div className="toast" role="status"><span><Check size={15} /></span>{message}<button onClick={close} aria-label="Dismiss"><X size={15} /></button></div> }
export function EmptyState({ title = 'No results found', description = 'Try changing your search or filters.' }: { title?: string; description?: string }) { return <div className="empty-state"><span><Search size={20} /></span><b>{title}</b><p>{description}</p></div> }
export function LoadingState() { return <div className="loading-state" role="status" aria-label="Loading records">{Array.from({length:5},(_,i)=><div className="loading-row" key={i}><i/><span><b/><small/></span><em/></div>)}</div> }
export function ErrorState({ retry }: { retry:()=>void }) { return <div className="empty-state error-state" role="alert"><span><X size={20}/></span><b>Couldn’t load these records</b><p>Please try again.</p><button onClick={retry}>Retry</button></div> }

export function SearchableTable({ columns, rows, empty = false }: { columns: string[]; rows: ReactNode[][]; empty?: boolean }) {
  const [sort, setSort] = useState<{ column: string; direction: 1 | -1 } | null>(null)
  if (empty) return <EmptyState />
  const textOf=(value:ReactNode):string=>{if(typeof value==='string'||typeof value==='number')return String(value);if(Array.isArray(value))return value.map(textOf).join(' ');if(value&&typeof value==='object'&&'props'in value)return textOf((value as {props:{children?:ReactNode}}).props.children);return ''}
  const visibleRows=sort?[...rows].sort((a,b)=>textOf(a[columns.indexOf(sort.column)]).localeCompare(textOf(b[columns.indexOf(sort.column)]))*sort.direction):rows
  return <div className="table-scroll"><table><thead><tr>{columns.map((c, i) => <th key={c}><button onClick={() => setSort(sort?.column===c?{column:c,direction:sort.direction===1?-1:1}:{column:c,direction:1})}>{c}{i === 0 && <ArrowDown size={11} />}</button></th>)}</tr></thead><tbody>{visibleRows.map((row, i) => <tr key={i}>{row.map((cell, j) => <td key={j}>{cell}</td>)}</tr>)}</tbody></table></div>
}

export function SectionTitle({ title, subtitle, action }: { title: string; subtitle: string; action?: ReactNode }) { return <div className="section-title"><div><h2>{title}</h2><p>{subtitle}</p></div>{action}</div> }
export function IconButton({ children, label, onClick }: { children: ReactNode; label: string; onClick?: () => void }) { return <button className="icon-button" aria-label={label} onClick={onClick}>{children}<MoreHorizontal className="sr-only" /></button> }
