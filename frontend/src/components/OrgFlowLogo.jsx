import { Workflow } from 'lucide-react'

export default function OrgFlowLogo({ className = '', light = false, subtitle }) {
  return (
    <div className={`flex items-center gap-3 ${className}`}>
      <span className="relative grid h-11 w-11 shrink-0 place-items-center rounded-2xl bg-gradient-to-br from-indigo-500 via-violet-600 to-cyan-500 text-white shadow-lg shadow-indigo-950/20" role="img" aria-label="OrgFlow logo">
        <Workflow size={23} strokeWidth={2.4} />
        <span className="absolute bottom-2 right-2 h-1.5 w-1.5 rounded-full bg-cyan-200 ring-2 ring-indigo-500" />
      </span>
      <span className="min-w-0">
        <strong className={`block text-[15px] font-bold tracking-tight ${light ? 'text-white' : 'text-slate-950'}`}>
          Org<span className={light ? 'text-cyan-300' : 'text-indigo-600'}>Flow</span>
        </strong>
        {subtitle && <small className={`block max-w-[145px] truncate text-[11px] ${light ? 'text-slate-400' : 'text-slate-500'}`}>{subtitle}</small>}
      </span>
    </div>
  )
}
