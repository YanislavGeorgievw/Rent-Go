import { useQuery } from '@tanstack/react-query'
import { Printer } from 'lucide-react'
import { useParams } from 'react-router'
import { api } from '../lib/api'
import { date, eur, km, when } from '../lib/labels'
import type { RentalDetails } from '../lib/types'
import { Button, Empty, Loading, Problem } from '../ui/basic'

export function PrintProtocol() {
  const { id, type } = useParams()
  const rental = useQuery({ queryKey: ['rentals', Number(id)], queryFn: () => api<RentalDetails>(`/rentals/${id}`) })
  if (rental.isPending) return <Loading />
  if (rental.isError) return <Problem error={rental.error} />
  const d = rental.data
  const p = d.protocols.find((x) => x.type === type)
  if (!p) return <Empty title="Няма такъв протокол" text="Протокол при връщане се съставя само при проблем." />
  const back = p.type === 'RETURN'
  return (
    <div className="paper">
      <Button className="no-print" onClick={() => window.print()}><Printer size={18} />Печат или PDF</Button>
      <header><b>{d.companyName}</b><span>{date(p.createdAt)}</span></header>
      <h1>Опис протокол при {back ? 'връщане' : 'отдаване'}</h1>
      <p>към наем №{d.summary.id}</p>
      <table><tbody>
        <tr><th>Автомобил</th><td>{d.summary.carName}, рег. № {d.summary.plate}</td></tr>
        <tr><th>Наемател</th><td>{d.summary.clientName}, книжка № {d.licenceNumber}</td></tr>
        <tr><th>Период</th><td>от {when(d.summary.startAt)} до {when(d.summary.plannedEnd)}</td></tr>
        <tr><th>Километраж</th><td>{km(p.mileage)}</td></tr><tr><th>Гориво</th><td>{p.fuelLevel}%</td></tr>
        <tr><th>Бележки</th><td>{p.notes || 'Няма'}</td></tr>
      </tbody></table>
      <h2>Щети и забележки</h2>
      {p.damages.length ? <table><thead><tr><th>Част</th><th>Описание</th>{back && <th>Стойност</th>}</tr></thead><tbody>{p.damages.map((x, i) => <tr key={i}><td>{x.part}</td><td>{x.description}</td>{back && <td>{eur(x.cost)}</td>}</tr>)}</tbody></table> : <p>Автомобилът няма видими щети.</p>}
      {back && d.summary.totalPrice !== null && <p className="paper-total">Дължима сума: <b>{eur(d.summary.totalPrice)}</b></p>}
      <footer><div>За фирмата:<i />{p.createdBy}</div><div>Наемател:<i />{d.summary.clientName}</div></footer>
    </div>
  )
}
