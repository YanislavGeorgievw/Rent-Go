import { useQuery } from '@tanstack/react-query'
import { motion } from 'motion/react'
import { useState } from 'react'
import { Link } from 'react-router'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { api } from '../lib/api'
import { useDebounced } from '../lib/hooks'
import { CATEGORY, CLASS, eur, km, num, plural, when } from '../lib/labels'
import type { CarClass, Category, Rental } from '../lib/types'
import { Badge, Counter, Empty, Field, Loading, PageHead, Plate, Problem, Segments } from '../ui/basic'
import { CarArt } from '../ui/CarArt'
import { RentalBadge, Stars } from '../ui/shared'

type Tab = 'available-cars' | 'rental-history' | 'operators' | 'client-ratings' | 'statistics'
interface Range { from: string; to: string }
interface Available { id: number; plate: string; brand: string; model: string; carClass: CarClass; category: Category; smoker: boolean; seats: number; color: string }
interface HistoryRow { id: number; carId: number; carName: string; plate: string; clientId: number; clientName: string; startAt: string; plannedEnd: string; actualEnd: string | null; status: Rental['status']; returnStatus: Rental['returnStatus']; late: boolean; kilometres: number | null; totalPrice: number | null }
interface OperatorRow { id: number; fullName: string; active: boolean; issued: number; returned: number; revenue: number }
interface ClientRow { id: number; fullName: string; returned: number; averageScore: number; damages: number; delays: number; revenue: number }
interface Stats { models: { brand: string; model: string; carClass: CarClass; category: Category; rentals: number; days: number; kilometres: number; revenue: number }[]; days: { day: string; rentals: number; revenue: number }[] }

const pad = (n: number) => String(n).padStart(2, '0')
const iso = (d: Date) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
const shift = (days: number, from = new Date()) => new Date(from.getFullYear(), from.getMonth(), from.getDate() + days)
const TABS: [Tab, string][] = [['statistics', 'Статистики'], ['rental-history', 'История'], ['available-cars', 'Налични автомобили'], ['operators', 'Оператори'], ['client-ratings', 'Рейтинг на клиенти']]

export function Reports() {
  const [tab, setTab] = useState<Tab>('statistics')
  const [days, setDays] = useState(30)
  const [range, setRange] = useState<Range>({ from: iso(shift(-29)), to: iso(new Date()) })
  const valid = range.from !== '' && range.to !== '' && range.from <= range.to
  return (
    <>
      <PageHead title="Справки" />
      <Segments<Tab> label="Справка" value={tab} onChange={setTab} options={TABS} />
      <section className="panel period">
        <Segments label="Период" value={days} onChange={(d) => { setDays(d); setRange({ from: iso(shift(1 - d)), to: iso(new Date()) }) }} options={[[7, '7 дни'], [30, '30 дни'], [90, '90 дни'], [365, 'Година']]} />
        <Field label="От">{(p) => <input {...p} type="date" value={range.from} max={range.to} onChange={(e) => { setDays(0); setRange({ ...range, from: e.target.value }) }} />}</Field>
        <Field label="До">{(p) => <input {...p} type="date" value={range.to} min={range.from} onChange={(e) => { setDays(0); setRange({ ...range, to: e.target.value }) }} />}</Field>
      </section>
      {!valid ? <Empty title="Проверете периода" text="Началната дата трябва да е преди крайната." />
        : <motion.div key={tab} className="stack" initial={{ opacity: 0, y: 14 }} animate={{ opacity: 1, y: 0 }}>
          {tab === 'statistics' ? <Statistics range={range} /> : tab === 'rental-history' ? <History range={range} /> : tab === 'operators' ? <Operators range={range} /> : tab === 'client-ratings' ? <Ratings range={range} /> : <AvailableCars range={range} />}
        </motion.div>}
    </>
  )
}

const useReport = <T,>(name: Tab, range: Range, more = '') =>
  useQuery({ queryKey: ['reports', name, range, more], queryFn: () => api<T>(`/reports/${name}?from=${range.from}&to=${range.to}${more}`), placeholderData: (p) => p })
const Nothing = () => <section className="panel"><Empty title="Няма данни за периода" text="Изберете по-дълъг период или други филтри." /></section>

