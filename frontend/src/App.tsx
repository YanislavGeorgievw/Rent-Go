import { lazy, Suspense } from 'react'
import { Navigate, Route, Routes } from 'react-router'
import { useMe } from './lib/hooks'
import { Companies, Operators } from './pages/Admin'
import { Advisor } from './pages/Advisor'
import { CarPage } from './pages/CarPage'
import { Cars } from './pages/Cars'
import { ClientPage, Clients } from './pages/Clients'
import { Issue } from './pages/Issue'
import { Login } from './pages/Login'
import { Notifications } from './pages/Notifications'
import { Parking } from './pages/Parking'
import { Prices } from './pages/Prices'
import { PrintProtocol } from './pages/PrintProtocol'
import { RentalPage } from './pages/RentalPage'
import { Rentals } from './pages/Rentals'
import { Return } from './pages/Return'
import { Empty, Loading, Problem } from './ui/basic'
import { Layout } from './ui/Layout'

// Графиките се зареждат само при отваряне на справките.
const Reports = lazy(() => import('./pages/Reports').then((m) => ({ default: m.Reports })))

export function App() {
  const me = useMe()
  if (me.isPending) return <Loading />
  if (me.isError) return <Problem error={me.error} retry={() => me.refetch()} />
  if (!me.data) return <Login />
  const missing = <Route path="*" element={<Empty title="Този път е без изход" text="Страницата не съществува. Изберете друга от менюто." />} />
  if (me.data.role === 'ADMIN') {
    return (
      <Routes>
        <Route element={<Layout user={me.data} />}>
          <Route path="/" element={<Navigate to="/companies" replace />} />
          <Route path="/companies" element={<Companies />} />
          <Route path="/operators" element={<Operators />} />
          {missing}
        </Route>
      </Routes>
    )
  }
  return (
    <Routes>
      <Route path="/rentals/:id/print/:type" element={<PrintProtocol />} />
      <Route element={<Layout user={me.data} />}>
        <Route path="/" element={<Parking />} />
        <Route path="/rentals" element={<Rentals />} />
        <Route path="/rentals/new" element={<Issue />} />
        <Route path="/rentals/:id" element={<RentalPage />} />
        <Route path="/rentals/:id/return" element={<Return />} />
        <Route path="/cars" element={<Cars />} />
        <Route path="/cars/:id" element={<CarPage />} />
        <Route path="/clients" element={<Clients />} />
        <Route path="/clients/:id" element={<ClientPage />} />
        <Route path="/advisor" element={<Advisor />} />
        <Route path="/prices" element={<Prices />} />
        <Route path="/reports" element={<Suspense fallback={<Loading />}><Reports /></Suspense>} />
        <Route path="/notifications" element={<Notifications />} />
        {missing}
      </Route>
    </Routes>
  )
}
