import { useQueryClient } from '@tanstack/react-query'
import { Bell, Compass, Building2, CarFront, ChartColumn, KeyRound, LogOut, SquareParking, Tags, Users, UserRoundCog } from 'lucide-react'
import { AnimatePresence, motion } from 'motion/react'
import { NavLink, useLocation, useOutlet } from 'react-router'
import { api } from '../lib/api'
import { useNotifications } from '../lib/hooks'
import type { User } from '../lib/types'
import { TopCar } from './CarArt'

const OPERATOR = [
  ['/', 'Паркинг', SquareParking], ['/rentals', 'Наеми', KeyRound], ['/cars', 'Автомобили', CarFront],
  ['/clients', 'Клиенти', Users], ['/advisor', 'Съветник', Compass], ['/prices', 'Цени', Tags], ['/reports', 'Справки', ChartColumn], ['/notifications', 'Известия', Bell],
] as const
const ADMIN = [['/companies', 'Фирми', Building2], ['/operators', 'Оператори', UserRoundCog]] as const

export function Layout({ user }: { user: User }) {
  const cache = useQueryClient()
  const { pathname } = useLocation()
  const outlet = useOutlet()
  const unread = useNotifications(user.role === 'OPERATOR').data?.filter((n) => !n.read).length ?? 0
  const items = user.role === 'ADMIN' ? ADMIN : OPERATOR
  const isActive = (to: string) => (to === '/' ? pathname === '/' : pathname.startsWith(to))
  const logout = async () => {
    await api('/auth/logout', 'POST').catch(() => {})
    cache.clear()
    await cache.invalidateQueries({ queryKey: ['me'] })
    location.assign('/')
  }
  return (
    <div className="shell">
      <aside className="road">
        <img className="brand" src="/logo.png" width="780" height="221" alt="Rent&amp;Go" />
        <nav aria-label="Основно меню">
          {items.map(([to, label, Icon]) => (
            <NavLink key={to} to={to} end={to === '/'} className={isActive(to) ? 'active' : ''}>
              <span className="lane">{isActive(to) && <motion.span layoutId="nav-car" className="nav-car" transition={{ type: 'spring', stiffness: 170, damping: 22 }}><TopCar /></motion.span>}</span>
              <Icon size={21} /><span>{label}</span>
              {to === '/notifications' && unread > 0 && <motion.b key={unread} className="nav-count" initial={{ scale: 1.6 }} animate={{ scale: 1 }} aria-label={`${unread} непрочетени`}>{unread}</motion.b>}
            </NavLink>
          ))}
        </nav>
        <div className="who">
          <div><b>{user.fullName}</b><small>{user.companyName ?? 'Всички фирми'}</small></div>
          <button type="button" className="icon-btn" aria-label="Изход" title="Изход" onClick={logout}><LogOut size={20} /></button>
        </div>
      </aside>
      <main>
        <AnimatePresence mode="wait" initial={false}>
          <motion.div key={pathname} className="page" initial={{ opacity: 0, x: 24 }} animate={{ opacity: 1, x: 0 }} exit={{ opacity: 0, x: -16 }} transition={{ duration: 0.18 }}>
            {outlet}
          </motion.div>
        </AnimatePresence>
      </main>
    </div>
  )
}
