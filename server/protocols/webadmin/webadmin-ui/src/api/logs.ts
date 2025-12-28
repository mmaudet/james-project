import { useQuery } from '@tanstack/react-query';
import api from './client';
import type { LogEntry, LogFilters } from '@/types';

// API Functions

export async function fetchLogs(filters?: LogFilters): Promise<LogEntry[]> {
  const params = new URLSearchParams();
  if (filters?.level) params.set('level', filters.level);
  if (filters?.component) params.set('component', filters.component);
  if (filters?.search) params.set('search', filters.search);
  if (filters?.since) params.set('since', filters.since);

  const response = await api.get<LogEntry[]>(
    `/admin/api/logs?${params.toString()}`
  );
  return response.data;
}

export async function exportLogs(
  format: 'json' | 'text',
  filters?: LogFilters
): Promise<Blob> {
  const params = new URLSearchParams();
  params.set('format', format);
  if (filters?.level) params.set('level', filters.level);
  if (filters?.component) params.set('component', filters.component);
  if (filters?.search) params.set('search', filters.search);
  if (filters?.since) params.set('since', filters.since);

  const response = await api.get(`/admin/api/logs/export?${params.toString()}`, {
    responseType: 'blob',
  });
  return response.data;
}

// WebSocket connection builder
export function createLogStreamUrl(filters?: LogFilters): string {
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
  const params = new URLSearchParams();
  if (filters?.level) params.set('level', filters.level);
  if (filters?.component) params.set('component', filters.component);

  return `${protocol}//${window.location.host}/admin/api/logs/stream?${params.toString()}`;
}

// React Query Hooks

export function useLogs(filters?: LogFilters) {
  return useQuery({
    queryKey: ['logs', filters],
    queryFn: () => fetchLogs(filters),
    refetchInterval: false, // Manual refresh or WebSocket
  });
}

// Utility functions for log levels

export function getLogLevelColor(level: string): string {
  switch (level) {
    case 'ERROR':
      return 'bg-red-100 text-red-800';
    case 'WARN':
      return 'bg-yellow-100 text-yellow-800';
    case 'INFO':
      return 'bg-blue-100 text-blue-800';
    case 'DEBUG':
      return 'bg-gray-100 text-gray-600';
    case 'TRACE':
      return 'bg-gray-50 text-gray-400';
    default:
      return 'bg-gray-100 text-gray-600';
  }
}

export function getLogLevelBgClass(level: string): string {
  switch (level) {
    case 'ERROR':
      return 'bg-red-50 border-l-4 border-red-500';
    case 'WARN':
      return 'bg-yellow-50 border-l-4 border-yellow-500';
    case 'INFO':
      return 'bg-white';
    case 'DEBUG':
      return 'bg-gray-50';
    case 'TRACE':
      return 'bg-gray-100 opacity-75';
    default:
      return 'bg-white';
  }
}
