import { CigaretteOff, Cigarette, Cog, Fuel as FuelIcon, Plus, Search, Users } from 'lucide-react'
import { AnimatePresence, motion } from 'motion/react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { api } from '../lib/api'
import { useCars, useRentals, useSave } from '../lib/hooks'
import { CATEGORY, CLASS, FUEL, GEAR } from '../lib/labels'
import type { Car, CarClass, Category, Fuel, Transmission } from '../lib/types'
import { Badge, Button, Empty, Field, Loading, Modal, PageHead, Plate, Problem, Segments } from '../ui/basic'
import { CarArt } from '../ui/CarArt'
import { CarPicture } from '../ui/shared'

const LOOKALIKE: Record<string, string> = { А: 'A', В: 'B', Е: 'E', К: 'K', М: 'M', Н: 'H', О: 'O', Р: 'P', С: 'C', Т: 'T', У: 'Y', Х: 'X' }
export const plateKey = (s: string) => s.toUpperCase().replace(/[\s-]/g, '').replace(/[А-Я]/g, (c) => LOOKALIKE[c] ?? c)

export function Cars() {
  const cars = useCars()
  const rentals = useRentals()
  const [text, setText] = useState('')
  const [carClass, setCarClass] = useState<CarClass | null>(null)
  const [category, setCategory] = useState<Category | null>(null)
  const [smoker, setSmoker] = useState<boolean | null>(null)
  const [adding, setAdding] = useState(false)
  const go = useNavigate()
  if (cars.isPending) return <Loading />
  if (cars.isError) return <Problem error={cars.error} retry={cars.refetch} />
  const out = new Set(rentals.data?.filter((r) => r.status === 'ACTIVE').map((r) => r.carId))
  const q = text.trim().toLowerCase()
  const found = cars.data.filter((c) => (!carClass || c.carClass === carClass) && (!category || c.category === category) && (smoker === null || c.smoker === smoker)
    && (!q || `${c.brand} ${c.model}`.toLowerCase().includes(q) || c.plate.includes(plateKey(q))))
  return (
    <>
      <PageHead title="Автомобили"><Button onClick={() => setAdding(true)}><Plus size={19} />Нов автомобил</Button></PageHead>
      <div className="filters">
        <label className="search"><Search size={18} /><input type="search" placeholder="Марка, модел или номер" value={text} onChange={(e) => setText(e.target.value)} /></label>
        <Segments<CarClass | null> label="Клас" value={carClass} onChange={setCarClass} options={[[null, 'Всички класове'], ['CITY', CLASS.CITY], ['FAMILY', CLASS.FAMILY], ['LUXURY', CLASS.LUXURY]]} />
        <Segments<Category | null> label="Категория" value={category} onChange={setCategory} options={[[null, 'Всички'], ['SEDAN', 'Седан'], ['SUV', 'Джип'], ['ESTATE', 'Комби']]} />
        <Segments<boolean | null> label="Пушене" value={smoker} onChange={setSmoker} options={[[null, 'Без значение'], [false, 'Непушачи'], [true, 'Пушачи']]} />
      </div>
      {!found.length && <Empty title={cars.data.length ? 'Няма такъв автомобил' : 'Гаражът е празен'} text={cars.data.length ? 'Променете филтрите, за да видите повече.' : 'Добавете първия автомобил на фирмата.'} />}
      <motion.div layout className="car-grid">
        <AnimatePresence mode="popLayout">
          {found.map((c) => (
            <motion.div key={c.id} layout initial={{ opacity: 0, scale: 0.94 }} animate={{ opacity: 1, scale: 1 }} exit={{ opacity: 0, scale: 0.94 }} transition={{ type: 'spring', stiffness: 300, damping: 30 }}>
              <Link to={`/cars/${c.id}`} className={`car-card ${c.active ? '' : 'off'}`}>
                <div className={`car-stage ${c.carClass.toLowerCase()}`}><CarPicture car={c} /></div>
                <div className="car-title"><h2>{c.brand} {c.model}</h2>{!c.active ? <Badge tone="grey">Спрян</Badge> : out.has(c.id) ? <Badge tone="blue">На път</Badge> : <Badge tone="green">Свободен</Badge>}</div>
                <p>{CLASS[c.carClass]} · {CATEGORY[c.category]} · {c.year}</p>
                <div className="car-specs"><Plate small value={c.plate} /><span title={GEAR[c.transmission]}><Cog size={16} />{c.transmission === 'AUTOMATIC' ? 'Авт.' : 'Ръчна'}</span><span><FuelIcon size={16} />{FUEL[c.fuel]}</span><span><Users size={16} />{c.seats}</span><span title={c.smoker ? 'За пушачи' : 'За непушачи'}>{c.smoker ? <Cigarette size={16} /> : <CigaretteOff size={16} />}</span></div>
              </Link>
            </motion.div>))}
        </AnimatePresence>
      </motion.div>
      {adding && <CarForm car={null} onClose={() => setAdding(false)} onSaved={(c) => go(`/cars/${c.id}`)} />}
    </>
  )
}

