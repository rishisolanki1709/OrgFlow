import { useEffect, useState } from 'react'
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { motion } from 'framer-motion'
import {
  Activity, AlertTriangle, BarChart3, Bell, BookOpen, GraduationCap, LayoutDashboard,
  LogOut, Menu, Search, Settings, UserRound, Users, Wallet, X,
} from 'lucide-react'
import api from '../lib/api'
import OrgFlowLogo from './OrgFlowLogo.jsx'

const currentDate = new Intl.DateTimeFormat('en', { dateStyle: 'medium' }).format(new Date())

const navigation = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard, roles: ['ADMIN', 'RECEPTIONIST', 'TEACHER'] },
  { to: '/enquiries', label: 'Enquiries', icon: Users, roles: ['ADMIN', 'RECEPTIONIST'] },
  { to: '/students', label: 'Students', icon: GraduationCap, roles: ['ADMIN', 'RECEPTIONIST', 'TEACHER'] },
  { to: '/attendance', label: 'Attendance', icon: Activity, roles: ['ADMIN', 'TEACHER'] },
  { to: '/courses', label: 'Courses & batches', icon: BookOpen, roles: ['ADMIN', 'RECEPTIONIST', 'TEACHER'] },
  { to: '/fees', label: 'Fees & payments', icon: Wallet, roles: ['ADMIN', 'RECEPTIONIST'] },
  { to: '/staff', label: 'Staff management', icon: UserRound, roles: ['ADMIN'] },
  { to: '/reports', label: 'Reports', icon: BarChart3, roles: ['ADMIN', 'RECEPTIONIST', 'TEACHER'] },
  { to: '/settings', label: 'Settings', icon: Settings, roles: ['ADMIN'] },
]

