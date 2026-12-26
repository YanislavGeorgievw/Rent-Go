import { LoaderCircle, X } from 'lucide-react'
import { animate, motion, useReducedMotion } from 'motion/react'
import { useEffect, useId, useRef, useState, type ComponentProps, type ReactNode } from 'react'

export function Button({ kind = 'primary', busy, children, className = '', ...rest }:
  { kind?: 'primary' | 'plain' | 'ghost' | 'danger'; busy?: boolean } & ComponentProps<'button'>) {
  return (
    <button type="button" {...rest} className={`btn ${kind} ${className}`} disabled={rest.disabled || busy}>
      {busy && <LoaderCircle size={18} className="spin" />}{children}
    </button>
  )
}

export function Field({ label, error, hint, children }:
  { label: string; error?: string; hint?: string; children: (props: { id: string; 'aria-invalid'?: true; 'aria-describedby'?: string }) => ReactNode }) {
  const id = useId()
  const note = error ?? hint
  return (
    <div className={`field ${error ? 'invalid' : ''}`}>
      <label htmlFor={id}>{label}</label>
      {children({ id, 'aria-invalid': error ? true : undefined, 'aria-describedby': note ? `${id}-n` : undefined })}
      {note && <small id={`${id}-n`}>{note}</small>}
    </div>
  )
}

// Избор между няколко кратки възможности с плъзгащ се фон.
export function Segments<T extends string | number | boolean | null>({ value, options, onChange, label }:
  { value: T; options: [T, ReactNode][]; onChange: (value: T) => void; label: string }) {
  const id = useId()
  return (
    <div className="segments" role="group" aria-label={label}>
      {options.map(([v, text]) => (
        <button key={String(v)} type="button" aria-pressed={v === value} onClick={() => onChange(v)}>
          {v === value && <motion.span layoutId={id} className="segment-bg" transition={{ type: 'spring', stiffness: 500, damping: 38 }} />}
          <span>{text}</span>
        </button>
      ))}
    </div>
  )
}

// Прозорец върху страницата. Използва вградения dialog за фокус и клавиша Esc.
export function Modal({ title, onClose, children, wide }:
  { title: string; onClose: () => void; children: ReactNode; wide?: boolean }) {
  const ref = useRef<HTMLDialogElement>(null)
  useEffect(() => {
    const dialog = ref.current
    dialog?.showModal()
    dialog?.querySelector<HTMLElement>('input, select, textarea')?.focus()
    return () => dialog?.close()
  }, [])
  return (
    <dialog ref={ref} className={`modal ${wide ? 'wide' : ''}`} aria-label={title}
      onCancel={(e) => { e.preventDefault(); onClose() }}
      onMouseDown={(e) => { if (e.target === ref.current) onClose() }}>
      <motion.div className="modal-body" initial={{ y: 40, opacity: 0 }} animate={{ y: 0, opacity: 1 }}
        transition={{ type: 'spring', stiffness: 380, damping: 32 }}>
        <header><h2>{title}</h2><button type="button" className="icon-btn" aria-label="Затвори" onClick={onClose}><X /></button></header>
        {children}
      </motion.div>
    </dialog>
  )
}

export function Confirm({ title, text, action, onConfirm, onClose, busy }:
  { title: string; text: string; action: string; onConfirm: () => void; onClose: () => void; busy?: boolean }) {
  return (
    <Modal title={title} onClose={onClose}>
      <p>{text}</p>
      <footer className="actions"><Button kind="plain" onClick={onClose}>Отказ</Button><Button kind="danger" busy={busy} onClick={onConfirm}>{action}</Button></footer>
    </Modal>
  )
}

// Число, което се превърта до стойността си като километраж.
export function Counter({ value, format = (v) => String(Math.round(v)) }: { value: number; format?: (v: number) => string }) {
  const still = useReducedMotion()
  const last = useRef(0)
  const [shown, setShown] = useState(still ? value : 0)
  useEffect(() => {
    if (still) { setShown(value); return }
    const run = animate(last.current, value, { duration: 0.7, ease: [0.2, 0.8, 0.2, 1], onUpdate: (v) => { last.current = v; setShown(v) } })
    return () => run.stop()
  }, [value, still])
  return <span className="counter">{format(shown)}</span>
}

export const Plate = ({ value, small }: { value: string; small?: boolean }) => (
  <span className={`plate ${small ? 'small' : ''}`}><i aria-hidden>BG</i>{value.replace(/^([A-ZА-Я]{1,2})(\d{4})([A-ZА-Я]{1,2})$/, '$1 $2 $3')}</span>
)

export const Badge = ({ tone, children }: { tone: 'green' | 'blue' | 'red' | 'yellow' | 'grey'; children: ReactNode }) =>
  <span className={`badge ${tone}`}>{children}</span>

export function Empty({ title, text, children }: { title: string; text: string; children?: ReactNode }) {
  return (
    <div className="empty">
      <svg viewBox="0 0 200 60" aria-hidden><path d="M0 50h200" stroke="currentColor" strokeWidth="2" /><path d="M8 50h30m20 0h30m20 0h30m20 0h30" stroke="var(--yellow)" strokeWidth="4" /><path d="M88 46 100 14l12 32Z" fill="#ff7a1a" /><path d="M94 32h12M91 40h18" stroke="#fff" strokeWidth="4" /><rect x="82" y="45" width="36" height="5" rx="2" fill="#ff7a1a" /></svg>
      <h3>{title}</h3><p>{text}</p>{children}
    </div>
  )
}

export const Loading = () => <div className="loading" role="status" aria-label="Зареждане"><i /><i /><i /></div>

export function Problem({ error, retry }: { error: Error; retry?: () => void }) {
  return <Empty title="Данните не се заредиха" text={error.message}>{retry && <Button kind="plain" onClick={retry}>Опитай отново</Button>}</Empty>
}

export function PageHead({ title, note, children }: { title: string; note?: ReactNode; children?: ReactNode }) {
  return <header className="page-head"><div><h1>{title}</h1>{note && <p>{note}</p>}</div>{children && <div className="actions">{children}</div>}</header>
}
