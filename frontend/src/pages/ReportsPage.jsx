import { useEffect, useMemo, useState } from 'react'
import { Download, Search, TrendingUp } from 'lucide-react'
import api from '../lib/api'

const today = new Date().toISOString().slice(0, 10)
const monthStart = `${today.slice(0, 7)}-01`
const money = (value) => new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(value ?? 0)

const reportTabs = [
  ['collections', 'Fee collection'],
  ['pending-fees', 'Pending fees'],
  ['students', 'Admissions'],
  ['attendance', 'Attendance'],
]

export default function ReportsPage() {
  const [tab, setTab] = useState('collections')
  const [from, setFrom] = useState(monthStart)
  const [to, setTo] = useState(today)
  const [rows, setRows] = useState([])
  const [courseId, setCourseId] = useState('')
  const [batchId, setBatchId] = useState('')
  const [courses, setCourses] = useState([])
  const [batches, setBatches] = useState([])
  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    Promise.all([api.get('/courses'), api.get('/batches')]).then(([courseResponse, batchResponse]) => {
      setCourses(courseResponse.data)
      setBatches(batchResponse.data)
    }).catch(() => setError('Could not load report filters.'))
  }, [])

  useEffect(() => {
    const params = tab === 'pending-fees' ? {}
      : tab === 'students' ? { courseId: courseId || undefined, batchId: batchId || undefined }
        : tab === 'attendance' ? { from, to, batchId: batchId || undefined }
          : { from, to }
    api.get(`/reports/${tab}`, { params }).then(({ data }) => {
      setRows(data)
      setError('')
    }).catch((requestError) => {
      setError(requestError.response?.data?.message ?? 'Could not load this report.')
      setRows([])
    }).finally(() => setLoading(false))
  }, [tab, from, to, courseId, batchId])

  const filteredRows = useMemo(() => rows.filter((row) => JSON.stringify(row).toLowerCase().includes(search.toLowerCase())), [rows, search])
  const collected = rows.reduce((sum, row) => sum + Number(row.amount ?? 0), 0)
  const pending = rows.reduce((sum, row) => sum + Number(row.pendingAmount ?? 0), 0)
  const heading = reportTabs.find(([id]) => id === tab)?.[1]

  async function exportCsv() {
    const endpoint = tab === 'collections' ? '/reports/collections/export' : `/reports/${tab}/export`
    try {
      const { data } = await api.get(endpoint, { params: { from, to, courseId: courseId || undefined, batchId: batchId || undefined }, responseType: 'blob' })
      const url = URL.createObjectURL(data)
      const link = document.createElement('a')
      link.href = url
      link.download = `${tab}.csv`
      link.click()
      URL.revokeObjectURL(url)
    } catch (requestError) {
      setError(requestError.response?.data?.message ?? 'CSV export is unavailable for this report.')
    }
  }

  const keys = tab === 'collections'
    ? [['receiptNumber', 'Receipt'], ['student', 'Student'], ['amount', 'Amount'], ['method', 'Method'], ['paidAt', 'Date']]
    : tab === 'pending-fees'
      ? [['admissionNumber', 'Admission'], ['fullName', 'Student'], ['course', 'Course'], ['netPayable', 'Net payable'], ['amountPaid', 'Paid'], ['pendingAmount', 'Outstanding']]
      : tab === 'students'
        ? [['admissionNumber', 'Admission'], ['fullName', 'Student'], ['course', 'Course'], ['batch', 'Batch'], ['admissionDate', 'Admitted'], ['status', 'Status']]
        : [['date', 'Date'], ['student', 'Student'], ['batch', 'Batch'], ['status', 'Attendance'], ['markedBy', 'Marked by']]

  function valueFor(row, key) {
    if (['amount', 'netPayable', 'amountPaid', 'pendingAmount'].includes(key)) return money(row[key])
    return row[key] ?? '—'
  }

  return (
    <main className="space-y-5 p-4 sm:p-7">
      <div className="flex flex-wrap items-end justify-between gap-3"><div><p className="text-xs font-medium uppercase tracking-[0.14em] text-indigo-600">Business insights</p><h2 className="mt-1 text-2xl font-semibold tracking-tight">Reports</h2><p className="mt-1 text-sm text-slate-500">Live summaries calculated from institute records.</p></div><button onClick={exportCsv} className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"><Download size={14} />Export CSV</button></div>
      <div className="flex flex-wrap gap-2">{reportTabs.map(([id, label]) => <button key={id} onClick={() => setTab(id)} className={`rounded-lg px-3.5 py-2 text-xs font-semibold ${tab === id ? 'bg-indigo-600 text-white' : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'}`}>{label}</button>)}</div>
      {error && <p role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-xs text-rose-800">{error}</p>}
      <section className="grid gap-3 sm:grid-cols-3">
        <div className="rounded-xl border border-slate-200 bg-white p-4"><p className="text-[11px] text-slate-500">Report</p><strong className="mt-1 block">{heading}</strong></div>
        <div className="rounded-xl border border-slate-200 bg-white p-4"><p className="text-[11px] text-slate-500">{tab === 'pending-fees' ? 'Total outstanding' : tab === 'collections' ? 'Collected in period' : 'Records'}</p><strong className="mt-1 block text-lg">{tab === 'pending-fees' ? money(pending) : tab === 'collections' ? money(collected) : rows.length}</strong></div>
        <div className="rounded-xl border border-slate-200 bg-white p-4"><p className="text-[11px] text-slate-500">Included records</p><strong className="mt-1 flex items-center gap-2 text-lg"><TrendingUp size={16} className="text-emerald-600" />{filteredRows.length}</strong></div>
      </section>
      <section className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 p-4">
          <div className="flex flex-wrap gap-2">
            {tab !== 'pending-fees' && <><input aria-label="From date" type="date" value={from} onChange={(event) => setFrom(event.target.value)} className="h-9 rounded-lg border border-slate-200 px-2 text-xs" /><input aria-label="To date" type="date" value={to} onChange={(event) => setTo(event.target.value)} className="h-9 rounded-lg border border-slate-200 px-2 text-xs" /></>}
            {(tab === 'students' || tab === 'attendance') && <><select aria-label="Filter by course" value={courseId} onChange={(event) => setCourseId(event.target.value)} className="h-9 rounded-lg border border-slate-200 px-2 text-xs"><option value="">All courses</option>{courses.map((course) => <option key={course.id} value={course.id}>{course.name}</option>)}</select><select aria-label="Filter by batch" value={batchId} onChange={(event) => setBatchId(event.target.value)} className="h-9 rounded-lg border border-slate-200 px-2 text-xs"><option value="">All batches</option>{batches.filter((batch) => !courseId || String(batch.courseId) === courseId).map((batch) => <option key={batch.id} value={batch.id}>{batch.name}</option>)}</select></>}
          </div>
          <label className="flex h-9 w-full max-w-xs items-center gap-2 rounded-lg border border-slate-200 px-3"><Search size={14} className="text-slate-400" /><input value={search} onChange={(event) => setSearch(event.target.value)} className="w-full text-xs outline-none" placeholder="Search report" /></label>
        </div>
        <div className="overflow-x-auto"><table className="w-full min-w-[650px] text-left text-xs"><thead className="bg-slate-50 text-[10px] uppercase tracking-wide text-slate-500"><tr>{keys.map(([key, label]) => <th key={key} className="px-4 py-3">{label}</th>)}</tr></thead><tbody className="divide-y divide-slate-100">
          {loading && <tr><td colSpan={keys.length} className="px-4 py-10 text-center text-slate-500">Loading report…</td></tr>}
          {!loading && filteredRows.map((row) => <tr key={row.id ?? `${row.receiptNumber}-${row.date}`} className="hover:bg-slate-50/70">{keys.map(([key]) => <td key={key} className="px-4 py-3.5 text-slate-600">{valueFor(row, key)}</td>)}</tr>)}
          {!loading && !filteredRows.length && <tr><td colSpan={keys.length} className="px-4 py-12 text-center text-slate-500">No records match the selected filters.</td></tr>}
        </tbody></table></div>
      </section>
    </main>
  )
}
