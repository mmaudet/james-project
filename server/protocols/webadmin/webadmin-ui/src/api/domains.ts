import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import api from './client';
import type { DomainsResponse } from '@/types';

export async function fetchDomains(): Promise<DomainsResponse> {
  const response = await api.get<DomainsResponse>('/domains');
  return response.data;
}

export async function checkDomainExists(domain: string): Promise<boolean> {
  try {
    await api.get(`/domains/${encodeURIComponent(domain)}`);
    return true;
  } catch {
    return false;
  }
}

export async function addDomain(domain: string): Promise<void> {
  await api.put(`/domains/${encodeURIComponent(domain)}`);
}

export async function deleteDomain(domain: string): Promise<void> {
  await api.delete(`/domains/${encodeURIComponent(domain)}`);
}

// React Query Hooks
export function useDomains() {
  return useQuery({
    queryKey: ['domains'],
    queryFn: fetchDomains,
  });
}

export function useAddDomain() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: addDomain,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['domains'] });
    },
  });
}

export function useDeleteDomain() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: deleteDomain,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['domains'] });
    },
  });
}
