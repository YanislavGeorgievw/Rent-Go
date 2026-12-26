import { ShieldAlert, ShieldCheck } from 'lucide-react'
import { motion } from 'motion/react'
import { useRisk } from '../lib/hooks'
import { plural } from '../lib/labels'
import { Stars } from './shared'

// Оценка на риска за клиента. Показва прогнозата само когато има достатъчно история.
export function RiskCard({ clientId, compact }: { clientId: number; compact?: boolean }) {
  const risk = useRisk(clientId)
  const r = risk.data
  if (!r || (compact && !r.risky)) return null
  const percent = r.probability === null ? null : Math.round(r.probability * 100)
  return (
    <motion.section className={`panel risk ${r.risky ? 'risky' : ''}`} role={compact ? 'alert' : undefined} initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }}>
      <div className="risk-head">{r.risky ? <ShieldAlert size={34} /> : <ShieldCheck size={34} />}<div><h2>{r.risky ? 'Рисков клиент' : 'Няма признаци за риск'}</h2>
        <p>{r.finishedRentals ? <>{plural(r.finishedRentals, 'приключен наем', 'приключени наема')} <Stars value={r.averageRating} /></> : 'Още няма приключени наеми.'}</p></div></div>
      {percent !== null ? <div className="forecast"><div><span>Вероятност следващият наем да завърши със закъснение или щета</span><b>{percent}%</b></div><div className="meter"><motion.i initial={{ width: 0 }} animate={{ width: `${percent}%` }} transition={{ duration: 0.8 }} /></div></div>
        : <p className="muted">Няма достатъчно данни за прогноза. Нужни са поне 3 приключени наема.</p>}
      {r.reasons.length > 0 && <ul>{r.reasons.map((x) => <li key={x}>{x}</li>)}</ul>}
      {(r.risky || percent !== null) && <small className="muted">Това е ориентировъчна оценка. Решението е на оператора.</small>}
    </motion.section>
  )
}
