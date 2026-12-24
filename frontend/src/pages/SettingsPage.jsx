import { useEffect, useState } from 'react'
import { Save, Settings2 } from 'lucide-react'
import api from '../lib/api'

const initial = { instituteName: '', address: '', contactNumber: '', email: '', currency: 'INR', receiptFooter: '' }

export default function SettingsPage() {
  const [values, setValues] = useState(initial)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  useEffect(() => {
    api.get('/settings').then(({ data }) => setValues(data)).catch((requestError) => {
      setError(requestError.response?.data?.message ?? 'Could not load institute settings.')
    }).finally(() => setLoading(false))
  }, [])

  async function save(event) {
    event.preventDefault()
    setSaving(true)
    setError('')
    setNotice('')
    try {
      const { data } = await api.put('/settings', values)
      setValues(data)
      window.dispatchEvent(new Event('orgflow:settings-updated'))
      setNotice('Institute settings saved.')
    } catch (requestError) {
      setError(requestError.response?.data?.message ?? 'Settings could not be saved.')
    } finally {
      setSaving(false)
    }
  }

  function field(name, label, type = 'text', full = false) {
    return <label key={name} className={`block text-xs font-medium text-slate-700 ${full ? 'sm:col-span-2' : ''}`}>{label}
      {name === 'address' || name === 'receiptFooter'
        ? <textarea rows="3" value={values[name] ?? ''} onChange={(event) => setValues((previous) => ({ ...previous, [name]: event.target.value }))} className="mt-1.5 w-full rounded-lg border border-slate-200 px-3 py-2.5 text-sm outline-none focus:border-indigo-500 focus:ring-4 focus:ring-indigo-100" />
        : <input required={name === 'instituteName'} type={type} value={values[name] ?? ''} onChange={(event) => setValues((previous) => ({ ...previous, [name]: event.target.value }))} className="mt-1.5 h-10 w-full rounded-lg border border-slate-200 px-3 text-sm outline-none focus:border-indigo-500 focus:ring-4 focus:ring-indigo-100" />}
    </label>
  }

  return (
    <main className="space-y-5 p-4 sm:p-7">
      <div><p className="text-xs font-medium uppercase tracking-[0.14em] text-indigo-600">Workspace administration</p><h2 className="mt-1 text-2xl font-semibold tracking-tight">Institute settings</h2><p className="mt-1 text-sm text-slate-500">These details appear across the app and printed receipts.</p></div>
      <form onSubmit={save} className="max-w-3xl rounded-xl border border-slate-200 bg-white shadow-sm">
        <div className="flex items-center gap-3 border-b border-slate-100 px-5 py-4"><span className="rounded-lg bg-indigo-50 p-2 text-indigo-700"><Settings2 size={17} /></span><div><h3 className="text-sm font-semibold">Institute profile</h3><p className="mt-0.5 text-[11px] text-slate-500">Brand and contact information</p></div></div>
        <div className="grid gap-4 p-5 sm:grid-cols-2">{field('instituteName', 'Institute name')}{field('contactNumber', 'Contact number')}{field('email', 'Email', 'email')}{field('currency', 'Currency code')}{field('address', 'Address', 'text', true)}{field('receiptFooter', 'Receipt footer', 'text', true)}</div>
        {(error || notice) && <p role={error ? 'alert' : 'status'} className={`mx-5 mb-4 rounded-lg px-3 py-2 text-xs ${error ? 'bg-rose-50 text-rose-700' : 'bg-emerald-50 text-emerald-700'}`}>{error || notice}</p>}
        <div className="flex justify-end border-t border-slate-100 p-4"><button disabled={loading || saving} className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2.5 text-xs font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"><Save size={14} />{saving ? 'Saving…' : 'Save settings'}</button></div>
      </form>
    </main>
  )
}
