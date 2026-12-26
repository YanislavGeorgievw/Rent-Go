import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useEffect, useState } from 'react'
import { useToast } from '../ui/Toast'
import { api, ApiError } from './api'
import type { Car, Client, Rate, Rental, User } from './types'

export const useMe = () =>
  useQuery({
    queryKey: ['me'],
    queryFn: () => api<User>('/auth/me').catch((e: ApiError) => { if (e.status === 401) return null; throw e }),
    staleTime: Infinity,
  })
export const useCars = () => useQuery({ queryKey: ['cars'], queryFn: () => api<Car[]>('/cars') })
export const useCar = (id: number) => useQuery({ queryKey: ['cars', id], queryFn: () => api<Car>(`/cars/${id}`) })
export const useRentals = () => useQuery({ queryKey: ['rentals'], queryFn: () => api<Rental[]>('/rentals'), refetchInterval: 60_000 })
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
  return useMutation<R, ApiError, T>({
    mutationFn: send,
    onSuccess: async (result) => {
      await cache.invalidateQueries({ predicate: (q) => q.queryKey[0] !== 'me' })
      if (message) toast(message)
      onDone?.(result)
    },
    onError: (e) => toast(e.message, 'error'),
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
