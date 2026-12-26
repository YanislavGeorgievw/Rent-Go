import { useQuery } from '@tanstack/react-query'
import { KeyRound, Pencil, Plus } from 'lucide-react'
import { motion } from 'motion/react'
import { useState } from 'react'
import { api } from '../lib/api'
import { useSave } from '../lib/hooks'
import { plural } from '../lib/labels'
import type { Company, User } from '../lib/types'
import { Badge, Button, Confirm, Empty, Field, Loading, Modal, PageHead, Problem } from '../ui/basic'

const useCompanies = () => useQuery({ queryKey: ['companies'], queryFn: () => api<Company[]>('/companies') })
const useOperators = () => useQuery({ queryKey: ['operators'], queryFn: () => api<User[]>('/operators') })

export function Companies() {
  const list = useCompanies()
  const operators = useOperators()
  const [edit, setEdit] = useState<Company | 'new' | null>(null)
  const [stop, setStop] = useState<Company | null>(null)
  const toggle = useSave((c: Company) => api(`/companies/${c.id}/active`, 'PATCH', { active: !c.active }), 'Промяната е записана', () => setStop(null))
  if (list.isPending) return <Loading />
  if (list.isError) return <Problem error={list.error} retry={list.refetch} />
  return (
    <>
      <PageHead title="Фирми" note="Всяка фирма има собствени оператори, автомобили и цени."><Button onClick={() => setEdit('new')}><Plus size={19} />Нова фирма</Button></PageHead>
      {!list.data.length && <Empty title="Още няма фирми" text="Създайте първата, за да добавите оператори към нея." />}
      <div className="company-grid">
        {list.data.map((c, i) => {
          const count = operators.data?.filter((o) => o.companyId === c.id).length ?? 0
          return (
            <motion.article key={c.id} className={`company ${c.active ? '' : 'off'}`} initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: i * 0.05 }}>
              <header><h2>{c.name}</h2>{c.active ? <Badge tone="green">Активна</Badge> : <Badge tone="grey">Спряна</Badge>}</header>
              <dl><dt>ЕИК</dt><dd>{c.registrationNumber}</dd><dt>Адрес</dt><dd>{c.address}</dd><dt>Телефон</dt><dd>{c.phone}</dd><dt>Екип</dt><dd>{plural(count, 'оператор', 'оператори')}</dd></dl>
              <footer className="actions"><Button kind="plain" onClick={() => setEdit(c)}><Pencil size={17} />Редакция</Button>
                <Button kind="ghost" onClick={() => (c.active ? setStop(c) : toggle.mutate(c))}>{c.active ? 'Спри' : 'Активирай'}</Button></footer>
            </motion.article>)
        })}
      </div>
      {edit && <CompanyForm company={edit === 'new' ? null : edit} onClose={() => setEdit(null)} />}
      {stop && <Confirm title={`Спиране на „${stop.name}“`} text="Операторите ѝ веднага губят достъп. Данните се запазват и фирмата може да се активира отново." action="Спри фирмата" busy={toggle.isPending} onConfirm={() => toggle.mutate(stop)} onClose={() => setStop(null)} />}
    </>
  )
}

function CompanyForm({ company, onClose }: { company: Company | null; onClose: () => void }) {
  const [v, setV] = useState({ name: company?.name ?? '', registrationNumber: company?.registrationNumber ?? '', address: company?.address ?? '', phone: company?.phone ?? '' })
  const save = useSave((body: typeof v) => api(company ? `/companies/${company.id}` : '/companies', company ? 'PUT' : 'POST', body), company ? 'Фирмата е обновена' : 'Фирмата е създадена', onClose)
  const input = (key: keyof typeof v, label: string, more = {}) => (
    <Field label={label} error={save.error?.fields[key]}>{(p) => <input {...p} {...more} value={v[key]} onChange={(e) => setV({ ...v, [key]: e.target.value })} />}</Field>)
  return (
    <Modal title={company ? 'Редакция на фирма' : 'Нова фирма'} onClose={onClose}>
      <form noValidate onSubmit={(e) => { e.preventDefault(); save.mutate(v) }}>
        {input('name', 'Име')}{input('registrationNumber', 'ЕИК', { inputMode: 'numeric' })}{input('address', 'Адрес')}{input('phone', 'Телефон', { type: 'tel' })}
        <footer className="actions"><Button kind="plain" onClick={onClose}>Отказ</Button><Button type="submit" busy={save.isPending}>Запиши</Button></footer>
      </form>
    </Modal>
  )
}

