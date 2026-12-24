import { Suspense, lazy, useEffect, useState } from 'react'
import { Navigate, Route, Routes, useLocation } from 'react-router-dom'
import api from './lib/api'
import AppShell from './components/AppShell.jsx'
import LoginPage from './components/LoginPage.jsx'

const DashboardPage = lazy(() => import('./pages/DashboardPage.jsx'))
const ManagementPage = lazy(() => import('./pages/ManagementPage.jsx'))
const AttendancePage = lazy(() => import('./pages/AttendancePage.jsx'))
const ReportsPage = lazy(() => import('./pages/ReportsPage.jsx'))
const SettingsPage = lazy(() => import('./pages/SettingsPage.jsx'))

function RoleRoute({ user, roles, children }) {
  return roles.includes(user.role)
    ? children
    : <main className="m-8 rounded-xl border border-amber-200 bg-amber-50 p-6 text-amber-900">This area is not available for your role.</main>
}

export default function App() {
  const location = useLocation()
  const [user, setUser] = useState(null)
  const [checking, setChecking] = useState(true)

  useEffect(() => {
    api.get('/auth/me')
      .then(({ data }) => setUser(data))
      .catch(() => setUser(null))
      .finally(() => setChecking(false))
  }, [])

  if (checking) {
    return <div className="grid min-h-screen place-items-center text-sm text-slate-500">Loading your workspace…</div>
  }

  if (!user) {
    return <LoginPage onAuthenticated={setUser} />
  }

  return <Suspense fallback={<div className="p-8 text-sm text-slate-500">Loading page…</div>}>
    <Routes>
      <Route element={<AppShell user={user} onLogout={() => setUser(null)} />}>
        <Route index element={<Navigate to="/dashboard" replace />} />
        <Route path="dashboard" element={<DashboardPage user={user} />} />
        <Route path="enquiries" element={<RoleRoute user={user} roles={['ADMIN', 'RECEPTIONIST']}><ManagementPage type="enquiries" user={user} /></RoleRoute>} />
        <Route path="students" element={<ManagementPage key={location.search} type="students" user={user} />} />
        <Route path="attendance" element={<RoleRoute user={user} roles={['ADMIN', 'TEACHER']}><AttendancePage user={user} /></RoleRoute>} />
        <Route path="courses" element={<ManagementPage type="courses" user={user} />} />
        <Route path="fees" element={<RoleRoute user={user} roles={['ADMIN', 'RECEPTIONIST']}><ManagementPage type="fees" user={user} /></RoleRoute>} />
        <Route path="staff" element={<RoleRoute user={user} roles={['ADMIN']}><ManagementPage type="staff" user={user} /></RoleRoute>} />
        <Route path="reports" element={<ReportsPage user={user} />} />
        <Route path="settings" element={<RoleRoute user={user} roles={['ADMIN']}><SettingsPage /></RoleRoute>} />
        <Route path="*" element={<Navigate to="/dashboard" replace />} />
      </Route>
    </Routes>
  </Suspense>
}
