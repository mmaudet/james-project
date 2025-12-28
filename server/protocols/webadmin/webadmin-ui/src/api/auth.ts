import api from './client';
import type { LoginRequest, LoginResponse, UserInfoResponse } from '@/types';

export async function login(credentials: LoginRequest): Promise<LoginResponse> {
  const response = await api.post<LoginResponse>('/admin/auth/login', credentials);
  return response.data;
}

export async function logout(): Promise<void> {
  try {
    await api.post('/admin/auth/logout');
  } finally {
    localStorage.removeItem('auth_token');
    localStorage.removeItem('auth_user');
  }
}

export async function getCurrentUser(): Promise<UserInfoResponse> {
  const response = await api.get<UserInfoResponse>('/admin/auth/me');
  return response.data;
}

export function getStoredToken(): string | null {
  return localStorage.getItem('auth_token');
}

export function getStoredUser(): UserInfoResponse | null {
  const userStr = localStorage.getItem('auth_user');
  if (userStr) {
    try {
      return JSON.parse(userStr);
    } catch {
      return null;
    }
  }
  return null;
}

export function storeAuth(token: string, user: UserInfoResponse): void {
  localStorage.setItem('auth_token', token);
  localStorage.setItem('auth_user', JSON.stringify(user));
}

export function clearAuth(): void {
  localStorage.removeItem('auth_token');
  localStorage.removeItem('auth_user');
}
