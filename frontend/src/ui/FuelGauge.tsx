import { motion } from 'motion/react'

const point = (v: number, r: number) => {
  const a = Math.PI * (1 - v / 100)
  return [60 + r * Math.cos(a), 62 - r * Math.sin(a)]
}

// Горивомер. Стрелката следва плъзгача под нея.
export function FuelGauge({ value, onChange }: { value: number; onChange?: (value: number) => void }) {
  return (
    <div className="gauge">
      <svg viewBox="0 0 120 74" aria-hidden>
        <path d="M12 62a48 48 0 0 1 96 0" fill="none" stroke="var(--line)" strokeWidth="9" strokeLinecap="round" />
        <motion.path d="M12 62a48 48 0 0 1 96 0" fill="none" stroke={value <= 25 ? 'var(--red)' : 'var(--blue)'} strokeWidth="9" strokeLinecap="round"
          initial={false} animate={{ pathLength: Math.max(0.01, value / 100) }} transition={{ type: 'spring', stiffness: 160, damping: 20 }} />
        {[0, 25, 50, 75, 100].map((v) => { const [x1, y1] = point(v, 38); const [x2, y2] = point(v, 33); return <line key={v} x1={x1} y1={y1} x2={x2} y2={y2} stroke="var(--muted)" strokeWidth="1.500" /> })}
        <motion.g initial={false} animate={{ rotate: value * 1.8 - 90 }} style={{ transformOrigin: '60px 62px', transformBox: 'view-box' }} transition={{ type: 'spring', stiffness: 120, damping: 12 }}>
          <path d="M58.500 62 60 28l1.500 34Z" fill="var(--ink)" />
        </motion.g>
        <circle cx="60" cy="62" r="5" fill="var(--ink)" />
        <text x="12" y="74" textAnchor="middle">E</text><text x="108" y="74" textAnchor="middle">F</text>
      </svg>
      <strong>{value}%</strong>
      {onChange && <input type="range" min={0} max={100} step={5} value={value} aria-label="Ниво на горивото в проценти" onChange={(e) => onChange(+e.target.value)} />}
    </div>
  )
}
