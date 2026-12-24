import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight, ArrowUpRight, Banknote, BookOpen, CircleHelp, GraduationCap, Users, Wallet } from 'lucide-react'
import {
  Area, AreaChart, Bar, BarChart, CartesianGrid, Cell, Pie, PieChart, ResponsiveContainer,
  Tooltip, XAxis, YAxis,
} from 'recharts'
import api from '../lib/api'

const money = (value) => new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(value ?? 0)

function StatCard({ label, value, detail, icon: Icon, accent = 'indigo' }) {
  const color = accent === 'emerald' ? 'bg-emerald-50 text-emerald-700' : accent === 'amber' ? 'bg-amber-50 text-amber-700' : accent === 'sky' ? 'bg-sky-50 text-sky-700' : 'bg-indigo-50 text-indigo-700'
  return (
    <article className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex items-start justify-between"><p className="text-xs font-medium text-slate-500">{label}</p><span className={`rounded-lg p-2 ${color}`}><Icon size={17} /></span></div>
      <p className="mt-4 text-2xl font-semibold tracking-tight text-slate-950">{value}</p>
      <p className="mt-1 text-[11px] text-slate-500">{detail}</p>
    </article>
  )
}

function ChartCard({ title, caption, children }) {
  return <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><div className="mb-4"><h2 className="text-sm font-semibold">{title}</h2><p className="mt-1 text-xs text-slate-500">{caption}</p></div><div className="h-64">{children}</div></section>
}

