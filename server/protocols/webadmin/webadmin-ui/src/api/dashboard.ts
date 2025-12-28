import { useQuery } from '@tanstack/react-query';
import api from './client';
import type {
  DashboardMetrics,
  CertificateInfo,
  AcmeStatusResponse,
  MailQueuesResponse,
  QueueDetailsResponse,
  ActivityStats,
  TopStats,
  ErrorSummary
} from '@/types';

export async function fetchDashboardMetrics(): Promise<DashboardMetrics> {
  const response = await api.get<DashboardMetrics>('/admin/api/dashboard');
  return response.data;
}

export async function fetchAcmeStatus(): Promise<AcmeStatusResponse> {
  const response = await api.get<AcmeStatusResponse>('/acme/status');
  return response.data;
}

export async function fetchCertificateInfo(): Promise<CertificateInfo> {
  const response = await api.get<CertificateInfo>('/acme/certificate');
  return response.data;
}

export async function triggerCertificateRenewal(): Promise<{ taskId: string }> {
  const response = await api.post<{ taskId: string }>('/acme/renew');
  return response.data;
}

export async function fetchMailQueues(): Promise<MailQueuesResponse> {
  const response = await api.get<MailQueuesResponse>('/mailQueues');
  return response.data;
}

export async function fetchQueueDetails(queueName: string): Promise<QueueDetailsResponse> {
  const response = await api.get<QueueDetailsResponse>(`/mailQueues/${encodeURIComponent(queueName)}`);
  return response.data;
}

// Enhanced Dashboard API Functions (Sprint 5)

export async function fetchActivityStats(days: number = 7): Promise<ActivityStats> {
  const response = await api.get<ActivityStats>(`/admin/api/dashboard/activity?days=${days}`);
  return response.data;
}

export async function fetchTopStats(
  type: 'senders' | 'recipients',
  limit: number = 10
): Promise<TopStats> {
  const response = await api.get<TopStats>(
    `/admin/api/dashboard/top?type=${type}&limit=${limit}`
  );
  return response.data;
}

export async function fetchErrorSummary(hours: number = 24): Promise<ErrorSummary> {
  const response = await api.get<ErrorSummary>(`/admin/api/dashboard/errors?hours=${hours}`);
  return response.data;
}

// React Query Hooks
export function useDashboardMetrics() {
  return useQuery({
    queryKey: ['dashboard-metrics'],
    queryFn: fetchDashboardMetrics,
    refetchInterval: 30000, // Refresh every 30 seconds
  });
}

export function useAcmeStatus() {
  return useQuery({
    queryKey: ['acme-status'],
    queryFn: fetchAcmeStatus,
    refetchInterval: 60000, // Refresh every minute
  });
}

export function useCertificateInfo() {
  return useQuery({
    queryKey: ['certificate-info'],
    queryFn: fetchCertificateInfo,
    refetchInterval: 60000, // Refresh every minute
  });
}

export function useMailQueues() {
  return useQuery({
    queryKey: ['mail-queues'],
    queryFn: fetchMailQueues,
    refetchInterval: 10000, // Refresh every 10 seconds
  });
}

export function useQueueDetails(queueName: string) {
  return useQuery({
    queryKey: ['queue-details', queueName],
    queryFn: () => fetchQueueDetails(queueName),
    enabled: !!queueName,
    refetchInterval: 10000,
  });
}

// Enhanced Dashboard Hooks (Sprint 5)

export function useActivityStats(days: number = 7) {
  return useQuery({
    queryKey: ['activity-stats', days],
    queryFn: () => fetchActivityStats(days),
    refetchInterval: 60000, // Refresh every minute
  });
}

export function useTopStats(type: 'senders' | 'recipients', limit: number = 10) {
  return useQuery({
    queryKey: ['top-stats', type, limit],
    queryFn: () => fetchTopStats(type, limit),
    refetchInterval: 60000,
  });
}

export function useErrorSummary(hours: number = 24) {
  return useQuery({
    queryKey: ['error-summary', hours],
    queryFn: () => fetchErrorSummary(hours),
    refetchInterval: 30000,
  });
}
