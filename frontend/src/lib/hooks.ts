import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useEffect, useState } from 'react'
import { useToast } from '../ui/Toast'
import { api, ApiError } from './api'
import type { Car, Client, Notice, Rate, Rental, Risk, User } from './types'

export const useMe = () =>
  useQuery({
    queryKey: ['me'],
    queryFn: () => api<User>('/auth/me').catch((e: ApiError) => { if (e.status === 401) return null; throw e }),
    staleTime: Infinity,
  })
export const useCars = () => useQuery({ queryKey: ['cars'], queryFn: () => api<Car[]>('/cars') })
export const useCar = (id: number) => useQuery({ queryKey: ['cars', id], queryFn: () => api<Car>(`/cars/${id}`) })
export const useRentals = () => useQuery({ queryKey: ['rentals'], queryFn: () => api<Rental[]>('/rentals'), refetchInterval: 60_000 })
export const useNotifications = (enabled = true) => useQuery({ queryKey: ['notifications'], queryFn: () => api<Notice[]>('/notifications'), refetchInterval: 60_000, enabled })
export const useRisk = (clientId: number) => useQuery({ queryKey: ['clients', clientId, 'risk'], queryFn: () => api<Risk>(`/clients/${clientId}/risk`) })
export const useRates = () => useQuery({ queryKey: ['rates'], queryFn: () => api<Rate[]>('/class-rates') })
export const useClients = (search: string) =>
  useQuery({
    queryKey: ['clients', 'search', search],
    queryFn: () => api<Client[]>(`/clients?search=${encodeURIComponent(search)}`),
    placeholderData: (previous) => previous,
  })

// Записва промяна, обновява данните и показва съобщение.
export function useSave<T, R>(send: (value: T) => Promise<R>, message: string | null, onDone?: (result: R) => void) {
  const cache = useQueryClient()
  const toast = useToast()
  const refresh = () => cache.invalidateQueries({ predicate: (q) => q.queryKey[0] !== 'me' && q.queryKey[0] !== 'preview' })
  return useMutation<R, ApiError, T>({
    mutationFn: send,
    onSuccess: async (result) => {
      await refresh()
      if (message) toast(message)
      onDone?.(result)
    },
    // Част от промяната може вече да е записана, затова данните се обновяват и при грешка.
    onError: (e) => { toast(e.message, 'error'); void refresh() },
  })
}

export function useDebounced<T>(value: T, delay = 250) {
  const [current, setCurrent] = useState(value)
  useEffect(() => {
    const timer = setTimeout(() => setCurrent(value), delay)
    return () => clearTimeout(timer)
  }, [value, delay])
  return current
}

// Текущият час, обновяван всяка минута.
export function useNow() {
  const [now, setNow] = useState(Date.now)
  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 60_000)
    return () => clearInterval(timer)
  }, [])
  return now
}
