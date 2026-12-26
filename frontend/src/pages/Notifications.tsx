import { CheckCheck, Clock, ShieldAlert, TimerOff } from 'lucide-react'
import { motion } from 'motion/react'
import { useState } from 'react'
import { useNavigate } from 'react-router'
import { api } from '../lib/api'
import { useNotifications, useSave } from '../lib/hooks'
import { plural, when } from '../lib/labels'
import type { Notice } from '../lib/types'
import { Button, Empty, Loading, PageHead, Problem, Segments } from '../ui/basic'

const LOOK = { EXPIRING: [Clock, 'yellow', 'Изтичащ срок'], EXPIRED: [TimerOff, 'red', 'Изтекъл срок'], RISKY_CLIENT: [ShieldAlert, 'dark', 'Рисков клиент'] } as const

export function Notifications() {
  const list = useNotifications()
  const go = useNavigate()
  const [only, setOnly] = useState<Notice['type'] | null>(null)
  const read = useSave((id: number | null) => api(id ? `/notifications/${id}/read` : '/notifications/read-all', 'POST'), null)
  if (list.isPending) return <Loading />
  if (list.isError) return <Problem error={list.error} retry={list.refetch} />
  const unread = list.data.filter((n) => !n.read).length
  const shown = list.data.filter((n) => !only || n.type === only)
  const open = (n: Notice) => {
    if (!n.read) read.mutate(n.id)
    go(n.type === 'RISKY_CLIENT' ? `/clients/${n.clientId}` : `/rentals/${n.rentalId}`)
  }
  return (
    <>
      <PageHead title="Известия" note={unread ? plural(unread, 'непрочетено', 'непрочетени') : 'Всичко е прочетено.'}>{unread > 0 && <Button kind="plain" busy={read.isPending} onClick={() => read.mutate(null)}><CheckCheck size={19} />Прочети всички</Button>}</PageHead>
      <Segments<Notice['type'] | null> label="Вид" value={only} onChange={setOnly} options={[[null, 'Всички'], ['EXPIRED', 'Изтекли'], ['EXPIRING', 'Изтичащи'], ['RISKY_CLIENT', 'Рискови клиенти']]} />
      {!shown.length && <Empty title="Няма известия" text="Тук се появяват изтичащи срокове и рискови клиенти." />}
      <div className="notices">{shown.map((n, i) => {
        const [Icon, tone, title] = LOOK[n.type]
        return (
          <motion.button key={n.id} type="button" className={`notice ${n.read ? '' : 'unread'}`} onClick={() => open(n)} initial={{ opacity: 0, x: -20 }} animate={{ opacity: 1, x: 0 }} transition={{ delay: Math.min(i, 10) * 0.04 }}>
            <span className={`notice-icon ${tone}`}><Icon size={24} /></span><span><b>{title}</b><span>{n.message}</span></span><time>{when(n.createdAt)}</time></motion.button>)
      })}</div>
    </>
  )
}
