import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import api from './client';
import type { Alias } from '@/types';

// API Functions

export async function fetchAliasDestinations(): Promise<string[]> {
  const response = await api.get<string[]>('/address/aliases');
  return response.data;
}

export async function fetchAliasesForUser(destinationAddress: string): Promise<Alias[]> {
  const response = await api.get<Alias[]>(
    `/address/aliases/${encodeURIComponent(destinationAddress)}`
  );
  return response.data;
}

export async function addAlias(
  destinationAddress: string,
  sourceAddress: string
): Promise<void> {
  await api.put(
    `/address/aliases/${encodeURIComponent(destinationAddress)}/sources/${encodeURIComponent(sourceAddress)}`
  );
}

export async function deleteAlias(
  destinationAddress: string,
  sourceAddress: string
): Promise<void> {
  await api.delete(
    `/address/aliases/${encodeURIComponent(destinationAddress)}/sources/${encodeURIComponent(sourceAddress)}`
  );
}

// React Query Hooks

export function useAliasDestinations() {
  return useQuery({
    queryKey: ['alias-destinations'],
    queryFn: fetchAliasDestinations,
  });
}

export function useAliasesForUser(destinationAddress: string | null) {
  return useQuery({
    queryKey: ['aliases', destinationAddress],
    queryFn: () => fetchAliasesForUser(destinationAddress!),
    enabled: !!destinationAddress,
  });
}

export function useAddAlias() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      destinationAddress,
      sourceAddress,
    }: {
      destinationAddress: string;
      sourceAddress: string;
    }) => addAlias(destinationAddress, sourceAddress),
    onSuccess: (_, { destinationAddress }) => {
      queryClient.invalidateQueries({ queryKey: ['aliases', destinationAddress] });
      queryClient.invalidateQueries({ queryKey: ['alias-destinations'] });
    },
  });
}

export function useDeleteAlias() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      destinationAddress,
      sourceAddress,
    }: {
      destinationAddress: string;
      sourceAddress: string;
    }) => deleteAlias(destinationAddress, sourceAddress),
    onSuccess: (_, { destinationAddress }) => {
      queryClient.invalidateQueries({ queryKey: ['aliases', destinationAddress] });
      queryClient.invalidateQueries({ queryKey: ['alias-destinations'] });
    },
  });
}
