import { httpClient } from './httpClient'

export type UserRole = 'USER' | 'MODERATOR' | 'ADMIN'

export type Profile = {
  id: number
  familyName: string
  firstName: string
  email: string
  city: string
  rating: number
  totalExchanges: number
  reliabilityFinalizedCount: number
  reliabilityProblemCount: number
  unreliable: boolean
  blocked: boolean
  role: UserRole
  regDate: string
}

export function isModeratorRole(role: UserRole): boolean {
  return role === 'MODERATOR' || role === 'ADMIN'
}

export async function getProfile() {
  const response = await httpClient.get<Profile>('/profile')
  return response.data
}

export async function updateProfileCity(city: string) {
  const response = await httpClient.patch<Profile>('/profile/city', { city })
  return response.data
}

export async function deleteProfile(password: string) {
  await httpClient.post('/profile/delete-account', { password })
}