export function Operators() {
  const list = useOperators()
  const [edit, setEdit] = useState<User | 'new' | null>(null)
  const [reset, setReset] = useState<User | null>(null)
  const [stop, setStop] = useState<User | null>(null)
  const toggle = useSave((u: User) => api(`/operators/${u.id}/active`, 'PATCH', { active: !u.active }), 'Промяната е записана', () => setStop(null))
  if (list.isPending) return <Loading />
  if (list.isError) return <Problem error={list.error} retry={list.refetch} />
  return (
    <>
      <PageHead title="Оператори" note="Операторът вижда само данните на своята фирма."><Button onClick={() => setEdit('new')}><Plus size={19} />Нов оператор</Button></PageHead>
      {!list.data.length ? <Empty title="Още няма оператори" text="Създайте фирма и добавете първия ѝ оператор." /> : (
        <div className="table-wrap"><table>
          <thead><tr><th>Име</th><th>Потребител</th><th>Фирма</th><th>Състояние</th><th><span className="sr">Действия</span></th></tr></thead>
          <tbody>{list.data.map((u) => (
            <tr key={u.id}><td><b>{u.fullName}</b></td><td>{u.username}</td><td>{u.companyName}</td><td>{u.active ? <Badge tone="green">Активен</Badge> : <Badge tone="grey">Спрян</Badge>}</td>
              <td className="row-actions"><button type="button" className="icon-btn" title="Редакция" aria-label={`Редакция на ${u.fullName}`} onClick={() => setEdit(u)}><Pencil size={18} /></button>
                <button type="button" className="icon-btn" title="Нова парола" aria-label={`Нова парола за ${u.fullName}`} onClick={() => setReset(u)}><KeyRound size={18} /></button>
                <Button kind="ghost" onClick={() => (u.active ? setStop(u) : toggle.mutate(u))}>{u.active ? 'Спри' : 'Активирай'}</Button></td></tr>))}</tbody>
        </table></div>)}
      {edit && <OperatorForm user={edit === 'new' ? null : edit} onClose={() => setEdit(null)} />}
      {reset && <PasswordForm user={reset} onClose={() => setReset(null)} />}
      {stop && <Confirm title={`Спиране на ${stop.fullName}`} text="Операторът веднага губи достъп до системата." action="Спри достъпа" busy={toggle.isPending} onConfirm={() => toggle.mutate(stop)} onClose={() => setStop(null)} />}
    </>
  )
}

function OperatorForm({ user, onClose }: { user: User | null; onClose: () => void }) {
  const companies = useCompanies()
  const [v, setV] = useState({ username: user?.username ?? '', fullName: user?.fullName ?? '', companyId: user?.companyId ?? 0, password: '' })
  const save = useSave(() => api(user ? `/operators/${user.id}` : '/operators', user ? 'PUT' : 'POST', { ...v, companyId: v.companyId || null }), user ? 'Операторът е обновен' : 'Операторът е създаден', onClose)
  const errors = save.error?.fields ?? {}
  return (
    <Modal title={user ? 'Редакция на оператор' : 'Нов оператор'} onClose={onClose}>
      <form noValidate onSubmit={(e) => { e.preventDefault(); save.mutate(undefined) }}>
        <Field label="Име и фамилия" error={errors.fullName}>{(p) => <input {...p} value={v.fullName} onChange={(e) => setV({ ...v, fullName: e.target.value })} />}</Field>
        <Field label="Фирма" error={errors.companyId}>{(p) => <select {...p} value={v.companyId} onChange={(e) => setV({ ...v, companyId: +e.target.value })}><option value={0}>Изберете…</option>{companies.data?.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select>}</Field>
        <Field label="Потребителско име" error={errors.username}>{(p) => <input {...p} autoComplete="off" value={v.username} onChange={(e) => setV({ ...v, username: e.target.value })} />}</Field>
        {!user && <Field label="Първа парола" error={errors.password} hint="Поне 8 знака">{(p) => <input {...p} type="password" autoComplete="new-password" value={v.password} onChange={(e) => setV({ ...v, password: e.target.value })} />}</Field>}
        <footer className="actions"><Button kind="plain" onClick={onClose}>Отказ</Button><Button type="submit" busy={save.isPending}>Запиши</Button></footer>
      </form>
    </Modal>
  )
}

function PasswordForm({ user, onClose }: { user: User; onClose: () => void }) {
  const [password, setPassword] = useState('')
  const save = useSave(() => api(`/operators/${user.id}/password`, 'PUT', { password }), 'Паролата е сменена', onClose)
  return (
    <Modal title={`Нова парола за ${user.fullName}`} onClose={onClose}>
      <form noValidate onSubmit={(e) => { e.preventDefault(); save.mutate(undefined) }}>
        <Field label="Нова парола" error={save.error?.fields.password} hint="Поне 8 знака">{(p) => <input {...p} type="password" autoComplete="new-password" value={password} onChange={(e) => setPassword(e.target.value)} />}</Field>
        <footer className="actions"><Button kind="plain" onClick={onClose}>Отказ</Button><Button type="submit" busy={save.isPending}>Смени паролата</Button></footer>
      </form>
    </Modal>
  )
}
