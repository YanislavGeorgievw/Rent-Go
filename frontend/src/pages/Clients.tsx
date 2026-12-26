import { useQuery } from '@tanstack/react-query'
import { Pencil, Search, UserPlus } from 'lucide-react'
import { motion } from 'motion/react'
import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { api } from '../lib/api'
import { useClients, useDebounced, useRentals, useSave } from '../lib/hooks'
import { date, eur, plural, when } from '../lib/labels'
import type { Client } from '../lib/types'
import { Badge, Button, Counter, Empty, Field, Loading, Modal, PageHead, Plate, Problem } from '../ui/basic'
import { RiskCard } from '../ui/Risk'
import { RentalBadge } from '../ui/shared'

export function Clients() {
  const [text, setText] = useState('')
  const [adding, setAdding] = useState(false)
  const clients = useClients(useDebounced(text))
  const go = useNavigate()
  if (clients.isPending) return <Loading />
  if (clients.isError) return <Problem error={clients.error} retry={clients.refetch} />
  return (
    <>
      <PageHead title="Клиенти"><Button onClick={() => setAdding(true)}><UserPlus size={19} />Нов клиент</Button></PageHead>
      <div className="filters"><label className="search wide"><Search size={18} /><input type="search" placeholder="Име, телефон или номер на книжка" value={text} onChange={(e) => setText(e.target.value)} /></label></div>
      {!clients.data.length ? <Empty title={text ? 'Няма такъв клиент' : 'Още няма клиенти'} text={text ? 'Проверете изписването или регистрирайте нов.' : 'Регистрирайте първия клиент.'} /> : (
        <div className="client-grid">{clients.data.map((c, i) => (
          <motion.div key={c.id} layout initial={{ opacity: 0, y: 14 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: Math.min(i, 10) * 0.03 }}>
            <Link to={`/clients/${c.id}`} className={`client-card ${c.active ? '' : 'off'}`}><span className="avatar">{c.fullName[0]}</span><span><b>{c.fullName}</b><small>{c.phone}</small><small>Книжка {c.licenceNumber}</small></span>{!c.active && <Badge tone="grey">Спрян</Badge>}</Link>
          </motion.div>))}</div>)}
      {adding && <ClientForm client={null} onClose={() => setAdding(false)} onSaved={(c) => go(`/clients/${c.id}`)} />}
    </>
  )
}

export function ClientForm({ client, onClose, onSaved }: { client: Client | null; onClose: () => void; onSaved?: (client: Client) => void }) {
  const [v, setV] = useState({ fullName: client?.fullName ?? '', licenceNumber: client?.licenceNumber ?? '', phone: client?.phone ?? '', email: client?.email ?? '' })
  const save = useSave(() => api<Client>(client ? `/clients/${client.id}` : '/clients', client ? 'PUT' : 'POST', v), client ? 'Клиентът е обновен' : 'Клиентът е регистриран', (c) => { onClose(); onSaved?.(c) })
  const input = (key: keyof typeof v, label: string, more = {}) => <Field label={label} error={save.error?.fields[key]}>{(p) => <input {...p} {...more} value={v[key]} onChange={(e) => setV({ ...v, [key]: e.target.value })} />}</Field>
  return (
    <Modal title={client ? 'Редакция на клиент' : 'Нов клиент'} onClose={onClose}>
      <form noValidate onSubmit={(e) => { e.preventDefault(); save.mutate(undefined) }}>
        {input('fullName', 'Име и фамилия')}{input('licenceNumber', 'Номер на шофьорска книжка')}{input('phone', 'Телефон', { type: 'tel' })}{input('email', 'Имейл (по желание)', { type: 'email' })}
        <footer className="actions"><Button kind="plain" onClick={onClose}>Отказ</Button><Button type="submit" busy={save.isPending}>Запиши</Button></footer>
      </form>
    </Modal>
  )
}

export function ClientPage() {
  const id = Number(useParams().id)
  const client = useQuery({ queryKey: ['clients', id], queryFn: () => api<Client>(`/clients/${id}`) })
  const rentals = useRentals()
  const [edit, setEdit] = useState(false)
  const toggle = useSave((active: boolean) => api(`/clients/${id}/active`, 'PATCH', { active }), 'Промяната е записана')
  if (client.isPending || rentals.isPending) return <Loading />
  if (client.isError) return <Problem error={client.error} retry={client.refetch} />
  const c = client.data
  const mine = rentals.data?.filter((r) => r.clientId === id) ?? []
  const done = mine.filter((r) => r.status === 'RETURNED')
  return (
    <>
      <PageHead title={c.fullName} note={`Клиент от ${date(c.createdAt)}`}>
        <Button kind="ghost" onClick={() => toggle.mutate(!c.active)}>{c.active ? 'Спри клиента' : 'Активирай'}</Button><Button kind="plain" onClick={() => setEdit(true)}><Pencil size={18} />Редакция</Button></PageHead>
      <section className="signs">
        <div className="sign dark"><b><Counter value={mine.length} /></b><span>{mine.length === 1 ? 'наем' : 'наема'}</span></div>
        <div className={`sign ${done.some((r) => r.late) ? 'red' : 'calm'}`}><b><Counter value={done.filter((r) => r.late).length} /></b><span>закъснения</span></div>
        <div className={`sign ${done.some((r) => r.returnStatus === 'PROBLEMS') ? 'red' : 'calm'}`}><b><Counter value={done.filter((r) => r.returnStatus === 'PROBLEMS').length} /></b><span>щети</span></div>
        <div className="sign blue"><b><Counter value={done.reduce((s, r) => s + (r.totalPrice ?? 0), 0)} format={(v) => eur(v)} /></b><span>общо платено</span></div>
      </section>
      <div className="two even"><RiskCard clientId={id} /><section className="panel"><h2>Данни</h2><dl><dt>Телефон</dt><dd>{c.phone}</dd><dt>Имейл</dt><dd>{c.email ?? 'Няма'}</dd><dt>Книжка</dt><dd>{c.licenceNumber}</dd><dt>Състояние</dt><dd>{c.active ? 'Активен' : 'Спрян'}</dd></dl></section></div>
      <section className="panel"><h2>История</h2>{!mine.length ? <p className="muted">Клиентът още не е наемал автомобил.</p> : <div className="table-wrap"><table><caption className="sr">{plural(mine.length, 'наем', 'наема')}</caption><thead><tr><th>Автомобил</th><th>От</th><th>Срок</th><th>Състояние</th><th className="r">Цена</th></tr></thead>
        <tbody>{mine.map((r) => <tr key={r.id}><td><Link to={`/rentals/${r.id}`}>{r.carName}</Link> <Plate small value={r.plate} /></td><td>{when(r.startAt)}</td><td>{when(r.plannedEnd)}</td><td><RentalBadge r={r} /></td><td className="r">{r.totalPrice === null ? '–' : eur(r.totalPrice)}</td></tr>)}</tbody></table></div>}</section>
      {edit && <ClientForm client={c} onClose={() => setEdit(false)} />}
    </>
  )
}
