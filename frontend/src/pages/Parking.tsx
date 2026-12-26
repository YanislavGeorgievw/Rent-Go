import { ArrowRight, KeyRound } from 'lucide-react'
import { motion } from 'motion/react'
import { useState } from 'react'
import { Link } from 'react-router'
import { useCars, useNow, useRentals } from '../lib/hooks'
import { plural, span } from '../lib/labels'
import type { CarClass } from '../lib/types'
import { CLASS } from '../lib/labels'
import { Counter, Empty, Loading, PageHead, Plate, Problem, Segments } from '../ui/basic'
import { CarArt } from '../ui/CarArt'
import { Journey, RentalBadge } from '../ui/shared'

export function Parking() {
  const cars = useCars()
  const rentals = useRentals()
  const now = useNow()
  const [only, setOnly] = useState<CarClass | null>(null)
  if (cars.isPending || rentals.isPending) return <Loading />
  if (cars.isError) return <Problem error={cars.error} retry={cars.refetch} />
  if (rentals.isError) return <Problem error={rentals.error} retry={rentals.refetch} />
  const out = new Map(rentals.data.filter((r) => r.status === 'ACTIVE').map((r) => [r.carId, r]))
  const fleet = cars.data.filter((c) => c.active || out.has(c.id))
  const free = fleet.filter((c) => !out.has(c.id)).length
  const overdue = [...out.values()].filter((r) => r.overdue).length
  const next = [...out.values()].sort((a, b) => a.plannedEnd.localeCompare(b.plannedEnd)).slice(0, 5)
  const shown = fleet.filter((c) => !only || c.carClass === only)
  return (
    <>
      <PageHead title="Паркинг" note={`${plural(fleet.length, 'автомобил', 'автомобила')} във фирмата. Изберете свободен, за да го отдадете.`}>
        <Link to="/rentals/new" className="btn primary"><KeyRound size={19} />Отдай автомобил</Link>
      </PageHead>
      <section className="signs" aria-label="Обобщение">
        <div className="sign blue"><b><Counter value={free} /></b><span>свободни</span></div>
        <div className="sign dark"><b><Counter value={out.size} /></b><span>на път</span></div>
        <div className={`sign ${overdue ? 'red' : 'calm'}`}><b><Counter value={overdue} /></b><span>просрочени</span></div>
      </section>
      <div className="lot">
        <div className="lot-head"><h2>Места</h2>
          <Segments<CarClass | null> label="Клас" value={only} onChange={setOnly} options={[[null, 'Всички'], ['CITY', CLASS.CITY], ['FAMILY', CLASS.FAMILY], ['LUXURY', CLASS.LUXURY]]} /></div>
        {!shown.length ? <Empty title="Паркингът е празен" text="Добавете автомобили, за да започнете."><Link className="btn primary" to="/cars">Към автомобилите</Link></Empty> : (
          <div className="bays">
            {shown.map((c, i) => {
              const r = out.get(c.id)
              return (
                <motion.div key={c.id} layout transition={{ type: 'spring', stiffness: 260, damping: 28 }}>
                  <Link to={r ? `/rentals/${r.id}` : `/rentals/new?car=${c.id}`} className={`bay ${r ? (r.overdue ? 'overdue' : 'out') : 'in'}`}>
                    <span className="bay-no" aria-hidden>{String(i + 1).padStart(2, '0')}</span>
                    {r ? (
                      <span className="away"><b>{r.overdue ? 'Закъснява' : 'На път'}</b><strong>{span(+new Date(r.plannedEnd) - now)}</strong><small>{r.clientName}</small></span>
                    ) : (
                      <motion.span className="parked" initial={{ x: -160, opacity: 0 }} animate={{ x: 0, opacity: 1 }} transition={{ type: 'spring', stiffness: 70, damping: 15, delay: Math.min(i, 12) * 0.05 }}><CarArt category={c.category} color={c.color} /></motion.span>
                    )}
                    <span className="bay-foot"><span>{c.brand} {c.model}</span><Plate small value={c.plate} /></span>
                  </Link>
                </motion.div>)
            })}
          </div>)}
      </div>
      <section className="panel">
        <div className="panel-head"><h2>Следващи връщания</h2><Link to="/rentals">Всички наеми <ArrowRight size={16} /></Link></div>
        {!next.length ? <p className="muted">Всички автомобили са на паркинга.</p> : next.map((r) => (
          <Link key={r.id} to={`/rentals/${r.id}`} className="return-row"><div><b>{r.carName}</b><span>{r.clientName}</span></div><Journey r={r} /><RentalBadge r={r} /></Link>))}
      </section>
    </>
  )
}