function Statistics({ range }: { range: Range }) {
  const [carClass, setCarClass] = useState<CarClass | null>(null)
  const [category, setCategory] = useState<Category | null>(null)
  const [smoker, setSmoker] = useState<boolean | null>(null)
  const [model, setModel] = useState('')
  const search = useDebounced(model.trim())
  const more = `${carClass ? `&carClass=${carClass}` : ''}${category ? `&category=${category}` : ''}${smoker === null ? '' : `&smoker=${smoker}`}${search ? `&search=${encodeURIComponent(search)}` : ''}`
  const report = useReport<Stats>('statistics', range, more)
  const sum = (key: 'rentals' | 'days' | 'kilometres' | 'revenue') => report.data?.models.reduce((s, m) => s + m[key], 0) ?? 0
  return (
    <>
      <div className="filters">
        <Segments<CarClass | null> label="Клас" value={carClass} onChange={setCarClass} options={[[null, 'Всички класове'], ['CITY', CLASS.CITY], ['FAMILY', CLASS.FAMILY], ['LUXURY', CLASS.LUXURY]]} />
        <Segments<Category | null> label="Категория" value={category} onChange={setCategory} options={[[null, 'Всички'], ['SEDAN', 'Седан'], ['SUV', 'Джип'], ['ESTATE', 'Комби']]} />
        <Segments<boolean | null> label="Пушене" value={smoker} onChange={setSmoker} options={[[null, 'Без значение'], [false, 'Непушачи'], [true, 'Пушачи']]} />
        <label className="search"><input type="search" aria-label="Марка или модел" placeholder="Марка или модел" value={model} onChange={(e) => setModel(e.target.value)} /></label>
      </div>
      {report.isError ? <Problem error={report.error} retry={report.refetch} /> : !report.data ? <Loading /> : !report.data.models.length ? <Nothing /> : <>
        <div className="figures"><div><b><Counter value={sum('revenue')} format={eur} /></b><span>приход</span></div><div><b><Counter value={sum('rentals')} /></b><span>приключени наема</span></div><div><b><Counter value={sum('days')} /></b><span>платени дни</span></div><div><b><Counter value={sum('kilometres')} format={km} /></b><span>изминати</span></div></div>
        <RevenueChart days={report.data.days} range={range} />
        <div className="table-wrap"><table><thead><tr><th>Модел</th><th>Клас</th><th>Категория</th><th className="r">Наеми</th><th className="r">Дни</th><th className="r">Километри</th><th className="r">Приход</th></tr></thead>
          <tbody>{report.data.models.map((m) => <tr key={`${m.brand} ${m.model} ${m.carClass} ${m.category}`}><td><b>{m.brand} {m.model}</b></td><td>{CLASS[m.carClass]}</td><td>{CATEGORY[m.category]}</td><td className="r">{m.rentals}</td><td className="r">{m.days}</td><td className="r">{num(m.kilometres)}</td><td className="r"><b>{eur(m.revenue)}</b></td></tr>)}</tbody></table></div>
        <p className="muted">Включени са наемите, приключени в периода. Приходът се отчита в деня на връщане.</p></>}
    </>
  )
}

// Приход по дни, а при дълъг период по седмици.
function RevenueChart({ days, range }: { days: Stats['days']; range: Range }) {
  const start = new Date(`${range.from}T00:00`)
  const total = Math.round((+new Date(`${range.to}T00:00`) - +start) / 86_400_000) + 1
  const step = total > 45 ? 7 : 1
  const byDay = new Map(days.map((d) => [d.day, d]))
  const format = new Intl.DateTimeFormat('bg-BG', { day: 'numeric', month: 'short' })
  const data = Array.from({ length: Math.ceil(total / step) }, (_, i) => {
    let revenue = 0, rentals = 0
    for (let j = 0; j < step; j++) { const d = byDay.get(iso(shift(i * step + j, start))); revenue += d?.revenue ?? 0; rentals += d?.rentals ?? 0 }
    return { label: `${step === 7 ? 'от ' : ''}${format.format(shift(i * step, start))}`, revenue, rentals }
  })
  return (
    <section className="panel"><h2>Приход {step === 7 ? 'по седмици' : 'по дни'}</h2>
      <div className="chart" role="img" aria-label={`Приход ${step === 7 ? 'по седмици' : 'по дни'}. Точните стойности по модели са в таблицата отдолу.`}><ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 8, right: 4, left: 4, bottom: 0 }} barCategoryGap={2}>
          <CartesianGrid vertical={false} stroke="#e3e8ee" />
          <XAxis dataKey="label" tickLine={false} axisLine={{ stroke: '#b8c1cc' }} tick={{ fill: '#566171', fontSize: 13 }} minTickGap={28} />
          <YAxis width={62} tickLine={false} axisLine={false} tick={{ fill: '#566171', fontSize: 13 }} tickFormatter={(v: number) => `${num(v)} €`} />
          <Tooltip cursor={{ fill: '#1746d112' }} content={({ active, payload }) => { const p = payload?.[0]?.payload as (typeof data)[number] | undefined; return active && p ? <div className="tip"><span>{p.label}</span><b>{eur(p.revenue)}</b><span>{plural(p.rentals, 'наем', 'наема')}</span></div> : null }} />
          <Bar dataKey="revenue" fill="#1746d1" radius={[4, 4, 0, 0]} maxBarSize={26} animationDuration={700} />
        </BarChart></ResponsiveContainer></div>
    </section>
  )
}

