import { KeyRound, Search } from 'lucide-react'
import { AnimatePresence, motion } from 'motion/react'
import { useState } from 'react'
import { Link } from 'react-router'
import { useRentals } from '../lib/hooks'
import { eur } from '../lib/labels'
import { CarArt } from '../ui/CarArt'
import { Empty, Loading, PageHead, Plate, Problem, Segments } from '../ui/basic'
import { Journey, RentalBadge } from '../ui/shared'

type Tab = 'active' | 'overdue' | 'returned'

export function Rentals() {
  const rentals = useRentals()
  const [tab, setTab] = useState<Tab>('active')
  const [text, setText] = useState('')
  const [limit, setLimit] = useState(30)
  if (rentals.isPending) return <Loading />
  if (rentals.isError) return <Problem error={rentals.error} retry={rentals.refetch} />
  const groups = {
    active: rentals.data.filter((r) => r.status === 'ACTIVE').sort((a, b) => a.plannedEnd.localeCompare(b.plannedEnd)),
    overdue: rentals.data.filter((r) => r.overdue),
    returned: rentals.data.filter((r) => r.status === 'RETURNED'),
  }
  const query = text.trim().toLowerCase()
  const found = groups[tab].filter((r) => `${r.carName} ${r.plate} ${r.clientName}`.toLowerCase().includes(query))
  return (
    <>
      <PageHead title="Наеми"><Link to="/rentals/new" className="btn primary"><KeyRound size={19} />Отдай автомобил</Link></PageHead>
      <div className="filters">
        <Segments<Tab> label="Състояние" value={tab} onChange={(t) => { setTab(t); setLimit(30) }} options={[['active', `На път ${groups.active.length}`], ['overdue', `Просрочени ${groups.overdue.length}`], ['returned', `Върнати ${groups.returned.length}`]]} />
        <label className="search"><Search size={18} /><input type="search" placeholder="Кола, номер или клиент" value={text} onChange={(e) => setText(e.target.value)} /></label>
      </div>
      {!found.length && <Empty title={query ? 'Няма съвпадения' : 'Тук е празно'} text={query ? 'Опитайте с друг номер или име.' : 'Няма наеми в това състояние.'} />}
      <div className="rental-list">
        <AnimatePresence mode="popLayout" initial={false}>
          {found.slice(0, limit).map((r) => (
            <motion.div key={r.id} layout initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0 }}>
              <Link to={`/rentals/${r.id}`} className="rental-row">
                <CarArt category={r.category} color={r.color} />
                <div className="rental-who"><b>{r.carName}</b><Plate small value={r.plate} /><span>{r.clientName}</span></div>
                <Journey r={r} />
                <div className="rental-end"><RentalBadge r={r} />{r.totalPrice !== null && <strong>{eur(r.totalPrice)}</strong>}</div>
              </Link>
            </motion.div>))}
        </AnimatePresence>
      </div>
      {found.length > limit && <button type="button" className="btn plain more" onClick={() => setLimit(limit + 30)}>Покажи още</button>}
    </>
  )
}
