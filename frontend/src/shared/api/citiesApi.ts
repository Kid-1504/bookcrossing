import { httpClient } from './httpClient'

type CityResponse = {
  cities: string[]
  refreshedAt: string
}

export async function fetchCities(query: string) {
  const response = await httpClient.get<CityResponse>('/cities', {
    params: { query },
  })
  return response.data.cities
}