function History({ range }: { range: Range }) {
  const report = useReport<HistoryRow[]>('rental-history', range)
  if (report.isError) return <Problem error={report.error} retry={report.refetch} />
  if (!report.data) return <Loading />
  if (!report.data.length) return <Nothing />
  return (
    <div className="table-wrap"><table><thead><tr><th>№</th><th>Автомобил</th><th>Клиент</th><th>Отдаден</th><th>Върнат</th><th className="r">Километри</th><th>Състояние</th><th className="r">Цена</th></tr></thead>
      <tbody>{report.data.map((r) => <tr key={r.id}><td><Link to={`/rentals/${r.id}`}>{r.id}</Link></td><td>{r.carName} <Plate small value={r.plate} /></td><td><Link to={`/clients/${r.clientId}`}>{r.clientName}</Link></td><td>{when(r.startAt)}</td><td>{r.actualEnd ? when(r.actualEnd) : '–'} {r.late && <Badge tone="red">Закъснял</Badge>}</td><td className="r">{r.kilometres === null ? '–' : num(r.kilometres)}</td><td><RentalBadge r={{ ...r, overdue: r.status === 'ACTIVE' && +new Date(r.plannedEnd) < Date.now() } as unknown as Rental} /></td><td className="r">{r.totalPrice === null ? '–' : eur(r.totalPrice)}</td></tr>)}</tbody></table></div>
  )
}

function Operators({ range }: { range: Range }) {
  const report = useReport<OperatorRow[]>('operators', range)
  if (report.isError) return <Problem error={report.error} retry={report.refetch} />
  if (!report.data) return <Loading />
  const best = Math.max(1, ...report.data.map((o) => o.revenue))
  return (
    <div className="table-wrap"><table><thead><tr><th>Оператор</th><th className="r">Отдадени</th><th className="r">Приети</th><th className="r">Приход от приетите</th><th className="wide-col"><span className="sr">Сравнение</span></th></tr></thead>
      <tbody>{report.data.map((o) => <tr key={o.id}><td><b>{o.fullName}</b> {!o.active && <Badge tone="grey">Спрян</Badge>}</td><td className="r">{o.issued}</td><td className="r">{o.returned}</td><td className="r">{eur(o.revenue)}</td><td><motion.i className="bar" initial={{ width: 0 }} animate={{ width: `${(o.revenue / best) * 100}%` }} transition={{ duration: 0.6 }} /></td></tr>)}</tbody></table></div>
  )
}

function Ratings({ range }: { range: Range }) {
  const report = useReport<ClientRow[]>('client-ratings', range)
  if (report.isError) return <Problem error={report.error} retry={report.refetch} />
  if (!report.data) return <Loading />
  if (!report.data.length) return <Nothing />
  return (
    <div className="table-wrap"><table><thead><tr><th>Клиент</th><th>Средна оценка</th><th className="r">Наеми</th><th className="r">Закъснения</th><th className="r">Щети</th><th className="r">Платено</th></tr></thead>
      <tbody>{report.data.map((c) => <tr key={c.id}><td><Link to={`/clients/${c.id}`}>{c.fullName}</Link></td><td><Stars value={c.averageScore} /> <b>{c.averageScore.toLocaleString('bg-BG', { minimumFractionDigits: 1, maximumFractionDigits: 2 })}</b></td><td className="r">{c.returned}</td><td className="r">{c.delays}</td><td className="r">{c.damages}</td><td className="r">{eur(c.revenue)}</td></tr>)}</tbody></table></div>
  )
}

function AvailableCars({ range }: { range: Range }) {
  const report = useReport<Available[]>('available-cars', range)
  if (report.isError) return <Problem error={report.error} retry={report.refetch} />
  if (!report.data) return <Loading />
  if (!report.data.length) return <Nothing />
  return (
    <><p className="muted">{plural(report.data.length, 'автомобил е свободен', 'автомобила са свободни')} през целия период.</p>
      <div className="car-grid">{report.data.map((c) => <Link key={c.id} to={`/cars/${c.id}`} className="car-card"><CarArt category={c.category} color={c.color} /><div className="car-title"><h2>{c.brand} {c.model}</h2><Plate small value={c.plate} /></div><p>{CLASS[c.carClass]} · {CATEGORY[c.category]} · {c.seats} места · {c.smoker ? 'пушачи' : 'непушачи'}</p></Link>)}</div></>
  )
}
