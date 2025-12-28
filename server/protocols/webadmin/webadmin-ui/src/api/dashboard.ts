import { useQuery } from '@tanstack/react-query';
import api from './client';
import type {
  DashboardMetrics,
  CertificateInfo,
  AcmeStatusResponse,
  MailQueuesResponse,
  QueueDetailsResponse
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
