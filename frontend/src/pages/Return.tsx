import { useQuery } from '@tanstack/react-query'
import { Check, ShieldCheck, TriangleAlert } from 'lucide-react'
import { AnimatePresence, motion } from 'motion/react'
import { useState } from 'react'
import { Navigate, useNavigate, useParams } from 'react-router'
import { api, ApiError } from '../lib/api'
import { useDebounced, useSave } from '../lib/hooks'
import { eur, km, plural } from '../lib/labels'
import type { Price, RentalDetails } from '../lib/types'
import { Button, Counter, Field, Loading, PageHead, Plate, Problem } from '../ui/basic'
import { DamagePicker, newDamage, toDamages, type DamageDraft } from '../ui/DamagePicker'
import { DamagePhotos } from '../ui/DamagePhotos'
import { FuelGauge } from '../ui/FuelGauge'
import { Stars } from '../ui/shared'

export function Return() {
  const { id } = useParams()
  const go = useNavigate()
  const rental = useQuery({ queryKey: ['rentals', Number(id)], queryFn: () => api<RentalDetails>(`/rentals/${id}`) })
  const [endKm, setEndKm] = useState('')
  const [problems, setProblems] = useState<boolean | null>(null)
  const [damages, setDamages] = useState<DamageDraft[]>([])
  const [fuel, setFuel] = useState(100)
  const [notes, setNotes] = useState('')
  const [score, setScore] = useState(0)
  const [comment, setComment] = useState('')
  const list = problems ? toDamages(damages) : []
  const cost = list.reduce((s, d) => s + (d.cost || 0), 0)
  const ask = useDebounced(`${endKm}|${cost.toFixed(2)}`)
  const price = useQuery({
    queryKey: ['preview', id, ask],
    queryFn: () => { const [e, c] = ask.split('|'); return api<Price>(`/rentals/${id}/price-preview`, 'POST', { endKm: +e, damages: +c }) },
    enabled: endKm !== '' && ask !== '' && !ask.startsWith('|'), placeholderData: (p) => p, retry: false, staleTime: 0,
  })
  const save = useSave(() => api<RentalDetails>(`/rentals/${id}/return`, 'POST', {
    endKm: +endKm, status: problems ? 'PROBLEMS' : 'OK', score, comment, protocol: problems ? { fuelLevel: fuel, notes, damages: list } : null,
  }), 'Автомобилът е върнат', () => go(`/rentals/${id}`))
  if (rental.isPending) return <Loading />
  if (rental.isError) return <Problem error={rental.error} retry={rental.refetch} />
  if (rental.data.summary.status === 'RETURNED' && !save.isSuccess) return <Navigate to={`/rentals/${id}`} replace />
  const { summary, startKm } = rental.data
  const kmError = price.error instanceof ApiError ? price.error.fields.endKm ?? price.error.message : undefined
  const complete = endKm !== '' && !kmError && problems !== null && score > 0 && (!problems || (damages.length > 0 ? damages.every((d) => d.description.trim()) : notes.trim() !== ''))
  const p = kmError ? undefined : price.data
  return (
    <>
      <PageHead title="Връщане" note={<>{summary.carName} <Plate small value={summary.plate} /> от {summary.clientName}</>} />
      <div className="two">
        <div className="stack">
          <section className="panel">
            <h2>Километраж</h2>
            <Field label="Краен пробег" error={kmError} hint={`При отдаване: ${km(startKm)}`}>{(f) => <input {...f} autoFocus className="odometer" inputMode="numeric" maxLength={7} value={endKm} placeholder={String(startKm)} onChange={(e) => setEndKm(e.target.value.replace(/\D/g, ''))} />}</Field>
          </section>
          <DamagePhotos rentalId={Number(id)} onConfirm={(part, text) => { setProblems(true); setDamages((all) => [...all, newDamage(part, text)]) }} />
          <section className="panel">
            <h2>Как се върна колата?</h2>
            <div className="verdict">
              <button type="button" aria-pressed={problems === false} className="good" onClick={() => setProblems(false)}><ShieldCheck size={30} /><b>Без проблеми</b><span>Състоянието е същото</span></button>
              <button type="button" aria-pressed={problems === true} className="bad" onClick={() => setProblems(true)}><TriangleAlert size={30} /><b>Има проблем</b><span>Нов опис протокол</span></button>
            </div>
            <AnimatePresence initial={false}>
              {problems && (
                <motion.div initial={{ height: 0, opacity: 0 }} animate={{ height: 'auto', opacity: 1 }} exit={{ height: 0, opacity: 0 }} style={{ overflow: 'hidden' }}>
                  <DamagePicker value={damages} onChange={setDamages} withCost errors={save.error?.fields} />
                  <FuelGauge value={fuel} onChange={setFuel} />
                  <Field label="Бележки">{(f) => <textarea {...f} rows={3} maxLength={1000} value={notes} onChange={(e) => setNotes(e.target.value)} />}</Field>
                </motion.div>)}
            </AnimatePresence>
          </section>
          <section className="panel">
            <h2>Оценка на клиента</h2>
            <Stars value={score} onChange={setScore} />
            <Field label="Коментар (по желание)">{(f) => <input {...f} maxLength={500} value={comment} onChange={(e) => setComment(e.target.value)} />}</Field>
          </section>
        </div>
        <section className="panel sticky bill">
          <h2>Сметка</h2>
          <div className="receipt">
            <div><span>{p ? plural(p.days, 'ден', 'дни') : 'Дни'} × {eur(rental.data.dayRate)}</span><b>{p ? eur(p.daysAmount) : '–'}</b></div>
            <div><span>{p ? km(p.kilometres) : 'Километри'} × {eur(rental.data.kmRate)}</span><b>{p ? eur(p.kilometresAmount) : '–'}</b></div>
            <div><span>Щети</span><b>{p ? eur(p.damagesAmount) : '–'}</b></div>
          </div>
          <div className="total"><span>Общо</span><strong>{p ? <Counter value={p.total} format={eur} /> : '–'}</strong></div>
          <Button disabled={!complete} busy={save.isPending} onClick={() => save.mutate(undefined)}><Check size={19} />Приключи наема</Button>
          {!complete && <small className="muted">Попълнете пробег, състояние и оценка.</small>}
        </section>
      </div>
    </>
  )
}
