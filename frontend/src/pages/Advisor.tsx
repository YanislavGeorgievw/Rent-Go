import { useMutation, useQuery } from '@tanstack/react-query'
import { KeyRound, Search } from 'lucide-react'
import { motion } from 'motion/react'
import { useState } from 'react'
import { useNavigate } from 'react-router'
import { api, ApiError } from '../lib/api'
import { CATEGORY, CLASS, eur, FUEL, GEAR } from '../lib/labels'
import type { Car, CarClass, Category, Fuel, Transmission } from '../lib/types'
import { Button, Empty, Field, Loading, PageHead, Plate, Problem, Segments } from '../ui/basic'
import { CarPicture } from '../ui/shared'

interface Needs { carClass: CarClass | null; category: Category | null; smoker: boolean | null; fuel: Fuel | null; transmission: Transmission | null; minSeats: number | null; maxPricePerDay: number | null }
interface Suggestion { car: Car; pricePerDay: number; pricePerKm: number }
const NONE: Needs = { carClass: null, category: null, smoker: null, fuel: null, transmission: null, minSeats: null, maxPricePerDay: null }
const EXAMPLES = ['Семейна кола за 5 души, непушачи', 'Луксозен седан с автоматик', 'Малка кола за града до 40 евро']

export function Advisor() {
  const go = useNavigate()
  const [text, setText] = useState('')
  const [days, setDays] = useState(3)
  const [needs, setNeeds] = useState<Needs | null>(null)
  const understand = useMutation<{ needs: Needs; source: 'MODEL' | 'KEYWORDS' }, ApiError, string>({
    mutationFn: (t) => api('/ai/car-recommendations/interpret', 'POST', { text: t }), onSuccess: (r) => setNeeds(r.needs),
  })
  const found = useQuery({
    queryKey: ['advice', needs, days], enabled: needs !== null, placeholderData: (p) => p,
    queryFn: () => api<Suggestion[]>('/ai/car-recommendations', 'POST', { needs, until: new Date(Date.now() + days * 86_400_000).toISOString() }),
  })
  const set = (change: Partial<Needs>) => setNeeds({ ...(needs ?? NONE), ...change })
  const pick = <K extends 'carClass' | 'category' | 'fuel' | 'transmission'>(key: K, label: string, options: Record<string, string>) => (
    <Field label={label}>{(p) => <select {...p} className={needs?.[key] ? 'set' : ''} value={needs?.[key] ?? ''} onChange={(e) => set({ [key]: e.target.value || null })}><option value="">Без значение</option>{Object.entries(options).map(([k, t]) => <option key={k} value={k}>{t}</option>)}</select>}</Field>)
  return (
    <>
      <PageHead title="Съветник" note="Опишете с думи какво търси клиентът. Системата разпознава изискванията и показва свободните автомобили." />
      <form className="ask" onSubmit={(e) => { e.preventDefault(); understand.mutate(text) }}>
        <textarea autoFocus rows={2} maxLength={500} aria-label="Какво търси клиентът" placeholder="Например: семейство с две деца, трябва им комби за 5 дни" value={text} onChange={(e) => setText(e.target.value)}
          onKeyDown={(e) => { if (e.key === 'Enter' && !e.shiftKey && text.trim()) { e.preventDefault(); understand.mutate(text) } }} />
        <Button type="submit" busy={understand.isPending} disabled={!text.trim()}><Search size={19} />Намери кола</Button>
      </form>
      {!needs && <div className="chips">{EXAMPLES.map((x) => <button key={x} type="button" onClick={() => { setText(x); understand.mutate(x) }}>{x}</button>)}<button type="button" onClick={() => setNeeds(NONE)}>Избери филтрите ръчно</button></div>}
      {understand.isError && <p className="form-error" role="alert">{understand.error.message}</p>}
      {understand.isPending && <Loading />}
      {needs && !understand.isPending && (
        <motion.div className="stack" initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }}>
          <section className="panel">
            <div className="panel-head"><h2>Какво разбрахме</h2>{understand.data && <small className="muted">{understand.data.source === 'MODEL' ? 'Разпознато от локален езиков модел' : 'Разпознато по ключови думи'}. Поправете, ако нещо не е точно.</small>}</div>
            <div className="needs">
              {pick('carClass', 'Клас', CLASS)}{pick('category', 'Категория', CATEGORY)}{pick('fuel', 'Гориво', FUEL)}{pick('transmission', 'Скорости', GEAR)}
              <Field label="Пушене">{(p) => <select {...p} className={needs.smoker !== null ? 'set' : ''} value={String(needs.smoker)} onChange={(e) => set({ smoker: e.target.value === 'null' ? null : e.target.value === 'true' })}><option value="null">Без значение</option><option value="false">За непушачи</option><option value="true">За пушачи</option></select>}</Field>
              <Field label="Поне места">{(p) => <select {...p} className={needs.minSeats ? 'set' : ''} value={needs.minSeats ?? ''} onChange={(e) => set({ minSeats: +e.target.value || null })}><option value="">Без значение</option>{[1, 2, 3, 4, 5, 6, 7, 8, 9].map((n) => <option key={n}>{n}</option>)}</select>}</Field>
              <Field label="До € на ден">{(p) => <input {...p} type="number" min={1} className={needs.maxPricePerDay ? 'set' : ''} placeholder="Без лимит" value={needs.maxPricePerDay ?? ''} onChange={(e) => set({ maxPricePerDay: +e.target.value || null })} />}</Field>
            </div>
            <Segments label="Срок" value={days} onChange={setDays} options={[1, 2, 3, 5, 7, 14].map((d) => [d, `${d} ${d === 1 ? 'ден' : 'дни'}`])} />
          </section>
          {found.isError ? <Problem error={found.error} retry={found.refetch} /> : !found.data ? <Loading /> : !found.data.length ? <Empty title="Няма свободна кола с тези изисквания" text="Премахнете някой от филтрите, за да видите близки предложения." />
            : <div className="car-grid">{found.data.map(({ car, pricePerDay, pricePerKm }, i) => (
              <motion.article key={car.id} layout className="car-card" initial={{ opacity: 0, x: -60 }} animate={{ opacity: 1, x: 0 }} transition={{ type: 'spring', stiffness: 120, damping: 18, delay: Math.min(i, 8) * 0.06 }}>
                <div className={`car-stage ${car.carClass.toLowerCase()}`}><CarPicture car={car} /></div>
                <div className="car-title"><h2>{car.brand} {car.model}</h2><Plate small value={car.plate} /></div>
                <p>{CLASS[car.carClass]} · {CATEGORY[car.category]} · {car.seats} места · {FUEL[car.fuel]}</p>
                <div className="car-title"><span><b>{eur(pricePerDay)}</b> на ден + {eur(pricePerKm)}/км</span><Button onClick={() => go(`/rentals/new?car=${car.id}`)}><KeyRound size={17} />Отдай</Button></div>
              </motion.article>))}</div>}
        </motion.div>)}
    </>
  )
}
