import { Trash2 } from 'lucide-react'
import { AnimatePresence, motion } from 'motion/react'
import { eur } from '../lib/labels'

export interface DamageDraft { key: number; part: string; description: string; cost: string }
let nextKey = 1
export const newDamage = (part: string, description = ''): DamageDraft => ({ key: nextKey++, part, description, cost: '' })
export const toDamages = (list: DamageDraft[]) =>
  list.map((d) => ({ part: d.part, description: d.description, cost: Number(d.cost.replace(',', '.') || 0) }))

// Частите на автомобила, гледан отгоре, с предница наляво.
const PARTS: [string, string][] = [
  ['Предна броня', 'M20 40Q8 75 20 110L32 106Q24 75 32 44Z'],
  ['Преден капак', 'M35 45Q28 75 35 105L88 100Q80 75 88 50Z'],
  ['Предно стъкло', 'M91 50Q83 75 91 100L110 94Q104 75 110 56Z'],
  ['Покрив', 'M113 56Q108 75 113 94H190Q194 75 190 56Z'],
  ['Задно стъкло', 'M193 56Q197 75 193 94L212 100Q218 75 212 50Z'],
  ['Багажник', 'M215 50Q221 75 215 100L252 104Q258 75 252 46Z'],
  ['Задна броня', 'M255 45Q261 75 255 105L267 108Q276 75 267 42Z'],
  ['Преден десен калник', 'M34 41 38 28Q62 20 96 24L92 46Z'], ['Предна дясна врата', 'M99 24H150V52H110L95 46Z'],
  ['Задна дясна врата', 'M153 24H204L209 46 192 52H153Z'], ['Заден десен калник', 'M207 24Q240 21 262 30L254 42 212 46Z'],
  ['Преден ляв калник', 'M34 109 38 122Q62 130 96 126L92 104Z'], ['Предна лява врата', 'M99 126H150V98H110L95 104Z'],
  ['Задна лява врата', 'M153 126H204L209 104 192 98H153Z'], ['Заден ляв калник', 'M207 126Q240 129 262 120L254 108 212 104Z'],
]
const EXTRA = ['Салон', 'Гума или джанта', 'Фар', 'Огледало', 'Двигател', 'Друго']

export function DamagePicker({ value, onChange, withCost, errors = {} }:
  { value: DamageDraft[]; onChange: (value: DamageDraft[]) => void; withCost: boolean; errors?: Record<string, string> }) {
  const add = (part: string) => onChange([...value, newDamage(part)])
  const edit = (key: number, change: Partial<DamageDraft>) => onChange(value.map((d) => (d.key === key ? { ...d, ...change } : d)))
  const marked = new Set(value.map((d) => d.part))
  return (
    <div className="damage-picker">
      <div className="damage-map">
        <p>Докоснете частта с щета</p>
        <svg viewBox="0 14 284 122">
          {PARTS.map(([name, d]) => (
            <path key={name} d={d} role="button" tabIndex={0} aria-label={name} className={marked.has(name) ? 'hit' : ''}
              onClick={() => add(name)} onKeyDown={(e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); add(name) } }}><title>{name}</title></path>
          ))}
        </svg>
        <div className="chips">{EXTRA.map((p) => <button key={p} type="button" className={marked.has(p) ? 'on' : ''} onClick={() => add(p)}>{p}</button>)}</div>
      </div>
      <ul className="damage-list">
        <AnimatePresence initial={false}>
          {value.map((d, i) => (
            <motion.li key={d.key} layout initial={{ opacity: 0, x: 30 }} animate={{ opacity: 1, x: 0 }} exit={{ opacity: 0, x: 30 }}>
              <strong>{d.part}</strong>
              <input value={d.description} placeholder="Например: драскотина 10 см" aria-label={`Описание: ${d.part}`} maxLength={300}
                aria-invalid={!!errors[`protocol.damages[${i}].description`]} onChange={(e) => edit(d.key, { description: e.target.value })} />
              {withCost && <input className="cost" inputMode="decimal" value={d.cost} placeholder="0,00 €" aria-label={`Стойност: ${d.part}`}
                onChange={(e) => edit(d.key, { cost: e.target.value.replace(/[^\d.,]/g, '') })} />}
              <button type="button" className="icon-btn" aria-label={`Премахни: ${d.part}`} onClick={() => onChange(value.filter((x) => x.key !== d.key))}><Trash2 size={18} /></button>
            </motion.li>
          ))}
        </AnimatePresence>
        {!value.length && <li className="none">Няма отбелязани щети</li>}
        {withCost && value.length > 0 && <li className="sum">Общо щети: <b>{eur(toDamages(value).reduce((s, d) => s + (d.cost || 0), 0))}</b></li>}
      </ul>
    </div>
  )
}
