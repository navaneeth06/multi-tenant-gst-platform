import { useQuery } from '@tanstack/react-query'
import { api } from '@/lib/api'

// Shared by all businesses and changed only by the platform admin, so they are loaded once per session.

export type State = { id: string; name: string; gstCode: string }
export type GstRate = { id: string; ratePercent: number }
export type HsnCode = { id: string; code: string; description: string | null; gstRateId: string }
export type Unit = { id: string; name: string }

function useMasterData<T>(path: string) {
  return useQuery({ queryKey: ['master', path], queryFn: () => api<T[]>(path), staleTime: Infinity })
}

export const useStates = () => useMasterData<State>('/states')
export const useGstRates = () => useMasterData<GstRate>('/gst-rates/active')
export const useHsnCodes = () => useMasterData<HsnCode>('/hsn-codes')
export const useUnits = () => useMasterData<Unit>('/units')
