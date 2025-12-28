import { useQuery } from '@tanstack/react-query';
import api from './client';
import type { TaskStatus } from '@/types';

// API Functions

export async function fetchTaskStatus(taskId: string): Promise<TaskStatus> {
  const response = await api.get<TaskStatus>(`/tasks/${encodeURIComponent(taskId)}`);
  return response.data;
}

// React Query Hooks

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

export function isTaskComplete(status: TaskStatus['status']): boolean {
  return status === 'completed' || status === 'failed' || status === 'cancelled';
}
