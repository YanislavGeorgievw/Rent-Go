import { ImagePlus, KeyRound, Pencil, Trash2 } from 'lucide-react'
import { AnimatePresence, motion } from 'motion/react'
import { useRef, useState } from 'react'
import { Link, useParams } from 'react-router'
import { api } from '../lib/api'
import { useCar, useRentals, useSave } from '../lib/hooks'
import { CATEGORY, CLASS, eur, FUEL, GEAR, km } from '../lib/labels'
import { Badge, Button, Confirm, Loading, PageHead, Plate, Problem } from '../ui/basic'
import { CarArt } from '../ui/CarArt'
import { RentalBadge } from '../ui/shared'
import { when } from '../lib/labels'
import { CarForm } from './Cars'

export function CarPage() {
  const id = Number(useParams().id)
  const car = useCar(id)
  const rentals = useRentals()
  const [edit, setEdit] = useState(false)
  const [remove, setRemove] = useState<number | null>(null)
  const [shown, setShown] = useState(0)
  const file = useRef<HTMLInputElement>(null)
  const upload = useSave(async (files: File[]) => { for (const f of files) { const body = new FormData(); body.append('file', f); await api(`/cars/${id}/photos`, 'POST', body) } }, 'Снимките са добавени')
  const drop = useSave((photo: number) => api(`/cars/${id}/photos/${photo}`, 'DELETE'), 'Снимката е изтрита', () => { setRemove(null); setShown(0) })
  const toggle = useSave((active: boolean) => api(`/cars/${id}/active`, 'PATCH', { active }), 'Промяната е записана')
  if (car.isPending) return <Loading />
  if (car.isError) return <Problem error={car.error} retry={car.refetch} />
  const c = car.data
  const history = rentals.data?.filter((r) => r.carId === id) ?? []
  const current = history.find((r) => r.status === 'ACTIVE')
  const photo = c.photoIds[shown] ?? c.photoIds[0]
  return (
    <>
      <PageHead title={`${c.brand} ${c.model}`} note={<><Plate value={c.plate} /> {!c.active ? <Badge tone="grey">Спрян</Badge> : current ? <Badge tone="blue">На път</Badge> : <Badge tone="green">Свободен</Badge>}</>}>
        <Button kind="ghost" onClick={() => toggle.mutate(!c.active)}>{c.active ? 'Спри от наем' : 'Активирай'}</Button>
        <Button kind="plain" onClick={() => setEdit(true)}><Pencil size={18} />Редакция</Button>
        {current ? <Link className="btn primary" to={`/rentals/${current.id}`}>Към наема</Link> : c.active && <Link className="btn primary" to={`/rentals/new?car=${id}`}><KeyRound size={19} />Отдай</Link>}
      </PageHead>
      <div className="two">
        <section className="gallery">
          <div className={`car-stage hero ${c.carClass.toLowerCase()}`}>
            <AnimatePresence mode="wait">{photo ? <motion.img key={photo} src={`/api/cars/${id}/photos/${photo}`} alt={`${c.brand} ${c.model}`} initial={{ opacity: 0, scale: 1.04 }} animate={{ opacity: 1, scale: 1 }} exit={{ opacity: 0 }} transition={{ duration: 0.25 }} />
              : <motion.div key="art" className="stage-art" initial={{ x: -200, opacity: 0 }} animate={{ x: 0, opacity: 1 }} transition={{ type: 'spring', stiffness: 60, damping: 14 }}><CarArt category={c.category} color={c.color} /></motion.div>}</AnimatePresence>
          </div>
          <div className="thumbs">
            {c.photoIds.map((p, i) => <div key={p} className={p === photo ? 'on' : ''}><button type="button" aria-label={`Снимка ${i + 1}`} onClick={() => setShown(i)}><img src={`/api/cars/${id}/photos/${p}`} alt="" /></button><button type="button" className="icon-btn" aria-label={`Изтрий снимка ${i + 1}`} onClick={() => setRemove(p)}><Trash2 size={15} /></button></div>)}
            {c.photoIds.length < 8 && <button type="button" className="add-photo" disabled={upload.isPending} onClick={() => file.current?.click()}><ImagePlus size={22} />{upload.isPending ? 'Качване…' : 'Добави снимки'}</button>}
            <input ref={file} type="file" hidden multiple accept="image/jpeg,image/png" onChange={(e) => { upload.mutate([...(e.target.files ?? [])]); e.target.value = '' }} />
          </div>
        </section>
        <section className="panel"><h2>Характеристики</h2>
          <dl><dt>Клас</dt><dd>{CLASS[c.carClass]}</dd><dt>Категория</dt><dd>{CATEGORY[c.category]}</dd><dt>Година</dt><dd>{c.year}</dd><dt>Пробег</dt><dd>{km(c.mileage)}</dd><dt>Гориво</dt><dd>{FUEL[c.fuel]}</dd><dt>Скорости</dt><dd>{GEAR[c.transmission]}</dd><dt>Места</dt><dd>{c.seats}</dd><dt>Пушене</dt><dd>{c.smoker ? 'За пушачи' : 'За непушачи'}</dd></dl></section>
      </div>
      <section className="panel"><h2>История</h2>
        {!history.length ? <p className="muted">Автомобилът още не е отдаван.</p> : <div className="table-wrap"><table><thead><tr><th>Клиент</th><th>От</th><th>Срок</th><th>Състояние</th><th className="r">Цена</th></tr></thead>
          <tbody>{history.map((r) => <tr key={r.id}><td><Link to={`/rentals/${r.id}`}>{r.clientName}</Link></td><td>{when(r.startAt)}</td><td>{when(r.plannedEnd)}</td><td><RentalBadge r={r} /></td><td className="r">{r.totalPrice === null ? '–' : eur(r.totalPrice)}</td></tr>)}</tbody></table></div>}</section>
      {edit && <CarForm car={c} onClose={() => setEdit(false)} />}
      {remove && <Confirm title="Изтриване на снимка" text="Снимката се изтрива завинаги." action="Изтрий снимката" busy={drop.isPending} onConfirm={() => drop.mutate(remove)} onClose={() => setRemove(null)} />}
    </>
  )
}
