import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import api from './client';
import type { UserQuota } from '@/types';

// API Functions

interface UserResponse {
  username: string;
}

export async function fetchUsers(): Promise<string[]> {
  const response = await api.get<UserResponse[]>('/users');
  // Transform [{username: "..."}, ...] to ["...", ...]
  return response.data.map(user => user.username);
}

export async function checkUserExists(username: string): Promise<boolean> {
  try {
    await api.head(`/users/${encodeURIComponent(username)}`);
    return true;
  } catch {
    return false;
  }
}

export async function createUser(username: string, password: string): Promise<void> {
  await api.put(`/users/${encodeURIComponent(username)}`, { password });
}

export async function updateUserPassword(username: string, password: string): Promise<void> {
  await api.put(`/users/${encodeURIComponent(username)}?force`, { password });
}

export async function deleteUser(username: string): Promise<void> {
  await api.delete(`/users/${encodeURIComponent(username)}`);
}

export async function fetchUserQuota(username: string): Promise<UserQuota> {
  const response = await api.get<UserQuota>(`/quota/users/${encodeURIComponent(username)}`);
  return response.data;
}

export async function setUserQuota(
  username: string,
  quota: { count?: number; size?: number }
): Promise<void> {
  await api.put(`/quota/users/${encodeURIComponent(username)}`, quota);
}

// React Query Hooks

export function useUsers() {
  return useQuery({
    queryKey: ['users'],
    queryFn: fetchUsers,
  });
}

export function useUserQuota(username: string | null) {
  return useQuery({
    queryKey: ['user-quota', username],
    queryFn: () => fetchUserQuota(username!),
    enabled: !!username,
  });
}

export function useCreateUser() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ username, password }: { username: string; password: string }) =>
      createUser(username, password),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['users'] });
    },
  });
}

export function useUpdateUserPassword() {
  return useMutation({
    mutationFn: ({ username, password }: { username: string; password: string }) =>
      updateUserPassword(username, password),
  });
}

export function useDeleteUser() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: deleteUser,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['users'] });
    },
  });
}

export function useSetUserQuota() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      username,
      quota,
    }: {
      username: string;
      quota: { count?: number; size?: number };
    }) => setUserQuota(username, quota),
    onSuccess: (_, { username }) => {
      queryClient.invalidateQueries({ queryKey: ['user-quota', username] });
    },
  });
}
