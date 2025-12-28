import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import api from './client';
import type { QueueMail, QueueDetails, TaskStatus } from '@/types';

// API Functions

export async function fetchQueues(): Promise<string[]> {
  const response = await api.get<string[]>('/mailQueues');
  return response.data;
}

export async function fetchQueueDetails(queueName: string): Promise<QueueDetails> {
  const response = await api.get<QueueDetails>(
    `/mailQueues/${encodeURIComponent(queueName)}`
  );
  return response.data;
}

export async function fetchQueueMails(
  queueName: string,
  options?: { delayed?: boolean; limit?: number }
): Promise<QueueMail[]> {
  const params = new URLSearchParams();
  if (options?.delayed !== undefined) {
    params.set('delayed', String(options.delayed));
  }
  if (options?.limit !== undefined) {
    params.set('limit', String(options.limit));
  }

  const response = await api.get<QueueMail[]>(
    `/mailQueues/${encodeURIComponent(queueName)}/mails?${params.toString()}`
  );
  return response.data;
}

export async function deleteMails(
  queueName: string,
  filters?: { sender?: string; name?: string; recipient?: string }
): Promise<{ taskId: string }> {
  const params = new URLSearchParams();
  if (filters?.sender) params.set('sender', filters.sender);
  if (filters?.name) params.set('name', filters.name);
  if (filters?.recipient) params.set('recipient', filters.recipient);

  const response = await api.delete<{ taskId: string }>(
    `/mailQueues/${encodeURIComponent(queueName)}/mails?${params.toString()}`
  );
  return response.data;
}

export async function forceDelivery(queueName: string): Promise<void> {
  await api.patch(
    `/mailQueues/${encodeURIComponent(queueName)}/mails?delayed=true`,
    { delayed: false }
  );
}

export async function fetchTaskStatus(taskId: string): Promise<TaskStatus> {
  const response = await api.get<TaskStatus>(`/tasks/${encodeURIComponent(taskId)}`);
  return response.data;
}

// React Query Hooks

export function useQueues() {
  return useQuery({
    queryKey: ['queues'],
    queryFn: fetchQueues,
  });
}

export function useQueueDetails(queueName: string | null) {
  return useQuery({
    queryKey: ['queue-details', queueName],
    queryFn: () => fetchQueueDetails(queueName!),
    enabled: !!queueName,
    refetchInterval: 5000,
  });
}

export function useQueueMails(
  queueName: string | null,
  options?: { delayed?: boolean; limit?: number }
) {
  return useQuery({
    queryKey: ['queue-mails', queueName, options],
    queryFn: () => fetchQueueMails(queueName!, options),
    enabled: !!queueName,
    refetchInterval: 5000,
  });
}

export function useDeleteMails() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      queueName,
      filters,
    }: {
      queueName: string;
      filters?: { sender?: string; name?: string; recipient?: string };
    }) => deleteMails(queueName, filters),
    onSuccess: (_, { queueName }) => {
      queryClient.invalidateQueries({ queryKey: ['queue-details', queueName] });
      queryClient.invalidateQueries({ queryKey: ['queue-mails', queueName] });
    },
  });
}

export function useForceDelivery() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: forceDelivery,
    onSuccess: (_, queueName) => {
      queryClient.invalidateQueries({ queryKey: ['queue-details', queueName] });
      queryClient.invalidateQueries({ queryKey: ['queue-mails', queueName] });
    },
  });
}

export function useTaskStatus(taskId: string | null) {
  return useQuery({
    queryKey: ['task-status', taskId],
    queryFn: () => fetchTaskStatus(taskId!),
    enabled: !!taskId,
    refetchInterval: (query) => {
      const data = query.state.data;
      if (!data) return 1000;
      if (data.status === 'completed' || data.status === 'failed' || data.status === 'cancelled') {
        return false;
      }
      return 1000;
    },
  });
}
