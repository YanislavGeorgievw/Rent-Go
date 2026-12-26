import type { Category } from '../lib/types'

const SHAPES: Record<Category, { body: string; glass: string[]; y: number; r: number }> = {
  SEDAN: {
    body: 'M12 64C9 51 16 46 34 43L62 40C78 26 92 20 118 20C146 20 160 28 176 40L206 43C224 45 231 51 229 64Z',
    glass: ['M72 40C84 30 96 26 114 26V40Z', 'M120 26C140 26 152 31 164 40H120Z'], y: 65, r: 14,
  },
  SUV: {
    body: 'M12 63C9 46 14 42 32 39L58 36C68 18 78 12 100 12H168C184 12 194 21 202 37L220 40C231 43 231 52 229 63Z',
    glass: ['M70 36C77 22 84 18 100 18H116V36Z', 'M122 18H166C178 18 184 25 190 36H122Z'], y: 64, r: 16,
  },
  ESTATE: {
    body: 'M12 64C9 51 16 46 34 43L62 40C78 25 90 19 114 19H186C204 19 212 28 218 42C229 45 231 52 229 64Z',
    glass: ['M72 40C84 29 94 25 112 25V40Z', 'M118 25H158V40H118Z', 'M164 25H184C196 25 202 31 206 40H164Z'], y: 65, r: 14,
  },
}

const Wheel = ({ x, y, r }: { x: number; y: number; r: number }) => (
  <g transform={`translate(${x} ${y})`}>
    <circle r={r} fill="#171b22" />
    <g className="wheel">
      <circle r={r * 0.62} fill="#c9d0d9" />
      {[0, 72, 144, 216, 288].map((a) => <rect key={a} x={-1.3} y={-r * 0.6} width={2.6} height={r * 0.6} fill="#525c6a" transform={`rotate(${a})`} />)}
      <circle r={r * 0.16} fill="#171b22" />
    </g>
  </g>
)

// Рисунка на автомобил според категорията и цвета, с лице надясно.
export function CarArt({ category, color, lights = false, className = '' }:
  { category: Category; color: string; lights?: boolean; className?: string }) {
  const s = SHAPES[category]
  return (
    <svg viewBox="0 0 240 84" className={`car-art ${lights ? 'lit' : ''} ${className}`} aria-hidden>
      <ellipse cx="120" cy="79" rx="108" ry="4" fill="#0b0e13" opacity=".16" />
      <g transform="matrix(-1 0 0 1 240 0)">
        <g className="car-body">
          <path d={s.body} fill={color} stroke="#0b0e13" strokeOpacity=".28" />
          <path d={s.body} fill="#000" opacity=".16" style={{ clipPath: 'inset(68% 0 0 0)' }} />
          <path d="M30 47C90 43 160 43 218 48" stroke="#fff" strokeOpacity=".45" strokeWidth="1.6" fill="none" />
          {s.glass.map((g) => <path key={g} d={g} fill="#1d2632" />)}
          <path d="M117 40V63" stroke="#0b0e13" strokeOpacity=".3" />
          <rect x="124" y="46" width="11" height="2.4" rx="1.2" fill="#0b0e13" opacity=".4" />
          <path className="headlight" d="M14 51q7-6 17-6l-3 8q-8 3-14 2Z" fill="#fff4c7" />
          <path d="M228 50q-5-3-11-3l1 8 11 1Z" fill="#e0352b" />
          <Wheel x={56} y={s.y} r={s.r} /><Wheel x={184} y={s.y} r={s.r} />
        </g>
      </g>
    </svg>
  )
}

export const TopCar = ({ color = '#ffc400' }: { color?: string }) => (
  <svg viewBox="0 0 24 44" width="18" height="33" aria-hidden>
    <rect x="1" y="8" width="3" height="8" rx="1.5" fill="#000" /><rect x="20" y="8" width="3" height="8" rx="1.5" fill="#000" />
    <rect x="1" y="29" width="3" height="8" rx="1.5" fill="#000" /><rect x="20" y="29" width="3" height="8" rx="1.5" fill="#000" />
    <path d="M3 12Q3 2 12 2t9 10v24q0 6-9 6t-9-6Z" fill={color} />
    <path d="M5 16q7-4 14 0l-1.500 5h-11ZM6.500 34h11l1 3q-6.500 2-13 0Z" fill="#1d2632" />
    <path d="M5 6l3-2M19 6l-3-2" stroke="#fff" strokeWidth="2" strokeLinecap="round" />
  </svg>
)