const COLORS = ['#f4f5f6', '#b9c0c9', '#4a5260', '#14181f', '#c8261f', '#1746d1', '#0f7a55', '#ffc400', '#e8743b', '#7a4a2b']

export function CarForm({ car, onClose, onSaved }: { car: Car | null; onClose: () => void; onSaved?: (car: Car) => void }) {
  const [v, setV] = useState({
    plate: car?.plate ?? '', brand: car?.brand ?? '', model: car?.model ?? '', year: String(car?.year ?? new Date().getFullYear()), carClass: car?.carClass ?? 'CITY' as CarClass,
    category: car?.category ?? 'SEDAN' as Category, fuel: car?.fuel ?? 'PETROL' as Fuel, transmission: car?.transmission ?? 'MANUAL' as Transmission,
    seats: car?.seats ?? 5, color: car?.color ?? COLORS[5], smoker: car?.smoker ?? false, mileage: String(car?.mileage ?? ''),
  })
  const set = (change: Partial<typeof v>) => setV({ ...v, ...change })
  const save = useSave(() => api<Car>(car ? `/cars/${car.id}` : '/cars', car ? 'PUT' : 'POST', { ...v, year: v.year ? +v.year : null, mileage: v.mileage ? +v.mileage : null }),
    car ? 'Автомобилът е обновен' : 'Автомобилът е добавен', (c) => { onClose(); onSaved?.(c) })
  const e = save.error?.fields ?? {}
  return (
    <Modal wide title={car ? 'Редакция на автомобил' : 'Нов автомобил'} onClose={onClose}>
      <form noValidate onSubmit={(ev) => { ev.preventDefault(); save.mutate(undefined) }}>
        <div className={`car-stage preview ${v.carClass.toLowerCase()}`}><CarArt category={v.category} color={v.color} /><Plate value={plateKey(v.plate) || 'B0000AA'} /></div>
        <div className="grid2">
          <Field label="Регистрационен номер" error={e.plate}>{(p) => <input {...p} value={v.plate} placeholder="B1234AK" onChange={(x) => set({ plate: x.target.value })} />}</Field>
          <Field label="Пробег (км)" error={e.mileage}>{(p) => <input {...p} inputMode="numeric" value={v.mileage} onChange={(x) => set({ mileage: x.target.value.replace(/\D/g, '') })} />}</Field>
          <Field label="Марка" error={e.brand}>{(p) => <input {...p} value={v.brand} onChange={(x) => set({ brand: x.target.value })} />}</Field>
          <Field label="Модел" error={e.model}>{(p) => <input {...p} value={v.model} onChange={(x) => set({ model: x.target.value })} />}</Field>
          <Field label="Година" error={e.year}>{(p) => <input {...p} inputMode="numeric" maxLength={4} value={v.year} onChange={(x) => set({ year: x.target.value.replace(/\D/g, '') })} />}</Field>
          <Field label="Места" error={e.seats}>{(p) => <select {...p} value={v.seats} onChange={(x) => set({ seats: +x.target.value })}>{[2, 3, 4, 5, 6, 7, 8, 9].map((n) => <option key={n}>{n}</option>)}</select>}</Field>
          <Field label="Гориво" error={e.fuel}>{(p) => <select {...p} value={v.fuel} onChange={(x) => set({ fuel: x.target.value as Fuel })}>{Object.entries(FUEL).map(([k, t]) => <option key={k} value={k}>{t}</option>)}</select>}</Field>
          <Field label="Скоростна кутия" error={e.transmission}>{(p) => <select {...p} value={v.transmission} onChange={(x) => set({ transmission: x.target.value as Transmission })}>{Object.entries(GEAR).map(([k, t]) => <option key={k} value={k}>{t}</option>)}</select>}</Field>
        </div>
        <div className="form-row"><span>Клас</span><Segments<CarClass> label="Клас" value={v.carClass} onChange={(carClass) => set({ carClass })} options={Object.entries(CLASS) as [CarClass, string][]} /></div>
        <div className="form-row"><span>Категория</span><Segments<Category> label="Категория" value={v.category} onChange={(category) => set({ category })} options={Object.entries(CATEGORY) as [Category, string][]} /></div>
        <div className="form-row"><span>Пушене</span><Segments<boolean> label="Пушене" value={v.smoker} onChange={(smoker) => set({ smoker })} options={[[false, 'За непушачи'], [true, 'За пушачи']]} /></div>
        <div className="form-row"><span>Цвят</span><div className="swatches">{COLORS.map((c) => <button key={c} type="button" style={{ background: c }} aria-label={`Цвят ${c}`} aria-pressed={c === v.color} onClick={() => set({ color: c })} />)}<input type="color" aria-label="Друг цвят" value={v.color} onChange={(x) => set({ color: x.target.value })} /></div></div>
        <footer className="actions"><Button kind="plain" onClick={onClose}>Отказ</Button><Button type="submit" busy={save.isPending}>Запиши</Button></footer>
      </form>
    </Modal>
  )
}
