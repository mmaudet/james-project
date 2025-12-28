import { useQuery } from '@tanstack/react-query';
import api from './client';
import type { HealthCheckResponse } from '@/types';

export async function fetchHealthCheck(): Promise<HealthCheckResponse> {
  const response = await api.get<HealthCheckResponse>('/healthcheck');
  return response.data;
}

// React Query Hooks
export function useHealthCheck() {
  return useQuery({
    queryKey: ['healthcheck'],
    queryFn: fetchHealthCheck,
    refetchInterval: 30000, // Refresh every 30 seconds
  });
}
