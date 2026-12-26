import { useQuery } from '@tanstack/react-query'
import { Camera, Check, ScanSearch, X } from 'lucide-react'
import { AnimatePresence, motion } from 'motion/react'
import { useRef } from 'react'
import { api } from '../lib/api'
import { useSave } from '../lib/hooks'
import { Button } from './basic'

interface Suggestion { id: number; part: string; description: string; status: 'NEW' | 'CONFIRMED' | 'REJECTED' }
interface Photo { id: number; status: 'PENDING' | 'DONE' | 'FAILED'; suggestions: Suggestion[] }

// Снимки при връщане. Моделът само предлага, а операторът потвърждава или отхвърля.
export function DamagePhotos({ rentalId, onConfirm, readOnly }: { rentalId: number; onConfirm?: (part: string, description: string) => void; readOnly?: boolean }) {
  const file = useRef<HTMLInputElement>(null)
  const list = useQuery({
    queryKey: ['damage-photos', rentalId], queryFn: () => api<{ detectorEnabled: boolean; photos: Photo[] }>(`/ai/rentals/${rentalId}/photos`),
    refetchInterval: (q) => (q.state.data?.photos.some((p) => p.status === 'PENDING') ? 2000 : false),
  })
  const upload = useSave(async (files: File[]) => { for (const f of files) { const body = new FormData(); body.append('file', f); await api(`/ai/rentals/${rentalId}/photos`, 'POST', body) } }, 'Снимките са добавени')
  const decide = useSave(({ s, confirmed }: { s: Suggestion; confirmed: boolean }) => api(`/ai/damage-suggestions/${s.id}/decision`, 'POST', { confirmed }).then(() => { if (confirmed) onConfirm?.(s.part, s.description) }), null)
  const photos = list.data?.photos ?? []
  if (readOnly && !photos.length) return null
  return (
    <section className="panel">
      <div className="panel-head"><h2>Снимки при връщане</h2>{!readOnly && <Button kind="plain" busy={upload.isPending} onClick={() => file.current?.click()}><Camera size={19} />Добави снимки</Button>}</div>
      {!readOnly && <p className="muted">{list.data?.detectorEnabled ? 'Локален модел преглежда снимките и предлага възможни щети. Вие решавате кои са истински.' : 'Снимките се пазят към наема. Автоматичното търсене на щети не е включено.'}</p>}
      <input ref={file} type="file" hidden multiple accept="image/jpeg,image/png" onChange={(e) => { upload.mutate([...(e.target.files ?? [])]); e.target.value = '' }} />
      <div className="evidence">{photos.map((p) => (
        <motion.figure key={p.id} layout initial={{ opacity: 0, scale: 0.9 }} animate={{ opacity: 1, scale: 1 }}>
          <div className={p.status === 'PENDING' ? 'scanning' : ''}><img src={`/api/ai/rentals/${rentalId}/photos/${p.id}`} alt="Автомобилът при връщане" /></div>
          {!readOnly && list.data?.detectorEnabled && <figcaption>
            {p.status === 'PENDING' ? <span><ScanSearch size={16} /> Преглежда се…</span> : p.status === 'FAILED' ? <span>Анализът не успя. Отбележете щетите ръчно.</span> : !p.suggestions.length && <span>Не са открити щети.</span>}
            <AnimatePresence>{p.suggestions.filter((s) => s.status === 'NEW').map((s) => (
              <motion.div key={s.id} className="suggestion" exit={{ opacity: 0, height: 0 }}><span><b>{s.part}</b>{s.description}</span>
                <button type="button" className="icon-btn yes" aria-label={`Потвърди: ${s.part}`} onClick={() => decide.mutate({ s, confirmed: true })}><Check size={19} /></button><button type="button" className="icon-btn no" aria-label={`Отхвърли: ${s.part}`} onClick={() => decide.mutate({ s, confirmed: false })}><X size={19} /></button></motion.div>))}</AnimatePresence>
          </figcaption>}
        </motion.figure>))}</div>
    </section>
  )
}
