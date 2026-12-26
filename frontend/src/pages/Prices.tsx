import { useState } from 'react'
import { motion } from 'motion/react'
import { api } from '../lib/api'
import { useRates, useSave } from '../lib/hooks'
import { CLASS, eur, km, plural } from '../lib/labels'
import type { CarClass, Rate } from '../lib/types'
import { Button, Counter, Field, Loading, PageHead, Problem } from '../ui/basic'
import { CarArt } from '../ui/CarArt'

const LOOK = { CITY: ['SEDAN', '#e8743b'], FAMILY: ['ESTATE', '#1746d1'], LUXURY: ['SUV', '#14181f'] } as const

export function Prices() {
  const rates = useRates()
  const [days, setDays] = useState(3)
  const [distance, setDistance] = useState(200)
  if (rates.isPending) return <Loading />
  if (rates.isError) return <Problem error={rates.error} retry={rates.refetch} />
  return (
    <>
      <PageHead title="Цени" note="Новата цена важи за следващите наеми. Вече отдадените автомобили запазват старата." />
      <section className="panel trial"><h2>Пробна сметка</h2>
        <label>{plural(days, 'ден', 'дни')}<input type="range" min={1} max={14} value={days} onChange={(e) => setDays(+e.target.value)} /></label>
        <label>{km(distance)}<input type="range" min={0} max={2000} step={50} value={distance} onChange={(e) => setDistance(+e.target.value)} /></label></section>
      <div className="price-grid">{(['CITY', 'FAMILY', 'LUXURY'] as CarClass[]).map((c, i) => (
        <motion.div key={c} initial={{ opacity: 0, y: 30 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: i * 0.08 }}><PriceCard carClass={c} rate={rates.data.find((r) => r.carClass === c)} days={days} distance={distance} /></motion.div>))}</div>
    </>
  )
}

function PriceCard({ carClass, rate, days, distance }: { carClass: CarClass; rate?: Rate; days: number; distance: number }) {
  const text = (v?: number) => (v === undefined ? '' : v.toFixed(2).replace('.', ','))
  const [day, setDay] = useState(text(rate?.pricePerDay))
  const [perKm, setPerKm] = useState(text(rate?.pricePerKm))
  const value = (s: string) => (s.trim() ? Number(s.replace(',', '.')) : null)
  const save = useSave(() => api(`/class-rates/${carClass}`, 'PUT', { pricePerDay: value(day), pricePerKm: value(perKm) }), `Цената за клас „${CLASS[carClass]}“ е записана`)
  const changed = value(day) !== (rate?.pricePerDay ?? null) || value(perKm) !== (rate?.pricePerKm ?? null)
  const total = (value(day) || 0) * days + (value(perKm) || 0) * distance
  const [category, color] = LOOK[carClass]
  const clean = (s: string) => s.replace(/[^\d.,]/g, '')
  return (
    <form className="price-card" noValidate onSubmit={(e) => { e.preventDefault(); save.mutate(undefined) }}>
      <div className={`car-stage ${carClass.toLowerCase()}`}><CarArt category={category} color={color} /></div>
      <h2>{CLASS[carClass]}</h2>
      <div className="grid2">
        <Field label="На ден (€)" error={save.error?.fields.pricePerDay}>{(p) => <input {...p} inputMode="decimal" value={day} onChange={(e) => setDay(clean(e.target.value))} />}</Field>
        <Field label="На километър (€)" error={save.error?.fields.pricePerKm}>{(p) => <input {...p} inputMode="decimal" value={perKm} onChange={(e) => setPerKm(clean(e.target.value))} />}</Field></div>
      <div className="total"><span>Пробна сметка</span><strong><Counter value={Number.isFinite(total) ? total : 0} format={eur} /></strong></div>
      <Button type="submit" busy={save.isPending} disabled={!changed}>Запиши цената</Button>
    </form>
  )
}
