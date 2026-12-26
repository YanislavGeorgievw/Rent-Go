import { CircleAlert, CircleCheck } from 'lucide-react'
import { AnimatePresence, motion } from 'motion/react'
import { createContext, useCallback, useContext, useRef, useState, type ReactNode } from 'react'

type Kind = 'ok' | 'error'
const ToastContext = createContext<(text: string, kind?: Kind) => void>(() => {})
export const useToast = () => useContext(ToastContext)

export function ToastProvider({ children }: { children: ReactNode }) {
  const [items, setItems] = useState<{ id: number; text: string; kind: Kind }[]>([])
  const next = useRef(0)
  const show = useCallback((text: string, kind: Kind = 'ok') => {
    const id = next.current++
    setItems((all) => [...all.slice(-2), { id, text, kind }])
    setTimeout(() => setItems((all) => all.filter((t) => t.id !== id)), kind === 'error' ? 6000 : 3500)
  }, [])
  return (
    <ToastContext value={show}>
      {children}
      <div className="toasts" role="status" aria-live="polite">
        <AnimatePresence>
          {items.map((t) => (
            <motion.div key={t.id} layout className={`toast ${t.kind}`} initial={{ opacity: 0, y: 30, scale: 0.95 }}
              animate={{ opacity: 1, y: 0, scale: 1 }} exit={{ opacity: 0, x: 60 }}>
              {t.kind === 'ok' ? <CircleCheck size={20} /> : <CircleAlert size={20} />} {t.text}
            </motion.div>
          ))}
        </AnimatePresence>
      </div>
    </ToastContext>
  )
}
