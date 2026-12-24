import { useEffect, useState } from 'react'
import { motion } from 'framer-motion'
import { ArrowRight, BookOpenCheck, ShieldCheck } from 'lucide-react'
import api from '../lib/api'
import OrgFlowLogo from './OrgFlowLogo.jsx'

function errorMessage(error) {
  return error.response?.data?.message ?? error.response?.data?.error ?? 'Unable to sign in. Check the backend and your credentials.'
}

export default function LoginPage({ onAuthenticated }) {
  const [accounts, setAccounts] = useState([])
  const [username, setUsername] = useState('admin')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    api.get('/auth/demo-accounts').then(({ data }) => {
      setAccounts(data)
      setError('')
    }).catch(() => {
      setError('The API is unavailable. Start the backend and confirm its MySQL connection.')
    })
  }, [])

  async function submit(event) {
    event.preventDefault()
    setError('')
    setLoading(true)
    try {
      await api.get('/auth/csrf')
      const { data } = await api.post('/auth/login', { username, password })
      onAuthenticated(data)
    } catch (requestError) {
      setError(errorMessage(requestError))
    } finally {
      setLoading(false)
    }
  }

  return (
    <main className="grid min-h-screen bg-white lg:grid-cols-[1.05fr_0.95fr]">
      <section className="relative hidden overflow-hidden bg-slate-950 px-12 py-14 text-white lg:flex lg:flex-col lg:justify-between xl:px-20">
        <div className="absolute -right-28 -top-28 h-96 w-96 rounded-full border border-white/10" />
        <div className="absolute -right-12 -top-12 h-64 w-64 rounded-full border border-white/10" />
        <OrgFlowLogo className="relative" light subtitle="Coaching institute management" />
        <div className="relative max-w-xl">
          <span className="rounded-full border border-indigo-300/30 bg-indigo-400/10 px-3 py-1.5 text-xs font-medium text-indigo-200">Coaching, made clear.</span>
          <h1 className="mt-7 text-5xl font-semibold leading-[1.12] tracking-tight xl:text-6xl">A better way to run your institute.</h1>
          <p className="mt-6 max-w-lg text-base leading-7 text-slate-300">Bring enquiries, admissions, attendance, and fee collection together in one focused workspace.</p>
          <div className="mt-10 grid grid-cols-3 gap-3">
            {[['01', 'Enquiries'], ['02', 'Attendance'], ['03', 'Collections']].map(([number, title]) => <div key={title} className="rounded-xl border border-white/10 bg-white/[0.04] p-4"><small className="text-xs text-indigo-300">{number}</small><p className="mt-2 text-sm font-medium">{title}</p></div>)}
          </div>
        </div>
        <p className="relative text-xs text-slate-500">ORGFLOW · DEMO MODE</p>
      </section>
      <section className="flex items-center justify-center px-5 py-10 sm:px-10">
        <motion.div className="w-full max-w-md" initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }}>
          <OrgFlowLogo className="mb-8 lg:hidden" subtitle="Coaching management" />
          <div className="mb-8">
            <span className="text-xs font-semibold uppercase tracking-[0.16em] text-indigo-600">Welcome back</span>
            <h2 className="mt-2 text-3xl font-semibold tracking-tight text-slate-950">Sign in to your workspace</h2>
            <p className="mt-2 text-sm text-slate-500">Use a demo account to explore OrgFlow.</p>
          </div>
          <form onSubmit={submit} className="space-y-4">
            <label className="block text-xs font-semibold text-slate-700">Username<input required autoComplete="username" value={username} onChange={(event) => setUsername(event.target.value)} className="mt-2 h-11 w-full rounded-lg border border-slate-200 px-3 text-sm outline-none focus:border-indigo-500 focus:ring-4 focus:ring-indigo-100" /></label>
            <label className="block text-xs font-semibold text-slate-700">Password<input required type="password" autoComplete="current-password" value={password} onChange={(event) => setPassword(event.target.value)} className="mt-2 h-11 w-full rounded-lg border border-slate-200 px-3 text-sm outline-none focus:border-indigo-500 focus:ring-4 focus:ring-indigo-100" /></label>
            {error && <p role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-sm text-rose-700">{error}</p>}
            <button disabled={loading} className="flex h-11 w-full items-center justify-center gap-2 rounded-lg bg-indigo-600 text-sm font-semibold text-white transition hover:bg-indigo-700 disabled:opacity-60">
              {loading ? 'Signing in…' : 'Sign in'} {!loading && <ArrowRight size={16} />}
            </button>
          </form>
          <div className="mt-7 rounded-xl border border-slate-200 bg-slate-50 p-4">
            <div className="mb-3 flex items-center gap-2 text-xs font-semibold text-slate-700"><ShieldCheck size={15} className="text-indigo-600" /> Demo accounts</div>
            <div className="space-y-2">
              {accounts.map((account) => (
                <button key={account.username} type="button" onClick={() => { setUsername(account.username); setPassword(account.password); setError('') }} className="flex w-full items-center justify-between rounded-lg bg-white px-3 py-2 text-left ring-1 ring-slate-200 transition hover:ring-indigo-300">
                  <span><strong className="block text-xs">{account.role}</strong><small className="text-[11px] text-slate-500">{account.username} · {account.password}</small></span>
                  <BookOpenCheck size={15} className="text-slate-400" />
                </button>
              ))}
              {!accounts.length && <p className="text-xs leading-5 text-slate-500">Demo account details appear when the API is available.</p>}
            </div>
          </div>
          <p className="mt-5 text-center text-[11px] text-slate-400">Demo credentials are for local demonstration only.</p>
        </motion.div>
      </section>
    </main>
  )
}
