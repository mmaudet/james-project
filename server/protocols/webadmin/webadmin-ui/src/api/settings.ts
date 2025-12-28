import { useQuery, useMutation } from '@tanstack/react-query';
import api from './client';
import type {
  ServerInfo,
  AcmeStatusResponse,
  CertificateInfo,
  OAuthStatusResponse,
  OAuthTestResult,
} from '@/types';

// API Functions

export async function fetchServerInfo(): Promise<ServerInfo> {
  const response = await api.get<ServerInfo>('/admin/api/server-info');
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

export async function triggerAcmeRenewal(): Promise<{ taskId: string }> {
  const response = await api.post<{ taskId: string }>('/acme/renew');
  return response.data;
}

export async function fetchOAuthStatus(): Promise<OAuthStatusResponse> {
  const response = await api.get<OAuthStatusResponse>('/oauth/status');
  return response.data;
}

export async function testOAuthConnection(): Promise<OAuthTestResult> {
  const response = await api.post<OAuthTestResult>('/oauth/test');
  return response.data;
}

// React Query Hooks

export function useServerInfo() {
  return useQuery({
    queryKey: ['server-info'],
    queryFn: fetchServerInfo,
    refetchInterval: 60000, // Refresh every minute
  });
}

export function useAcmeStatus() {
  return useQuery({
    queryKey: ['acme-status'],
    queryFn: fetchAcmeStatus,
  });
}

export function useCertificateInfo() {
  return useQuery({
    queryKey: ['certificate-info'],
    queryFn: fetchCertificateInfo,
  });
}

export function useTriggerAcmeRenewal() {
  return useMutation({
    mutationFn: triggerAcmeRenewal,
  });
}

export function useOAuthStatus() {
  return useQuery({
    queryKey: ['oauth-status'],
    queryFn: fetchOAuthStatus,
  });
}

export function useTestOAuthConnection() {
  return useMutation({
    mutationFn: testOAuthConnection,
  });
}

// Utility functions

export function formatUptime(seconds: number): string {
  const days = Math.floor(seconds / 86400);
  const hours = Math.floor((seconds % 86400) / 3600);
  const minutes = Math.floor((seconds % 3600) / 60);

  const parts: string[] = [];
  if (days > 0) parts.push(`${days}d`);
  if (hours > 0) parts.push(`${hours}h`);
  if (minutes > 0) parts.push(`${minutes}m`);

  return parts.length > 0 ? parts.join(' ') : '< 1m';
}

export function formatUptimeLong(seconds: number): string {
  const days = Math.floor(seconds / 86400);
  const hours = Math.floor((seconds % 86400) / 3600);
  const minutes = Math.floor((seconds % 3600) / 60);

  const parts: string[] = [];
  if (days > 0) parts.push(`${days} day${days !== 1 ? 's' : ''}`);
  if (hours > 0) parts.push(`${hours} hour${hours !== 1 ? 's' : ''}`);
  if (minutes > 0) parts.push(`${minutes} minute${minutes !== 1 ? 's' : ''}`);

  return parts.length > 0 ? parts.join(', ') : 'Less than 1 minute';
}
