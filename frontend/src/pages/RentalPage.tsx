import { useQuery } from '@tanstack/react-query'
import { Phone, Printer, Undo2 } from 'lucide-react'
import { Link, useParams } from 'react-router'
import { api } from '../lib/api'
import { date, eur, km, plural, when } from '../lib/labels'
import type { Protocol, RentalDetails } from '../lib/types'
import { Loading, PageHead, Plate, Problem } from '../ui/basic'
import { CarArt } from '../ui/CarArt'
import { DamagePhotos } from '../ui/DamagePhotos'
import { FuelGauge } from '../ui/FuelGauge'
import { Journey, RentalBadge, Stars } from '../ui/shared'

export function RentalPage() {
  const { id } = useParams()
  const rental = useQuery({ queryKey: ['rentals', Number(id)], queryFn: () => api<RentalDetails>(`/rentals/${id}`) })
  if (rental.isPending) return <Loading />
  if (rental.isError) return <Problem error={rental.error} retry={rental.refetch} />
  const d = rental.data
  const r = d.summary
  const kilometres = d.endKm === null ? 0 : d.endKm - d.startKm
  return (
    <>
      <PageHead title={`Наем №${r.id}`} note={<RentalBadge r={r} />}>{r.status === 'ACTIVE' && <Link className="btn primary" to={`/rentals/${r.id}/return`}><Undo2 size={19} />Върни автомобила</Link>}</PageHead>
      <section className="panel trip">
        <CarArt category={r.category} color={r.color} className={r.status === 'ACTIVE' ? 'driving' : ''} />
        <Journey r={r} />
      </section>
      <div className="two">
        <div className="stack">{d.protocols.map((p) => <ProtocolCard key={p.type} p={p} rentalId={r.id} />)}<DamagePhotos rentalId={r.id} readOnly /></div>
        <div className="stack">
          <section className="panel"><h2>Участници</h2>
            <dl><dt>Автомобил</dt><dd><Link to={`/cars/${r.carId}`}>{r.carName}</Link> <Plate small value={r.plate} /></dd><dt>Клиент</dt><dd><Link to={`/clients/${r.clientId}`}>{r.clientName}</Link></dd><dt>Телефон</dt><dd><a href={`tel:${r.clientPhone.replace(/[^\d+]/g, '')}`}><Phone size={14} /> {r.clientPhone}</a></dd><dt>Отдал</dt><dd>{r.issuedBy}, {when(r.startAt)}</dd>{d.returnedBy && <><dt>Приел</dt><dd>{d.returnedBy}, {when(r.actualEnd!)}</dd></>}</dl></section>
          <section className="panel bill"><h2>{r.totalPrice === null ? 'Цени по договор' : 'Сметка'}</h2>
            {r.totalPrice === null ? <div className="receipt"><div><span>На ден</span><b>{eur(d.dayRate)}</b></div><div><span>На километър</span><b>{eur(d.kmRate)}</b></div></div> : <>
              <div className="receipt"><div><span>{plural(d.days!, 'ден', 'дни')} × {eur(d.dayRate)}</span><b>{eur(d.days! * d.dayRate)}</b></div><div><span>{km(kilometres)} × {eur(d.kmRate)}</span><b>{eur(kilometres * d.kmRate)}</b></div><div><span>Щети</span><b>{eur(d.damagesTotal!)}</b></div></div>
              <div className="total"><span>Общо</span><strong>{eur(r.totalPrice)}</strong></div></>}</section>
          {d.score !== null && <section className="panel"><h2>Оценка на клиента</h2><Stars value={d.score} />{d.comment && <p>„{d.comment}“</p>}</section>}
        </div>
      </div>
    </>
  )
}

function ProtocolCard({ p, rentalId }: { p: Protocol; rentalId: number }) {
  return (
    <section className="panel protocol">
      <div className="panel-head"><h2>Протокол при {p.type === 'ISSUE' ? 'отдаване' : 'връщане'}</h2><Link className="btn plain" to={`/rentals/${rentalId}/print/${p.type}`} target="_blank"><Printer size={18} />Печат</Link></div>
      <div className="protocol-body"><FuelGauge value={p.fuelLevel} /><dl><dt>Пробег</dt><dd>{km(p.mileage)}</dd><dt>Съставил</dt><dd>{p.createdBy}</dd><dt>Дата</dt><dd>{date(p.createdAt)}</dd>{p.notes && <><dt>Бележки</dt><dd>{p.notes}</dd></>}</dl></div>
      {p.damages.length ? <ul className="plain-list">{p.damages.map((x, i) => <li key={i}><b>{x.part}</b><span>{x.description}</span>{p.type === 'RETURN' && <strong>{eur(x.cost)}</strong>}</li>)}</ul> : <p className="muted">Няма отбелязани щети.</p>}
    </section>
  )
}
