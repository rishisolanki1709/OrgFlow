import { useCallback, useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { AnimatePresence, motion } from 'framer-motion'
import { ArrowDownToLine, ArrowRightLeft, Check, CircleDollarSign, FileText, Plus, Search, Trash2, UserRound, X } from 'lucide-react'
import api from '../lib/api'

const money = (value) => new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(value ?? 0)
const titles = { enquiries: 'Enquiries', students: 'Students', courses: 'Courses & batches', fees: 'Fees & payments', staff: 'Staff management' }
const columns = {
  enquiries: [['fullName', 'Prospect'], ['mobile', 'Mobile'], ['course', 'Interested course'], ['status', 'Status'], ['followUpDate', 'Follow-up']],
  students: [['admissionNumber', 'Admission no.'], ['fullName', 'Student'], ['course', 'Course'], ['batch', 'Batch'], ['status', 'Status'], ['pendingAmount', 'Balance']],
  courses: [['name', 'Course'], ['durationMonths', 'Duration'], ['studentCount', 'Students'], ['defaultFee', 'Default fee']],
  batches: [['name', 'Batch'], ['course', 'Course'], ['teacher', 'Teacher'], ['timing', 'Schedule'], ['studentCount', 'Students']],
  fees: [['receiptNumber', 'Receipt'], ['student', 'Student'], ['method', 'Method'], ['paidAt', 'Paid on'], ['amount', 'Amount']],
  staff: [['fullName', 'Employee'], ['employeeId', 'Employee ID'], ['designation', 'Designation'], ['role', 'Role'], ['mobile', 'Mobile'], ['active', 'Status']],
}

function display(value, key) {
  if (value == null || value === '') return '—'
  if (['amount', 'defaultFee', 'pendingAmount'].includes(key)) return money(value)
  if (key === 'active') return value ? 'Active' : 'Inactive'
  if (key === 'paidAt') return new Date(value).toLocaleDateString()
  return String(value).replaceAll('_', ' ')
}

function Field({ field, value, onChange, options = [] }) {
  const common = 'mt-1.5 w-full rounded-lg border border-slate-200 bg-white px-3 py-2.5 text-sm outline-none transition focus:border-indigo-500 focus:ring-4 focus:ring-indigo-100'
  if (field.type === 'select') {
    return <label className="block text-xs font-medium text-slate-700">{field.label}<select required={field.required} value={value ?? ''} onChange={(event) => onChange(field.name, event.target.value)} className={common}><option value="">Select {field.label.toLowerCase()}</option>{(field.options ?? options).map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}</select></label>
  }
  if (field.type === 'checkbox') return <label className="flex items-center gap-2 text-sm text-slate-700"><input type="checkbox" checked={Boolean(value)} onChange={(event) => onChange(field.name, event.target.checked)} className="h-4 w-4 accent-indigo-600" />{field.label}</label>
  return <label className={`block text-xs font-medium text-slate-700 ${field.full ? 'sm:col-span-2' : ''}`}>{field.label}
    {field.type === 'textarea'
      ? <textarea rows="3" value={value ?? ''} onChange={(event) => onChange(field.name, event.target.value)} className={`${common} resize-y`} />
      : <input required={field.required} type={field.type ?? 'text'} step={field.type === 'number' ? '0.01' : undefined} min={field.type === 'number' ? 0 : undefined} value={value ?? ''} onChange={(event) => onChange(field.name, event.target.value)} className={common} />}
  </label>
}

const courseFields = [
  { name: 'name', label: 'Course name', required: true },
  { name: 'durationMonths', label: 'Duration (months)', type: 'number', required: true },
  { name: 'defaultFee', label: 'Default fee (INR)', type: 'number', required: true },
  { name: 'description', label: 'Description', type: 'textarea', full: true },
  { name: 'active', label: 'Active', type: 'checkbox' },
]
const batchFields = [
  { name: 'name', label: 'Batch name', required: true },
  { name: 'courseId', label: 'Course', type: 'select', required: true, optionsKey: 'courses' },
  { name: 'teacherId', label: 'Assigned teacher', type: 'select', optionsKey: 'teachers' },
  { name: 'startDate', label: 'Start date', type: 'date', required: true },
  { name: 'endDate', label: 'End date', type: 'date', required: true },
  { name: 'timing', label: 'Class timing', required: true },
  { name: 'active', label: 'Active', type: 'checkbox' },
]

function fieldsFor(type, mode) {
  if (type === 'courses') return mode === 'batches' ? batchFields : courseFields
  if (type === 'enquiries') return [
    { name: 'fullName', label: 'Full name', required: true }, { name: 'mobile', label: 'Mobile number', required: true },
    { name: 'email', label: 'Email', type: 'email' }, { name: 'interestedCourseId', label: 'Interested course', type: 'select', optionsKey: 'courses' },
    { name: 'source', label: 'Enquiry source' }, { name: 'enquiryDate', label: 'Enquiry date', type: 'date' },
    { name: 'followUpDate', label: 'Follow-up date', type: 'date' }, { name: 'assignedEmployeeId', label: 'Assigned employee', type: 'select', optionsKey: 'staff' },
    { name: 'status', label: 'Status', type: 'select', options: ['NEW', 'CONTACTED', 'FOLLOW_UP', 'ADMITTED', 'NOT_INTERESTED'].map((v) => ({ value: v, label: v.replaceAll('_', ' ') })) },
    { name: 'notes', label: 'Notes', type: 'textarea', full: true },
  ]
  if (type === 'students') return [
    { name: 'fullName', label: 'Full name', required: true }, { name: 'mobile', label: 'Mobile number', required: true },
    { name: 'email', label: 'Email', type: 'email' }, { name: 'address', label: 'Address', type: 'textarea', full: true },
    { name: 'courseId', label: 'Course', type: 'select', required: true, optionsKey: 'courses' },
    { name: 'batchId', label: 'Batch', type: 'select', required: true, optionsKey: 'batches' },
    { name: 'totalFee', label: 'Total course fee', type: 'number' }, { name: 'discount', label: 'Discount', type: 'number' },
    { name: 'status', label: 'Status', type: 'select', options: ['ACTIVE', 'COMPLETED', 'INACTIVE'].map((v) => ({ value: v, label: v })) },
  ]
  if (type === 'staff') return [
    { name: 'username', label: 'Username', required: true }, { name: 'password', label: 'Password', type: 'password', required: mode === 'create' },
    { name: 'fullName', label: 'Employee name', required: true }, { name: 'employeeId', label: 'Employee ID', required: true },
    { name: 'mobile', label: 'Mobile', required: true }, { name: 'email', label: 'Email', type: 'email' },
    { name: 'designation', label: 'Designation', required: true },
    { name: 'role', label: 'Role', type: 'select', required: true, options: ['ADMIN', 'RECEPTIONIST', 'TEACHER'].map((v) => ({ value: v, label: v })) },
    { name: 'joiningDate', label: 'Joining date', type: 'date', required: true }, { name: 'active', label: 'Active', type: 'checkbox' },
  ]
  return [
    { name: 'studentId', label: 'Student', type: 'select', required: true, optionsKey: 'students' },
    { name: 'amount', label: 'Payment amount (INR)', type: 'number', required: true },
    { name: 'method', label: 'Payment method', type: 'select', required: true, options: ['CASH', 'UPI', 'BANK_TRANSFER', 'OTHER'].map((v) => ({ value: v, label: v.replaceAll('_', ' ') })) },
    { name: 'transactionReference', label: 'Transaction reference' },
  ]
}

function Modal({ title, onClose, children, wide = false }) {
  return <div className="fixed inset-0 z-50 grid place-items-center bg-slate-950/40 p-4" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
    <motion.section role="dialog" aria-modal="true" aria-label={title} initial={{ opacity: 0, y: 10, scale: 0.98 }} animate={{ opacity: 1, y: 0, scale: 1 }} className={`max-h-[92vh] w-full overflow-y-auto rounded-2xl bg-white shadow-xl ${wide ? 'max-w-3xl' : 'max-w-xl'}`}>
      <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4"><h2 className="text-sm font-semibold">{title}</h2><button onClick={onClose} className="rounded-md p-1.5 text-slate-400 hover:bg-slate-100" aria-label="Close"><X size={18} /></button></div>
      {children}
    </motion.section>
  </div>
}

export default function ManagementPage({ type }) {
  const [searchParams, setSearchParams] = useSearchParams()
  const [mode, setMode] = useState('courses')
  const [rows, setRows] = useState([])
  const [aux, setAux] = useState({ courses: [], batches: [], staff: [], students: [], teachers: [] })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [search, setSearch] = useState(searchParams.get('search') ?? '')
  const [dialog, setDialog] = useState(null)
  const [form, setForm] = useState({})
  const [saving, setSaving] = useState(false)
  const [profile, setProfile] = useState(null)
  const [receipt, setReceipt] = useState(null)
  const title = type === 'courses' && mode === 'batches' ? 'Courses & batches' : titles[type]
  const resource = type === 'courses' ? mode : type

  const load = useCallback(async () => {
    try {
      const [main, courseData, batchData] = await Promise.all([
        resource === 'enquiries'
          ? api.get('/enquiries', { params: { search: search || undefined } })
          : resource === 'students'
            ? api.get('/students', { params: { search: search || undefined } })
            : resource === 'courses' ? api.get('/courses')
              : resource === 'batches' ? api.get('/batches')
                : resource === 'fees' ? api.get('/payments')
                  : api.get('/staff'),
        resource === 'courses' ? Promise.resolve({ data: [] }) : api.get('/courses'),
        resource === 'batches' ? Promise.resolve({ data: [] }) : api.get('/batches'),
      ])
      setRows(main.data)
      const [staffResponse, studentResponse] = await Promise.all([
        type === 'enquiries' || resource === 'batches' ? api.get('/staff') : Promise.resolve({ data: [] }),
        type === 'fees' ? api.get('/students') : Promise.resolve({ data: [] }),
      ])
      setAux({
        courses: resource === 'courses' ? main.data : courseData.data,
        batches: resource === 'batches' ? main.data : batchData.data,
        staff: staffResponse.data,
        teachers: staffResponse.data.filter((member) => member.role === 'TEACHER'),
        students: studentResponse.data,
      })
      setError('')
    } catch (requestError) {
      setError(requestError.response?.data?.message ?? 'Could not load records from the API.')
    } finally {
      setLoading(false)
    }
  }, [resource, search, type])

  useEffect(() => { load() }, [load])

  const rowColumns = useMemo(() => columns[resource] ?? [], [resource])

  function openForm(item = null) {
    const initial = item ? { ...item } : { active: true, status: 'NEW', discount: 0 }
    if (item && type === 'fees') return
    if (item && type === 'courses' && mode === 'batches') initial.teacherId = item.teacherId ?? ''
    if (type === 'enquiries' && !item) initial.enquiryDate = new Date().toISOString().slice(0, 10)
    if (type === 'staff' && !item) initial.joiningDate = new Date().toISOString().slice(0, 10)
    setForm(initial)
    setDialog({ kind: 'form', item })
  }

  async function submitForm(event) {
    event.preventDefault()
    setSaving(true)
    setError('')
    setNotice('')
    try {
      const endpoint = resource === 'batches' ? '/batches' : resource === 'fees' ? '/payments' : `/${resource}`
      const payload = { ...form }
      for (const key of ['courseId', 'batchId', 'teacherId', 'interestedCourseId', 'assignedEmployeeId', 'studentId', 'durationMonths']) {
        if (payload[key] === '') payload[key] = null
        else if (payload[key] != null) payload[key] = Number(payload[key])
      }
      for (const key of ['totalFee', 'discount', 'defaultFee', 'amount']) {
        if (payload[key] !== undefined && payload[key] !== '') payload[key] = Number(payload[key])
        else if (payload[key] === '') delete payload[key]
      }
      if (resource === 'staff' && !payload.password) delete payload.password
      const response = dialog.item
        ? await api.put(`${endpoint}/${dialog.item.id}`, payload)
        : await api.post(endpoint, payload)
      setDialog(null)
      if (type === 'fees') {
        const receiptResponse = await api.get(`/payments/${response.data.id}/receipt`)
        setReceipt(receiptResponse.data)
      } else {
        setNotice(dialog.item ? 'Changes saved.' : 'Record created.')
      }
      await load()
    } catch (requestError) {
      setError(requestError.response?.data?.message ?? 'The record could not be saved.')
    } finally {
      setSaving(false)
    }
  }

  async function remove(item) {
    if (!window.confirm(`Delete or deactivate "${item.fullName ?? item.name}"?`)) return
    try {
      const endpoint = resource === 'batches' ? '/batches' : `/${resource}`
      await api.delete(`${endpoint}/${item.id}`)
      setNotice('Record removed.')
      await load()
    } catch (requestError) {
      setError(requestError.response?.data?.message ?? 'The record could not be removed.')
    }
  }

  async function convert(item) {
    setForm({ courseId: item.courseId ?? '', batchId: '', totalFee: '', discount: 0 })
    const { data } = await api.get('/batches')
    setAux((previous) => ({ ...previous, batches: data }))
    setDialog({ kind: 'convert', item })
  }

  async function submitConversion(event) {
    event.preventDefault()
    setSaving(true)
    setError('')
    try {
      const response = await api.post(`/enquiries/${dialog.item.id}/convert`, {
        courseId: Number(form.courseId),
        batchId: Number(form.batchId),
        totalFee: form.totalFee === '' ? null : Number(form.totalFee),
        discount: Number(form.discount ?? 0),
      })
      setDialog(null)
      setNotice(`Admission created for ${response.data.fullName}.`)
      await load()
    } catch (requestError) {
      setError(requestError.response?.data?.message ?? 'The enquiry could not be converted.')
    } finally {
      setSaving(false)
    }
  }

  async function showProfile(item) {
    try {
      const { data } = await api.get(`/students/${item.id}`)
      setProfile(data)
    } catch (requestError) {
      setError(requestError.response?.data?.message ?? 'Could not load student profile.')
    }
  }

  async function showReceipt(item) {
    try {
      const { data } = await api.get(`/payments/${item.id}/receipt`)
      setReceipt(data)
    } catch (requestError) {
      setError(requestError.response?.data?.message ?? 'Could not load the receipt.')
    }
  }

  async function exportPayments() {
    try {
      const { data } = await api.get('/reports/collections/export', { responseType: 'blob' })
      const url = URL.createObjectURL(data)
      const anchor = document.createElement('a')
      anchor.href = url
      anchor.download = 'collections.csv'
      anchor.click()
      URL.revokeObjectURL(url)
    } catch (requestError) {
      setError(requestError.response?.data?.message ?? 'Could not export the report.')
    }
  }

  function optionList(key) {
    const source = aux[key] ?? []
    return source.map((item) => ({
      value: item.id,
      label: key === 'courses' ? item.name
        : key === 'batches' ? `${item.name} · ${item.course}`
          : key === 'students' ? `${item.fullName} · ${item.admissionNumber} · due ${money(item.pendingAmount)}`
            : `${item.fullName} (${item.role})`,
    }))
  }

  const fields = fieldsFor(type, resource === 'batches' ? 'batches' : dialog?.item ? 'edit' : 'create')

  return (
    <main className="space-y-5 p-4 sm:p-7">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div><p className="text-xs font-medium uppercase tracking-[0.14em] text-indigo-600">Institute operations</p><h2 className="mt-1 text-2xl font-semibold tracking-tight">{title}</h2><p className="mt-1 text-sm text-slate-500">Manage records securely with live database updates.</p></div>
        <div className="flex gap-2">
          {type === 'courses' && <div className="mr-1 flex rounded-lg border border-slate-200 bg-white p-1">{['courses', 'batches'].map((tab) => <button key={tab} onClick={() => setMode(tab)} className={`rounded-md px-3 py-1.5 text-xs font-semibold capitalize ${mode === tab ? 'bg-indigo-600 text-white' : 'text-slate-500 hover:bg-slate-50'}`}>{tab}</button>)}</div>}
          {type === 'fees' && <button onClick={exportPayments} className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"><ArrowDownToLine size={14} /> Export</button>}
          {type !== 'fees' && <button onClick={() => openForm()} className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 px-3.5 py-2 text-xs font-semibold text-white hover:bg-indigo-700"><Plus size={15} />{resource === 'batches' ? 'Add batch' : `Add ${type === 'enquiries' ? 'enquiry' : type === 'students' ? 'student' : type === 'staff' ? 'staff' : 'course'}`}</button>}
          {type === 'fees' && <button onClick={() => { setForm({ studentId: '', amount: '', method: 'CASH', transactionReference: '' }); setDialog({ kind: 'form', item: null }) }} className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 px-3.5 py-2 text-xs font-semibold text-white hover:bg-indigo-700"><Plus size={15} />Collect payment</button>}
        </div>
      </div>
      {type === 'courses' && <div className="grid gap-3 sm:grid-cols-3"><Summary label="Courses" value={aux.courses.length || (mode === 'courses' ? rows.length : '—')} /><Summary label="Batches" value={aux.batches.length || (mode === 'batches' ? rows.length : '—')} /><Summary label="Active students" value={aux.courses.reduce((sum, course) => sum + (course.studentCount ?? 0), 0)} /></div>}
      {type === 'fees' && <div className="grid gap-3 sm:grid-cols-3"><Summary label="Transactions" value={rows.length} /><Summary label="Collected in view" value={money(rows.reduce((sum, payment) => sum + Number(payment.amount), 0))} /><Summary label="Students with balances" value={aux.students.filter((student) => Number(student.pendingAmount) > 0).length} /></div>}
      <section className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 px-4 py-3.5">
          <div><h3 className="text-sm font-semibold">{type === 'courses' ? (mode === 'batches' ? 'All batches' : 'All courses') : `All ${titles[type]?.toLowerCase()}`}</h3><p className="mt-1 text-[11px] text-slate-500">{rows.length} records</p></div>
          <form onSubmit={(event) => { event.preventDefault(); setSearchParams(search ? { search } : {}) }} className="flex h-9 w-full max-w-xs items-center gap-2 rounded-lg border border-slate-200 px-3">
            <Search size={15} className="text-slate-400" /><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder={`Search ${titles[type]?.toLowerCase()}…`} className="w-full text-xs outline-none" />
          </form>
        </div>
        {error && <p role="alert" className="m-4 rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-800">{error}</p>}
        {notice && <p role="status" className="m-4 flex items-center gap-2 rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2 text-xs text-emerald-800"><Check size={14} />{notice}</p>}
        <div className="overflow-x-auto">
          <table className="w-full min-w-[700px] text-left text-xs">
            <thead className="bg-slate-50 text-[10px] uppercase tracking-wide text-slate-500"><tr>{rowColumns.map(([key, label]) => <th key={key} className="px-4 py-3 font-semibold">{label}</th>)}<th className="px-4 py-3 text-right">Actions</th></tr></thead>
            <tbody className="divide-y divide-slate-100">
              {loading && <tr><td colSpan={rowColumns.length + 1} className="px-4 py-12 text-center text-slate-500">Loading records…</td></tr>}
              {!loading && rows.map((row) => <tr key={row.id} className="hover:bg-slate-50/70">{rowColumns.map(([key]) => <td key={key} className="px-4 py-3.5 text-slate-600">{key === 'status' || key === 'role' ? <span className="rounded-full bg-slate-100 px-2 py-1 text-[10px] font-semibold text-slate-600">{display(row[key], key)}</span> : key === 'fullName' || key === 'receiptNumber' || key === 'admissionNumber' ? <span className="font-medium text-slate-900">{display(row[key], key)}</span> : display(row[key], key)}</td>)}<td className="px-4 py-3 text-right"><div className="flex justify-end gap-1">
                {type === 'enquiries' && row.status !== 'ADMITTED' && <button title="Convert to student" onClick={() => convert(row).catch(() => setError('Could not load admission options.'))} className="rounded-md p-1.5 text-indigo-600 hover:bg-indigo-50"><ArrowRightLeft size={15} /></button>}
                {type === 'students' && <button title="View profile" onClick={() => showProfile(row)} className="rounded-md p-1.5 text-indigo-600 hover:bg-indigo-50"><UserRound size={15} /></button>}
                {type === 'fees' && <button title="View receipt" onClick={() => showReceipt(row)} className="rounded-md p-1.5 text-indigo-600 hover:bg-indigo-50"><FileText size={15} /></button>}
                {type !== 'fees' && <button title="Edit" onClick={() => openForm(row)} className="rounded-md p-1.5 text-slate-500 hover:bg-slate-100"><FileText size={15} /></button>}
                {type !== 'fees' && <button title="Delete or deactivate" onClick={() => remove(row)} className="rounded-md p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600"><Trash2 size={15} /></button>}
              </div></td></tr>)}
              {!loading && !rows.length && <tr><td colSpan={rowColumns.length + 1} className="px-4 py-12 text-center"><div className="mx-auto grid h-10 w-10 place-items-center rounded-full bg-slate-100 text-slate-500"><CircleDollarSign size={18} /></div><p className="mt-3 text-sm font-medium text-slate-700">No records found</p><p className="mt-1 text-xs text-slate-500">Create a record or adjust your search.</p></td></tr>}
            </tbody>
          </table>
        </div>
      </section>
      <AnimatePresence>
        {dialog?.kind === 'form' && <Modal title={`${dialog.item ? 'Edit' : 'Add'} ${type === 'courses' ? resource.slice(0, -1) : type === 'fees' ? 'payment' : type.slice(0, -1)}`} onClose={() => setDialog(null)}>
          <form onSubmit={submitForm} className="space-y-4 p-5">
            {error && <p className="rounded-lg bg-rose-50 p-3 text-xs text-rose-700">{error}</p>}
            <div className="grid gap-4 sm:grid-cols-2">{fields.map((field) => <Field key={field.name} field={field} value={form[field.name]} options={optionList(field.optionsKey)} onChange={(name, value) => setForm((previous) => ({ ...previous, [name]: value }))} />)}</div>
            {type === 'fees' && form.studentId && (() => { const student = aux.students.find((item) => item.id === Number(form.studentId)); return student ? <div className="rounded-lg bg-indigo-50 p-3 text-xs text-indigo-900">Course fee {money(student.totalFee)} · paid {money(student.amountPaid)} · outstanding <strong>{money(student.pendingAmount)}</strong></div> : null })()}
            <div className="flex justify-end gap-2 border-t border-slate-100 pt-4"><button type="button" onClick={() => setDialog(null)} className="rounded-lg border border-slate-200 px-3 py-2 text-xs font-semibold text-slate-600">Cancel</button><button disabled={saving} className="rounded-lg bg-indigo-600 px-4 py-2 text-xs font-semibold text-white disabled:opacity-60">{saving ? 'Saving…' : type === 'fees' ? 'Save payment' : 'Save changes'}</button></div>
          </form>
        </Modal>}
        {dialog?.kind === 'convert' && <Modal title={`Admit ${dialog.item.fullName}`} onClose={() => setDialog(null)}>
          <form onSubmit={submitConversion} className="space-y-4 p-5">
            <p className="text-xs leading-5 text-slate-500">This creates a student record and marks the enquiry as admitted.</p>
            <div className="grid gap-4 sm:grid-cols-2">
              <Field field={{ name: 'courseId', label: 'Course', type: 'select', required: true, options: optionList('courses') }} value={form.courseId} onChange={(name, value) => setForm((prev) => ({ ...prev, [name]: value, batchId: '' }))} />
              <Field field={{ name: 'batchId', label: 'Batch', type: 'select', required: true, options: aux.batches.filter((b) => String(b.courseId) === String(form.courseId)).map((b) => ({ value: b.id, label: `${b.name} · ${b.timing}` })) }} value={form.batchId} onChange={(name, value) => setForm((prev) => ({ ...prev, [name]: value }))} />
              <Field field={{ name: 'totalFee', label: 'Course fee (optional)', type: 'number' }} value={form.totalFee} onChange={(name, value) => setForm((prev) => ({ ...prev, [name]: value }))} />
              <Field field={{ name: 'discount', label: 'Discount', type: 'number' }} value={form.discount} onChange={(name, value) => setForm((prev) => ({ ...prev, [name]: value }))} />
            </div>
            {error && <p role="alert" className="text-xs text-rose-700">{error}</p>}
            <div className="flex justify-end gap-2 border-t border-slate-100 pt-4"><button type="button" onClick={() => setDialog(null)} className="rounded-lg border border-slate-200 px-3 py-2 text-xs">Cancel</button><button disabled={saving} className="rounded-lg bg-indigo-600 px-4 py-2 text-xs font-semibold text-white">{saving ? 'Creating…' : 'Create admission'}</button></div>
          </form>
        </Modal>}
        {profile && <Modal title="Student profile" onClose={() => setProfile(null)} wide>
          <div className="space-y-5 p-5"><div><h3 className="text-lg font-semibold">{profile.fullName}</h3><p className="mt-1 text-xs text-slate-500">{profile.admissionNumber} · {profile.course} · {profile.batch}</p></div>
            <div className="grid gap-3 sm:grid-cols-4">{[['Net payable', money(profile.netPayable)], ['Paid', money(profile.amountPaid)], ['Outstanding', money(profile.pendingAmount)], ['Attendance', `${profile.attendancePercentage}%`]].map(([label, value]) => <div key={label} className="rounded-lg bg-slate-50 p-3"><p className="text-[10px] text-slate-500">{label}</p><strong className="mt-1 block text-sm">{value}</strong></div>)}</div>
            <div><h4 className="mb-2 text-xs font-semibold">Payment history</h4><div className="space-y-2">{profile.payments?.map((payment) => <div key={payment.id} className="flex justify-between rounded-lg border border-slate-100 px-3 py-2 text-xs"><span>{payment.receiptNumber} · {payment.method}</span><strong>{money(payment.amount)}</strong></div>)}</div></div>
            <div><h4 className="mb-2 text-xs font-semibold">Recent attendance</h4><div className="space-y-2">{profile.attendanceHistory?.slice(0, 8).map((record) => <div key={record.id} className="flex justify-between rounded-lg border border-slate-100 px-3 py-2 text-xs"><span>{record.date} · {record.batch}</span><strong>{record.status}</strong></div>)}</div></div>
          </div>
        </Modal>}
        {receipt && <Modal title="Payment receipt" onClose={() => setReceipt(null)}>
          <div id="print-receipt" className="space-y-4 p-6">
            <div className="text-center"><p className="text-xs font-semibold uppercase tracking-widest text-indigo-600">{receipt.settings?.instituteName ?? 'OrgFlow'}</p><h3 className="mt-2 text-lg font-semibold">Fee receipt</h3><p className="text-xs text-slate-500">{receipt.settings?.address}</p></div>
            <div className="space-y-2 border-y border-dashed border-slate-300 py-4 text-xs">
              <ReceiptLine label="Receipt no." value={receipt.receiptNumber} /><ReceiptLine label="Date" value={receipt.paidAt?.slice(0, 10)} />
              <ReceiptLine label="Student" value={receipt.student} /><ReceiptLine label="Admission no." value={receipt.admissionNumber} />
              <ReceiptLine label="Course" value={receipt.course} /><ReceiptLine label="Payment method" value={receipt.method?.replaceAll('_', ' ')} />
              <ReceiptLine label="Amount paid" value={money(receipt.amount)} strong /><ReceiptLine label="Remaining balance" value={money(receipt.remainingBalance)} />
            </div>
            <p className="text-center text-[11px] text-slate-500">{receipt.settings?.receiptFooter}</p>
            <div className="flex justify-end gap-2 print:hidden"><button onClick={() => window.print()} className="rounded-lg bg-indigo-600 px-4 py-2 text-xs font-semibold text-white">Print receipt</button></div>
          </div>
        </Modal>}
      </AnimatePresence>
    </main>
  )
}

function Summary({ label, value }) {
  return <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm"><p className="text-[11px] text-slate-500">{label}</p><strong className="mt-1 block text-lg">{value}</strong></div>
}

function ReceiptLine({ label, value, strong = false }) {
  return <div className="flex justify-between gap-4"><span className="text-slate-500">{label}</span><strong className={strong ? 'text-base text-slate-900' : 'text-slate-800'}>{value ?? '—'}</strong></div>
}
