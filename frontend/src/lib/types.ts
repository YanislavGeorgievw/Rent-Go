export type CarClass = 'LUXURY' | 'FAMILY' | 'CITY'
export type Category = 'SEDAN' | 'SUV' | 'ESTATE'
export type Fuel = 'PETROL' | 'DIESEL' | 'HYBRID' | 'ELECTRIC' | 'LPG'
export type Transmission = 'MANUAL' | 'AUTOMATIC'

export interface User {
  id: number
  username: string
  fullName: string
  role: 'ADMIN' | 'OPERATOR'
  companyId: number | null
  companyName: string | null
  active: boolean
}
export interface Company {
  id: number
  name: string
  registrationNumber: string
  address: string
  phone: string
  active: boolean
}
export interface Client {
  id: number
  fullName: string
  licenceNumber: string
  phone: string
  email: string | null
  active: boolean
  createdAt: string
}
export interface Car {
  id: number
  plate: string
  brand: string
  model: string
  year: number
  carClass: CarClass
  category: Category
  fuel: Fuel
  transmission: Transmission
  seats: number
  color: string
  smoker: boolean
  mileage: number
  active: boolean
  photoIds: number[]
}
export interface Rate {
  carClass: CarClass
  pricePerDay: number
  pricePerKm: number
}
export interface Rental {
  id: number
  carId: number
  carName: string
  plate: string
  carClass: CarClass
  category: Category
  color: string
  clientId: number
  clientName: string
  clientPhone: string
  startAt: string
  plannedEnd: string
  actualEnd: string | null
  status: 'ACTIVE' | 'RETURNED'
  overdue: boolean
  late: boolean
  returnStatus: 'OK' | 'PROBLEMS' | null
  totalPrice: number | null
  issuedBy: string
}
export interface Damage {
  part: string
  description: string
  cost: number
}
export interface Protocol {
  type: 'ISSUE' | 'RETURN'
  mileage: number
  fuelLevel: number
  notes: string
  createdBy: string
  createdAt: string
  damages: Damage[]
}
export interface RentalDetails {
  summary: Rental
  companyName: string
  licenceNumber: string
  startKm: number
  endKm: number | null
  dayRate: number
  kmRate: number
  days: number | null
  damagesTotal: number | null
  returnedBy: string | null
  score: number | null
  comment: string | null
  protocols: Protocol[]
}
export interface Price {
  days: number
  kilometres: number
  daysAmount: number
  kilometresAmount: number
  damagesAmount: number
  total: number
}
export interface Notice {
  id: number
  type: 'EXPIRING' | 'EXPIRED' | 'RISKY_CLIENT'
  rentalId: number | null
  clientId: number | null
  message: string
  createdAt: string
  read: boolean
}
export interface Risk {
  risky: boolean
  reasons: string[]
  probability: number | null
  finishedRentals: number
  averageRating: number
  lateReturns: number
  damagedReturns: number
}