export default function DashboardPage({ user }) {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const refresh = useCallback(() => {
    api.get('/dashboard/summary').then(({ data: response }) => {
      setData(response)
      setError('')
    }).catch((requestError) => {
      setError(requestError.response?.data?.message ?? 'Could not load dashboard data from the API.')
    }).finally(() => setLoading(false))
  }, [])

  useEffect(refresh, [refresh])

  if (loading && !data) return <div className="p-8 text-sm text-slate-500">Loading live institute data…</div>
  if (error && !data) return <div className="m-7 rounded-xl border border-rose-200 bg-rose-50 p-5 text-sm text-rose-800">{error}<button onClick={refresh} className="ml-3 font-semibold underline">Retry</button></div>

  const attendance = data?.todayAttendance ?? {}
  const quickActions = [
    ...(user.role !== 'TEACHER' ? [{ label: 'Add enquiry', to: '/enquiries', icon: Users }] : []),
    ...(user.role !== 'RECEPTIONIST' ? [{ label: 'Mark attendance', to: '/attendance', icon: BookOpen }] : []),
    ...(user.role !== 'TEACHER' ? [{ label: 'Collect a fee', to: '/fees', icon: Banknote }] : []),
  ]
  const recentPayments = data?.recentPayments ?? []
  const stats = [
    { label: 'Total students', value: data?.totalStudents ?? 0, detail: 'Across your institute', icon: GraduationCap },
    { label: 'Active students', value: data?.activeStudents ?? 0, detail: 'Currently enrolled', icon: Users, accent: 'sky' },
    ...(user.role === 'ADMIN' ? [{ label: 'Total staff', value: data?.totalStaff ?? 0, detail: 'Active team members', icon: Users, accent: 'sky' }] : []),
    ...(user.role !== 'TEACHER' ? [
      { label: 'New enquiries', value: data?.newEnquiries ?? 0, detail: 'Awaiting first contact', icon: ArrowUpRight, accent: 'amber' },
      { label: "Today's collection", value: money(data?.todayCollection), detail: 'Collected today', icon: Banknote, accent: 'emerald' },
      { label: 'Monthly collection', value: money(data?.monthlyCollection), detail: 'Payments this month', icon: Banknote, accent: 'emerald' },
      { label: 'Outstanding fees', value: money(data?.outstandingFees), detail: 'Remaining balances', icon: Wallet, accent: 'amber' },
    ] : []),
  ]

  return (
    <main className="space-y-6 p-4 sm:p-7">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div><p className="text-xs font-medium text-indigo-600">INSTITUTE OVERVIEW</p><h2 className="mt-1 text-2xl font-semibold tracking-tight">Good day, {user.fullName.split(' ')[0]}</h2><p className="mt-1 text-sm text-slate-500">Here’s what’s happening at your institute.</p></div>
        <Link to="/reports" className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50">View reports <ArrowRight size={14} /></Link>
      </div>
      {error && <p role="alert" className="rounded-lg border border-amber-200 bg-amber-50 px-4 py-2 text-xs text-amber-800">{error}</p>}
      <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {stats.map((stat) => <StatCard key={stat.label} {...stat} />)}
      </section>
      {user.role !== 'TEACHER' && <section className="grid gap-4 xl:grid-cols-[1.55fr_1fr]">
        <ChartCard title="Fee collection" caption="Recorded payments · last six months">
          <ResponsiveContainer width="100%" height="100%"><AreaChart data={data?.monthlyCollections ?? []} margin={{ left: 0, right: 12, top: 8 }}>
            <defs><linearGradient id="feesFill" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor="#4f46e5" stopOpacity={0.2} /><stop offset="95%" stopColor="#4f46e5" stopOpacity={0} /></linearGradient></defs>
            <CartesianGrid vertical={false} stroke="#eef2f7" /><XAxis dataKey="month" tick={{ fontSize: 10 }} axisLine={false} tickLine={false} /><YAxis tick={{ fontSize: 10 }} axisLine={false} tickLine={false} tickFormatter={(value) => `${Math.round(value / 1000)}k`} />
            <Tooltip formatter={(value) => money(value)} /><Area type="monotone" dataKey="amount" stroke="#4f46e5" strokeWidth={2.5} fill="url(#feesFill)" />
          </AreaChart></ResponsiveContainer>
        </ChartCard>
        <ChartCard title="Course distribution" caption="Enrolled students by course">
          <ResponsiveContainer width="100%" height="100%"><PieChart><Pie data={data?.courseDistribution ?? []} dataKey="students" nameKey="course" innerRadius={62} outerRadius={91} paddingAngle={3}>
            {(data?.courseDistribution ?? []).map((item, index) => <Cell key={item.course} fill={['#4f46e5', '#0ea5e9', '#10b981', '#f59e0b', '#8b5cf6'][index % 5]} />)}
          </Pie><Tooltip /></PieChart></ResponsiveContainer>
        </ChartCard>
      </section>}
      <section className="grid gap-4 xl:grid-cols-3">
        <ChartCard title="Admission trend" caption="New registrations by month">
          <ResponsiveContainer width="100%" height="100%"><BarChart data={data?.admissionTrends ?? []}><CartesianGrid vertical={false} stroke="#eef2f7" /><XAxis dataKey="month" tick={{ fontSize: 10 }} axisLine={false} tickLine={false} /><YAxis allowDecimals={false} tick={{ fontSize: 10 }} axisLine={false} tickLine={false} /><Tooltip /><Bar dataKey="admissions" fill="#6366f1" radius={[5, 5, 0, 0]} /></BarChart></ResponsiveContainer>
        </ChartCard>
        <ChartCard title="Today's attendance" caption="Present, absent, and leave">
          <div className="flex h-full flex-col justify-center gap-5 px-2">
            {[['Present', attendance.present, 'bg-emerald-500'], ['Absent', attendance.absent, 'bg-rose-400'], ['Leave', attendance.leave, 'bg-amber-400']].map(([label, value, color]) => <div key={label}><div className="mb-2 flex justify-between text-xs"><span className="text-slate-600">{label}</span><strong>{value ?? 0}</strong></div><div className="h-2 overflow-hidden rounded-full bg-slate-100"><div className={`h-full rounded-full ${color}`} style={{ width: `${attendance.total ? (value / attendance.total) * 100 : 0}%` }} /></div></div>)}
            <p className="text-xs text-slate-500">Attendance rate <strong className="text-slate-800">{attendance.percentage ?? 0}%</strong></p>
          </div>
        </ChartCard>
        <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="text-sm font-semibold">Quick actions</h2><p className="mt-1 text-xs text-slate-500">Common tasks for your role</p>
          <div className="mt-4 space-y-2">{quickActions.map(({ label, to, icon: Icon }) => <Link key={to} to={to} className="flex items-center justify-between rounded-lg border border-slate-100 px-3 py-3 text-xs font-medium text-slate-700 transition hover:border-indigo-200 hover:bg-indigo-50/50"><span className="flex items-center gap-2"><Icon size={15} className="text-indigo-600" />{label}</span><ArrowRight size={14} className="text-slate-400" /></Link>)}</div>
          <div className="mt-3 rounded-lg bg-slate-50 p-3"><div className="flex items-center gap-2 text-xs font-semibold"><CircleHelp size={14} className="text-indigo-600" /> Demo guide</div><p className="mt-1 text-[11px] leading-5 text-slate-500">Try the receptionist flow: enquiry → admission → fee receipt.</p></div>
        </section>
      </section>
      {user.role !== 'TEACHER' && <section className="rounded-xl border border-slate-200 bg-white shadow-sm">
        <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4"><div><h2 className="text-sm font-semibold">Recent fee transactions</h2><p className="mt-1 text-xs text-slate-500">Latest payments recorded in the system</p></div><Link to="/fees" className="text-xs font-semibold text-indigo-700 hover:text-indigo-900">All payments</Link></div>
        <div className="overflow-x-auto"><table className="w-full min-w-[600px] text-left text-xs"><thead className="bg-slate-50 text-[10px] uppercase tracking-wide text-slate-500"><tr><th className="px-5 py-3">Receipt</th><th className="px-5 py-3">Student</th><th className="px-5 py-3">Method</th><th className="px-5 py-3">Date</th><th className="px-5 py-3 text-right">Amount</th></tr></thead><tbody className="divide-y divide-slate-100">{recentPayments.map((payment) => <tr key={payment.id} className="hover:bg-slate-50/70"><td className="px-5 py-3 font-medium text-indigo-700">{payment.receiptNumber}</td><td className="px-5 py-3 font-medium">{payment.student}</td><td className="px-5 py-3 text-slate-500">{payment.method?.replace('_', ' ')}</td><td className="px-5 py-3 text-slate-500">{payment.paidAt?.slice(0, 10)}</td><td className="px-5 py-3 text-right font-semibold">{money(payment.amount)}</td></tr>)}
          {!recentPayments.length && <tr><td colSpan="5" className="px-5 py-8 text-center text-slate-500">No fee transactions recorded yet.</td></tr>}
        </tbody></table></div>
      </section>}
    </main>
  )
}
