import { useCallback, useEffect, useMemo, useState } from 'react'
import { CalendarDays, CheckCheck, CircleX, Clock3, Save } from 'lucide-react'
import api from '../lib/api'

const today = () => new Date().toISOString().slice(0, 10)

export default function AttendancePage() {
  const [batches, setBatches] = useState([])
  const [batchId, setBatchId] = useState('')
  const [date, setDate] = useState(today())
  const [students, setStudents] = useState([])
  const [statusByStudent, setStatusByStudent] = useState({})
  const [summary, setSummary] = useState({ total: 0, present: 0, absent: 0, leave: 0, percentage: 0 })
  const [history, setHistory] = useState([])
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  useEffect(() => {
    api.get('/batches').then(({ data }) => {
      setBatches(data)
      if (data.length) setBatchId(String(data[0].id))
    }).catch((requestError) => setError(requestError.response?.data?.message ?? 'Could not load assigned batches.'))
  }, [])

  const load = useCallback(async () => {
    if (!batchId) return
    try {
      const [studentResponse, attendanceResponse, summaryResponse] = await Promise.all([
        api.get('/students', { params: { batchId } }),
        api.get('/attendance', { params: { batchId, from: date, to: date } }),
        api.get('/attendance/summary', { params: { batchId, date } }),
      ])
      setStudents(studentResponse.data)
      setHistory(attendanceResponse.data)
      setSummary(summaryResponse.data)
      const existing = Object.fromEntries(attendanceResponse.data.map((entry) => [entry.studentId, entry.status]))
      setStatusByStudent(Object.fromEntries(studentResponse.data.map((student) => [student.id, existing[student.id] ?? ''])))
      setError('')
    } catch (requestError) {
      setError(requestError.response?.data?.message ?? 'Could not load attendance for this batch and date.')
    } finally {
      setLoading(false)
    }
  }, [batchId, date])

  useEffect(() => { load() }, [load])

  const readyToSave = useMemo(() => students.length > 0 && students.every((student) => statusByStudent[student.id]), [students, statusByStudent])
  const counts = Object.values(statusByStudent).reduce((result, status) => {
    if (status) result[status] += 1
    return result
  }, { PRESENT: 0, ABSENT: 0, LEAVE: 0 })

  function markAll(status) {
    setStatusByStudent(Object.fromEntries(students.map((student) => [student.id, status])))
  }

  async function save() {
    setSaving(true)
    setError('')
    setNotice('')
    try {
      await api.post('/attendance', {
        batchId: Number(batchId),
        date,
        entries: students.map((student) => ({ studentId: student.id, status: statusByStudent[student.id] })),
      })
      setNotice('Attendance saved successfully.')
      await load()
    } catch (requestError) {
      setError(requestError.response?.data?.message ?? 'Attendance could not be saved.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <main className="space-y-5 p-4 sm:p-7">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div><p className="text-xs font-medium uppercase tracking-[0.14em] text-indigo-600">Teaching workspace</p><h2 className="mt-1 text-2xl font-semibold tracking-tight">Attendance</h2><p className="mt-1 text-sm text-slate-500">Take and review attendance for an assigned batch.</p></div>
        <button onClick={save} disabled={!readyToSave || saving || loading} className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2.5 text-xs font-semibold text-white hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"><Save size={15} />{saving ? 'Saving…' : 'Save attendance'}</button>
      </div>
      {error && <p role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-xs text-rose-800">{error}</p>}
      {notice && <p role="status" className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-xs text-emerald-800">{notice}</p>}
      <section className="grid gap-3 rounded-xl border border-slate-200 bg-white p-4 shadow-sm md:grid-cols-[1fr_220px_auto] md:items-end">
        <label className="block text-xs font-medium text-slate-700">Batch<select value={batchId} onChange={(event) => setBatchId(event.target.value)} className="mt-1.5 h-10 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm outline-none focus:border-indigo-500">{batches.map((batch) => <option key={batch.id} value={batch.id}>{batch.name ?? 'Unnamed batch'} · {batch.course ?? 'Course unavailable'}</option>)}</select></label>
        <label className="block text-xs font-medium text-slate-700">Attendance date<span className="relative mt-1.5 block"><CalendarDays size={15} className="absolute left-3 top-3 text-slate-400" /><input type="date" value={date} onChange={(event) => setDate(event.target.value)} className="h-10 w-full rounded-lg border border-slate-200 pl-9 pr-3 text-sm outline-none focus:border-indigo-500" /></span></label>
        <div className="flex gap-2"><button onClick={() => markAll('PRESENT')} className="flex-1 rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2.5 text-xs font-semibold text-emerald-700 hover:bg-emerald-100"><CheckCheck size={14} className="mr-1 inline" />All present</button><button onClick={() => markAll('ABSENT')} className="flex-1 rounded-lg border border-rose-200 bg-rose-50 px-3 py-2.5 text-xs font-semibold text-rose-700 hover:bg-rose-100"><CircleX size={14} className="mr-1 inline" />All absent</button></div>
      </section>
      <section className="grid gap-3 sm:grid-cols-4">
        {[['Students', students.length, 'text-slate-900'], ['Present', counts.PRESENT, 'text-emerald-700'], ['Absent', counts.ABSENT, 'text-rose-700'], ['Leave', counts.LEAVE, 'text-amber-700']].map(([label, value, color]) => <div key={label} className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm"><p className="text-[11px] text-slate-500">{label}</p><strong className={`mt-1 block text-xl ${color}`}>{value}</strong></div>)}
      </section>
      <section className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4"><div><h3 className="text-sm font-semibold">Class register</h3><p className="mt-1 text-[11px] text-slate-500">{students.length} students · {date}</p></div><span className="text-xs text-slate-500">Saved attendance: {summary.percentage ?? 0}% present</span></div>
        <div className="overflow-x-auto"><table className="w-full min-w-[620px] text-left text-xs"><thead className="bg-slate-50 text-[10px] uppercase tracking-wide text-slate-500"><tr><th className="px-5 py-3">Student</th><th className="px-5 py-3">Admission no.</th><th className="px-5 py-3">Attendance</th></tr></thead><tbody className="divide-y divide-slate-100">
          {loading && <tr><td colSpan="3" className="px-5 py-10 text-center text-slate-500">Loading class list…</td></tr>}
          {!loading && students.map((student) => <tr key={student.id}><td className="px-5 py-3.5 font-medium">{student.fullName}</td><td className="px-5 py-3.5 text-slate-500">{student.admissionNumber}</td><td className="px-5 py-3"><div className="flex gap-1">{[['PRESENT', 'Present'], ['ABSENT', 'Absent'], ['LEAVE', 'Leave']].map(([value, label]) => <button key={value} onClick={() => setStatusByStudent((previous) => ({ ...previous, [student.id]: value }))} className={`rounded-md px-2.5 py-1.5 text-[10px] font-semibold ${statusByStudent[student.id] === value ? value === 'PRESENT' ? 'bg-emerald-600 text-white' : value === 'ABSENT' ? 'bg-rose-600 text-white' : 'bg-amber-500 text-white' : 'bg-slate-100 text-slate-500 hover:bg-slate-200'}`}>{label}</button>)}</div></td></tr>)}
          {!loading && !students.length && <tr><td colSpan="3" className="px-5 py-12 text-center text-slate-500">No students are assigned to this batch.</td></tr>}
        </tbody></table></div>
      </section>
      <section className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <div className="flex items-center gap-2 border-b border-slate-100 px-5 py-4"><Clock3 size={16} className="text-indigo-600" /><h3 className="text-sm font-semibold">Saved register for selected date</h3></div>
        <div className="divide-y divide-slate-100">{history.map((record) => <div key={record.id} className="flex items-center justify-between px-5 py-3 text-xs"><span><strong>{record.student}</strong><span className="ml-2 text-slate-500">{record.admissionNumber}</span></span><span className={`rounded-full px-2.5 py-1 text-[10px] font-semibold ${record.status === 'PRESENT' ? 'bg-emerald-50 text-emerald-700' : record.status === 'ABSENT' ? 'bg-rose-50 text-rose-700' : 'bg-amber-50 text-amber-700'}`}>{record.status}</span></div>)}{!history.length && <p className="px-5 py-8 text-center text-xs text-slate-500">Attendance has not been saved for this date yet.</p>}</div>
      </section>
    </main>
  )
}