export default function AppShell({ user, onLogout }) {
  const location = useLocation()
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const [search, setSearch] = useState('')
  const [error, setError] = useState('')
  const [logoutPrompt, setLogoutPrompt] = useState(false)
  const [loggingOut, setLoggingOut] = useState(false)
  const [brand, setBrand] = useState('OrgFlow Coaching Centre')
  const activePage = navigation.find((item) => item.to === location.pathname)

  useEffect(() => {
    const loadSettings = () => api.get('/settings')
      .then(({ data }) => setBrand(data.instituteName || 'OrgFlow Coaching Centre'))
      .catch((requestError) => setError(requestError.response?.data?.message ?? 'Could not load institute branding settings.'))
    loadSettings()
    window.addEventListener('orgflow:settings-updated', loadSettings)
    return () => window.removeEventListener('orgflow:settings-updated', loadSettings)
  }, [])

  async function logout() {
    setError('')
    setLoggingOut(true)
    try {
      await api.post('/auth/logout')
      setLogoutPrompt(false)
      onLogout()
      navigate('/')
    } catch {
      setError('Unable to sign out. Please try again.')
      setLogoutPrompt(false)
    } finally {
      setLoggingOut(false)
    }
  }

  function submitSearch(event) {
    event.preventDefault()
    const term = search.trim()
    if (term) navigate(`/students?search=${encodeURIComponent(term)}`)
  }

  const links = navigation.filter((item) => item.roles.includes(user.role))

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      {open && <button className="fixed inset-0 z-30 bg-slate-950/35 lg:hidden" aria-label="Close navigation" onClick={() => setOpen(false)} />}
      <aside className={`fixed inset-y-0 left-0 z-40 flex w-64 flex-col border-r border-slate-200 bg-white transition-transform lg:translate-x-0 ${open ? 'translate-x-0' : '-translate-x-full'}`}>
        <div className="flex h-[76px] items-center justify-between border-b border-slate-100 px-5">
          <Link to="/dashboard" onClick={() => setOpen(false)}><OrgFlowLogo subtitle={brand} /></Link>
          <button className="rounded-lg p-2 text-slate-500 lg:hidden" onClick={() => setOpen(false)} aria-label="Close menu"><X size={18} /></button>
        </div>
        <div className="px-4 pt-5">
          <span className="rounded-full border border-indigo-100 bg-indigo-50 px-2.5 py-1 text-[10px] font-bold tracking-[0.14em] text-indigo-700">DEMO MODE</span>
          <p className="mt-5 px-2 text-[10px] font-bold uppercase tracking-[0.16em] text-slate-400">Workspace</p>
        </div>
        <nav className="mt-2 flex-1 space-y-1 overflow-y-auto px-3">
          {links.map(({ to, label, icon: Icon }) => {
            const selected = location.pathname === to
            return (
              <Link key={to} to={to} onClick={() => setOpen(false)}
                className={`flex items-center gap-3 rounded-lg px-3 py-2.5 text-[13px] font-medium transition ${selected ? 'bg-indigo-50 text-indigo-700' : 'text-slate-600 hover:bg-slate-50 hover:text-slate-950'}`}>
                <Icon size={17} strokeWidth={selected ? 2.2 : 1.8} />
                {label}
              </Link>
            )
          })}
        </nav>
        <div className="border-t border-slate-100 p-4">
          <div className="flex items-center gap-3 rounded-xl bg-slate-50 p-3">
            <span className="grid h-9 w-9 place-items-center rounded-full bg-indigo-100 text-xs font-bold text-indigo-700">
              {user.fullName.split(' ').map((part) => part[0]).slice(0, 2).join('')}
            </span>
            <span className="min-w-0 flex-1"><strong className="block truncate text-xs">{user.fullName}</strong><small className="text-[11px] text-slate-500">{user.role.toLowerCase()}</small></span>
            <button onClick={() => setLogoutPrompt(true)} className="rounded-md p-1.5 text-slate-500 hover:bg-white hover:text-rose-600" aria-label="Sign out"><LogOut size={16} /></button>
          </div>
        </div>
      </aside>
      <div className="min-h-screen lg:pl-64">
        <header className="sticky top-0 z-20 flex h-[76px] items-center gap-4 border-b border-slate-200 bg-white/95 px-4 backdrop-blur sm:px-7">
          <button className="rounded-lg p-2 text-slate-600 hover:bg-slate-100 lg:hidden" aria-label="Open menu" onClick={() => setOpen(true)}><Menu size={19} /></button>
          <div className="min-w-0 flex-1">
            <h1 className="truncate text-sm font-semibold">{activePage?.label ?? 'Institute workspace'}</h1>
            <p className="mt-0.5 hidden text-[11px] text-slate-500 sm:block">Workspace <span className="mx-1 text-slate-300">/</span> {activePage?.label ?? 'Dashboard'}</p>
          </div>
          <form onSubmit={submitSearch} className="hidden h-9 w-64 items-center gap-2 rounded-lg border border-slate-200 bg-slate-50 px-3 md:flex">
            <Search size={15} className="text-slate-400" />
            <input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search students..." className="w-full bg-transparent text-xs outline-none placeholder:text-slate-400" aria-label="Search students" />
            <kbd className="rounded border border-slate-200 bg-white px-1 text-[10px] text-slate-400">↵</kbd>
          </form>
          <span className="hidden text-xs text-slate-500 sm:block">{currentDate}</span>
          <span className="rounded-full bg-slate-100 p-2 text-slate-500" title="Notifications"><Bell size={16} /></span>
          <span className="grid h-8 w-8 place-items-center rounded-full bg-indigo-100 text-[11px] font-bold text-indigo-700">{user.fullName[0]}</span>
        </header>
        {error && <div role="alert" className="mx-5 mt-4 rounded-lg border border-rose-200 bg-rose-50 px-4 py-2 text-sm text-rose-700">{error}</div>}
        <motion.div key={location.pathname} initial={{ opacity: 0, y: 5 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.18 }}>
          <Outlet />
        </motion.div>
      </div>
      {logoutPrompt && <div className="fixed inset-0 z-[100] grid place-items-center bg-slate-950/45 p-4 backdrop-blur-sm">
        <section role="alertdialog" aria-modal="true" aria-labelledby="logout-title" className="w-full max-w-sm rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl">
          <span className="grid h-11 w-11 place-items-center rounded-xl bg-amber-50 text-amber-600"><AlertTriangle size={20} /></span>
          <h2 id="logout-title" className="mt-4 text-lg font-semibold">Sign out of OrgFlow?</h2>
          <p className="mt-2 text-sm leading-6 text-slate-500">Your session will end on this device. You can sign in again at any time.</p>
          <div className="mt-6 flex justify-end gap-2">
            <button autoFocus disabled={loggingOut} onClick={() => setLogoutPrompt(false)} className="rounded-lg border border-slate-200 px-4 py-2 text-xs font-semibold text-slate-600 hover:bg-slate-50 disabled:opacity-60">Stay signed in</button>
            <button disabled={loggingOut} onClick={logout} className="rounded-lg bg-rose-600 px-4 py-2 text-xs font-semibold text-white hover:bg-rose-700 disabled:opacity-60">{loggingOut ? 'Signing out…' : 'Sign out'}</button>
          </div>
        </section>
      </div>}
    </div>
  )
}
