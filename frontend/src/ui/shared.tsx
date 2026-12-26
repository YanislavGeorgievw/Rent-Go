import { motion } from 'motion/react'
import { Star } from 'lucide-react'
import { useNow } from '../lib/hooks'
import { span, when } from '../lib/labels'
import type { Car, Rental } from '../lib/types'
import { CarArt, TopCar } from './CarArt'
import { Badge } from './basic'

export const RentalBadge = ({ r }: { r: Rental }) =>
  r.overdue ? <Badge tone="red">Просрочен</Badge>
    : r.status === 'ACTIVE' ? <Badge tone="blue">На път</Badge>
      : r.returnStatus === 'PROBLEMS' ? <Badge tone="yellow">Върнат с проблем</Badge>
        : <Badge tone="green">Върнат</Badge>

// Път от отдаването до срока. Колата е там, докъдето е стигнало времето.
export function Journey({ r }: { r: Rental }) {
  const now = useNow()
  const start = +new Date(r.startAt)
  const end = +new Date(r.plannedEnd)
  const progress = Math.min(1, Math.max(0, ((r.actualEnd ? +new Date(r.actualEnd) : now) - start) / (end - start)))
  const left = end - now
  return (
    <div className={`journey ${r.overdue || r.late ? 'late' : ''}`}>
      <div className="track"><motion.span initial={{ left: '0%' }} animate={{ left: `${progress * 100}%` }} transition={{ duration: 1, ease: [0.2, 0.7, 0.2, 1] }}><TopCar color={r.overdue || r.late ? '#ff5a4f' : '#8a35ee'} /></motion.span></div>
      <div className="track-labels"><span>{when(r.startAt)}</span>
        <b>{r.actualEnd ? `върнат ${when(r.actualEnd)}` : r.overdue ? `закъснява с ${span(left)}` : `остават ${span(left)}`}</b><span>{when(r.plannedEnd)}</span></div>
    </div>
  )
}

export function CarPicture({ car, className = '' }: { car: Car; className?: string }) {
  return car.photoIds.length
    ? <img className={`car-photo ${className}`} src={`/api/cars/${car.id}/photos/${car.photoIds[0]}`} alt={`${car.brand} ${car.model}`} loading="lazy" />
    : <CarArt category={car.category} color={car.color} className={className} />
}

export function Stars({ value, onChange }: { value: number; onChange?: (v: number) => void }) {
  if (!onChange) return <span className="stars" role="img" aria-label={`${value} от 5`}>{[1, 2, 3, 4, 5].map((n) => <Star key={n} size={17} className={n <= Math.round(value) ? 'on' : ''} />)}</span>
  return (
    <span className="stars big" role="radiogroup" aria-label="Оценка на клиента">
      {[1, 2, 3, 4, 5].map((n) => (
        <motion.button key={n} type="button" role="radio" aria-checked={n === value} aria-label={`${n} от 5`} whileTap={{ scale: 0.8 }} whileHover={{ y: -4 }} onClick={() => onChange(n)}>
          <Star size={34} className={n <= value ? 'on' : ''} /></motion.button>))}
    </span>
  )
}
