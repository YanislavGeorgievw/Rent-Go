import { useQueryClient } from '@tanstack/react-query'
import { Eye, EyeOff } from 'lucide-react'
import { motion } from 'motion/react'
import { useState, type FormEvent } from 'react'
import { api, ApiError } from '../lib/api'
import type { User } from '../lib/types'
import { Button, Field } from '../ui/basic'
import { CarArt } from '../ui/CarArt'

const HOUSES = [[0, 70], [46, 110], [98, 84], [150, 140], [196, 60], [250, 120], [300, 92], [356, 150], [404, 74], [452, 104], [506, 132], [560, 66]]

const Skyline = () => (
  <svg className="skyline" viewBox="0 0 1200 170" preserveAspectRatio="xMinYMax slice" aria-hidden>
    {[0, 600].map((shift) => HOUSES.map(([x, h], i) => (
      <g key={shift + x} transform={`translate(${shift + x} ${170 - h})`}>
        <rect width="44" height={h} fill="#1a2233" />
        {Array.from({ length: Math.floor(h / 22) }, (_, r) => [8, 26].map((wx, c) => (
          <rect key={`${r}${c}`} x={wx} y={10 + r * 20} width="9" height="11" fill={(i * 7 + r * 3 + c * 5) % 4 === 0 ? '#b98cff' : '#27324a'} />)))}
      </g>)))}
  </svg>
)

export function Login() {
  const cache = useQueryClient()
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [visible, setVisible] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)
  const [state, setState] = useState<'idle' | 'busy' | 'go'>('idle')
  const submit = async (e: FormEvent) => {
    e.preventDefault()
    setState('busy'); setError(null)
    try {
      const user = await api<User>('/auth/login', 'POST', { username, password })
      setState('go')
      setTimeout(() => cache.setQueryData(['me'], user), 750)
    } catch (e) { setError(e as ApiError); setState('idle') }
  }
  return (
    <div className={`login ${state === 'go' ? 'go' : ''}`}>
      <div className="scene" aria-hidden>
        <div className="moon" /><Skyline />
        <div className="street"><i /></div>
        <motion.div className="hero-car" initial={{ x: '-120%' }} animate={state === 'go' ? { x: '260%' } : { x: 0 }}
          transition={state === 'go' ? { duration: 0.8, ease: [0.6, 0, 0.9, 0.5] } : { type: 'spring', stiffness: 40, damping: 13 }}>
          <span className={`beam ${username ? 'on' : ''}`} />
          <CarArt category="SUV" color="#7820e0" lights={!!username} className="driving" />
        </motion.div>
      </div>
      <motion.form onSubmit={submit} noValidate initial={{ opacity: 0, y: 30 }} animate={error ? { opacity: 1, y: 0, x: [0, -10, 9, -5, 0] } : { opacity: 1, y: 0 }}>
        <div className="login-brand"><img className="brand" src="/logo.png" width="780" height="221" alt="Rent&amp;Go" /></div>
        <h1>Добре дошли на смяна</h1>
        <Field label="Потребителско име" error={error?.fields.username}>{(p) => <input {...p} autoFocus autoComplete="username" value={username} onChange={(e) => setUsername(e.target.value)} />}</Field>
        <Field label="Парола" error={error?.fields.password}>{(p) => (
          <div className="with-icon"><input {...p} type={visible ? 'text' : 'password'} autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} />
            <button type="button" className="icon-btn" aria-label={visible ? 'Скрий паролата' : 'Покажи паролата'} onClick={() => setVisible(!visible)}>{visible ? <EyeOff size={19} /> : <Eye size={19} />}</button></div>)}</Field>
        {error && <p className="form-error" role="alert">{error.message}</p>}
        <Button type="submit" busy={state === 'busy'} disabled={state === 'go'}>{state === 'go' ? 'Потегляме…' : 'Вход'}</Button>
      </motion.form>
    </div>
  )
}
