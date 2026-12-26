import { ArrowLeft, ArrowRight, Check, Search, UserPlus } from 'lucide-react'
import { AnimatePresence, motion } from 'motion/react'
import { useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { api } from '../lib/api'
import { useCars, useClients, useDebounced, useRates, useRentals, useSave } from '../lib/hooks'
import { CLASS, date, eur, km, plural } from '../lib/labels'
import type { CarClass, Client, RentalDetails } from '../lib/types'
import { Button, Empty, Field, Loading, PageHead, Plate, Segments } from '../ui/basic'
import { TopCar } from '../ui/CarArt'
import { DamagePicker, toDamages, type DamageDraft } from '../ui/DamagePicker'
import { FuelGauge } from '../ui/FuelGauge'
import { RiskCard } from '../ui/Risk'
import { CarPicture } from '../ui/shared'
import { ClientForm } from './Clients'

const STEPS = ['Клиент', 'Автомобил и срок', 'Състояние']
const pad = (n: number) => String(n).padStart(2, '0')
const toInput = (d: Date) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`
const inDays = (days: number) => toInput(new Date(Date.now() + days * 86_400_000))

export function Issue() {
  const [params] = useSearchParams()
  const go = useNavigate()
  const [step, setStepValue] = useState(0)
  const setStep = (next: number) => { setStepValue(next); window.scrollTo({ top: 0, behavior: 'smooth' }) }
  const [client, setClient] = useState<Client | null>(null)
  const [adding, setAdding] = useState(false)
  const [text, setText] = useState('')
  const [carId, setCarId] = useState(Number(params.get('car')) || 0)
  const [carClass, setCarClass] = useState<CarClass | null>(null)
  const [days, setDays] = useState(3)
  const [end, setEnd] = useState(() => inDays(3))
  const [fuel, setFuel] = useState(100)
  const [notes, setNotes] = useState('')
  const [damages, setDamages] = useState<DamageDraft[]>([])
  const cars = useCars()
  const rentals = useRentals()
  const rates = useRates()
  const clients = useClients(useDebounced(text))
  const save = useSave(() => api<RentalDetails>('/rentals', 'POST', {
    carId, clientId: client!.id, plannedEnd: new Date(end).toISOString(), protocol: { fuelLevel: fuel, notes, damages: toDamages(damages) },
  }), 'Автомобилът е отдаден. Приятен път!', (r) => go(`/rentals/${r.summary.id}`))
  if (!cars.data || !rentals.data || !rates.data) return <Loading />

  const busy = new Set(rentals.data.filter((r) => r.status === 'ACTIVE').map((r) => r.carId))
  const free = cars.data.filter((c) => c.active && !busy.has(c.id) && (!carClass || c.carClass === carClass))
  const car = cars.data.find((c) => c.id === carId && c.active && !busy.has(c.id))
  const rate = rates.data.find((r) => r.carClass === car?.carClass)
  const endTime = +new Date(end)
  const validEnd = endTime > Date.now()
  const paidDays = validEnd ? Math.max(1, Math.ceil((endTime - Date.now() - 60_000) / 86_400_000)) : 0
  const ready = [!!client, !!car && !!rate && validEnd, damages.every((d) => d.description.trim())]

  return (
    <>
      <PageHead title="Отдаване" />
      <ol className="route" aria-label="Стъпки">
        <span className="route-car" style={{ left: `calc(28px + (100% - 56px) * ${step / 2})` }}><TopCar /></span>
        {STEPS.map((s, i) => <li key={s} className={i < step ? 'done' : i === step ? 'now' : ''}><button type="button" disabled={i > step} onClick={() => setStep(i)} aria-current={i === step ? 'step' : undefined}><i>{i < step ? <Check size={15} /> : i + 1}</i>{s}</button></li>)}
      </ol>
      <AnimatePresence mode="wait" initial={false}>
        <motion.div key={step} initial={{ opacity: 0, x: 50 }} animate={{ opacity: 1, x: 0 }} exit={{ opacity: 0, x: -50 }} transition={{ duration: 0.2 }}>
          {step === 0 && (
            <section className="panel">
              <div className="panel-head"><h2>Кой наема?</h2><Button kind="plain" onClick={() => setAdding(true)}><UserPlus size={18} />Нов клиент</Button></div>
              <label className="search wide"><Search size={18} /><input autoFocus type="search" placeholder="Име, телефон или номер на книжка" value={text} onChange={(e) => setText(e.target.value)} /></label>
              {client && <RiskCard key={client.id} clientId={client.id} compact />}
              <div className="pick-list">
                {clients.data?.filter((c) => c.active).slice(0, 12).map((c) => (
                  <button key={c.id} type="button" className="pick" aria-pressed={client?.id === c.id} onClick={() => setClient(c)}><span className="avatar">{c.fullName[0]}</span><span><b>{c.fullName}</b><small>{c.phone} · книжка {c.licenceNumber}</small></span>{client?.id === c.id && <Check />}</button>))}
                {clients.data && !clients.data.length && <p className="muted">Няма такъв клиент. Регистрирайте го с бутона „Нов клиент“.</p>}
              </div>
            </section>)}
          {step === 1 && (
            <div className="two">
              <section className="panel">
                <div className="panel-head"><h2>Коя кола?</h2><Segments<CarClass | null> label="Клас" value={carClass} onChange={setCarClass} options={[[null, 'Всички'], ['CITY', CLASS.CITY], ['FAMILY', CLASS.FAMILY], ['LUXURY', CLASS.LUXURY]]} /></div>
                {!free.length && <Empty title="Няма свободни автомобили" text="Изберете друг клас или изчакайте връщане." />}
                <div className="car-pick">{free.map((c) => <button key={c.id} type="button" aria-pressed={c.id === carId} onClick={() => setCarId(c.id)}><CarPicture car={c} /><b>{c.brand} {c.model}</b><Plate small value={c.plate} /></button>)}</div>
              </section>
              <section className="panel sticky">
                <h2>До кога?</h2>
                <Segments label="Дни" value={days} onChange={(d) => { setDays(d); setEnd(inDays(d)) }} options={[1, 2, 3, 5, 7, 14].map((d) => [d, `${d} ${d === 1 ? 'ден' : 'дни'}`])} />
                <Field label="Краен срок" error={validEnd ? undefined : 'Срокът трябва да е в бъдещето.'}>{(p) => <input {...p} type="datetime-local" value={end} min={toInput(new Date())} onChange={(e) => { setEnd(e.target.value); setDays(0) }} />}</Field>
                {car && !rate && <p className="form-error">Няма цена за клас „{CLASS[car.carClass]}“. <Link to="/prices">Задайте я тук.</Link></p>}
                {car && rate && validEnd && <div className="receipt"><div><span>{plural(paidDays, 'ден', 'дни')} × {eur(rate.pricePerDay)}</span><b>{eur(paidDays * rate.pricePerDay)}</b></div><div><span>За всеки километър</span><b>{eur(rate.pricePerKm)}</b></div></div>}
              </section>
            </div>)}
          {step === 2 && car && client && (
            <div className="two">
              <section className="panel"><h2>Състояние при отдаване</h2><DamagePicker value={damages} onChange={setDamages} withCost={false} errors={save.error?.fields} />
                <Field label="Бележки">{(p) => <textarea {...p} rows={3} maxLength={1000} placeholder="Чистота, оборудване, документи" value={notes} onChange={(e) => setNotes(e.target.value)} />}</Field></section>
              <section className="panel sticky"><CarPicture car={car} className="summary-car" /><h2>{car.brand} {car.model}</h2><Plate value={car.plate} />
                <FuelGauge value={fuel} onChange={setFuel} />
                <dl><dt>Клиент</dt><dd>{client.fullName}</dd><dt>Пробег</dt><dd>{km(car.mileage)}</dd><dt>Срок</dt><dd>{date(end)}, {end.slice(11)}</dd></dl></section>
            </div>)}
        </motion.div>
      </AnimatePresence>
      <footer className="step-bar">
        {step > 0 ? <Button kind="plain" onClick={() => setStep(step - 1)}><ArrowLeft size={18} />Назад</Button> : <span />}
        {step < 2 ? <Button disabled={!ready[step]} onClick={() => setStep(step + 1)}>Напред<ArrowRight size={18} /></Button>
          : <Button disabled={!ready[2] || !ready[1]} busy={save.isPending} onClick={() => save.mutate(undefined)}><Check size={18} />Отдай автомобила</Button>}
      </footer>
      {adding && <ClientForm client={null} onClose={() => setAdding(false)} onSaved={(c) => { setClient(c); setText(c.fullName) }} />}
    </>
  )
}
