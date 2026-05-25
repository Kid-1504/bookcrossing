import { httpClient } from './httpClient'

export type AuthResponse = {
  accessToken: string
  refreshToken: string
  accessExpiresAt: string
  refreshExpiresAt: string
}

export type RegisterPayload = {
  familyName: string
  firstName: string
  email: string
  password: string
  city: string
}

export type LoginPayload = {
  email: string
  password: string
}

export async function register(payload: RegisterPayload) {
  const response = await httpClient.post<AuthResponse>('/auth/register', payload)
  return response.data
}

export async function login(payload: LoginPayload) {
  const response = await httpClient.post<AuthResponse>('/auth/login', payload)
  return response.data
}

export async function refresh(refreshToken: string) {
  const response = await httpClient.post<AuthResponse>('/auth/refresh', { refreshToken })
  return response.data
}

export async function logout(refreshToken: string | null) {
  await httpClient.post('/auth/logout', { refreshToken })
}
