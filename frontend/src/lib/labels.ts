import type { CarClass, Category, Fuel, Transmission } from './types'

export const CLASS: Record<CarClass, string> = { CITY: 'Градска', FAMILY: 'Семейна', LUXURY: 'Луксозна' }
export const CATEGORY: Record<Category, string> = { SEDAN: 'Седан', SUV: 'Джип (SUV)', ESTATE: 'Комби' }
export const FUEL: Record<Fuel, string> = {
  PETROL: 'Бензин', DIESEL: 'Дизел', HYBRID: 'Хибрид', ELECTRIC: 'Електрически', LPG: 'Газ',
}
export const GEAR: Record<Transmission, string> = { MANUAL: 'Ръчна', AUTOMATIC: 'Автоматична' }

const money = new Intl.NumberFormat('bg-BG', { style: 'currency', currency: 'EUR' })
const whole = new Intl.NumberFormat('bg-BG')
const dateTime = new Intl.DateTimeFormat('bg-BG', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' })
const day = new Intl.DateTimeFormat('bg-BG', { day: 'numeric', month: 'long', year: 'numeric' })

export const eur = (v: number) => money.format(v)
export const num = (v: number) => whole.format(v)
export const km = (v: number) => `${whole.format(v)} км`
export const when = (iso: string) => dateTime.format(new Date(iso))
export const date = (iso: string) => day.format(new Date(iso))
export const plural = (n: number, one: string, many: string) => `${whole.format(n)} ${n === 1 ? one : many}`

// Показва разлика във времето, например „2 дни 4 ч“.
export function span(ms: number) {
  const minutes = Math.max(0, Math.round(Math.abs(ms) / 60000))
  const days = Math.floor(minutes / 1440)
  const hours = Math.floor((minutes % 1440) / 60)
  if (days) return plural(days, 'ден', 'дни') + (hours ? ` ${hours} ч` : '')
  return hours ? `${hours} ч ${minutes % 60} мин` : `${minutes} мин`
}
