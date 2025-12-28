// Authentication Types
export interface User {
  username: string;
  isAdmin: boolean;
}

export interface AuthState {
  token: string | null;
  user: User | null;
  isAuthenticated: boolean;
}

export interface LoginRequest {
  username: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  expiresAt: string;
  user: User;
}

export interface UserInfoResponse {
  username: string;
  isAdmin: boolean;
}

// Domain Types
export interface Domain {
  name: string;
  isAutoDetected?: boolean;
}

export type DomainsResponse = string[];

// Health Check Types
export interface HealthCheck {
  componentName: string;
  escapedComponentName: string;
  status: 'healthy' | 'degraded' | 'unhealthy';
  cause?: string;
}

export interface HealthCheckResponse {
  status: 'healthy' | 'degraded' | 'unhealthy';
  checks: HealthCheck[];
}

export interface HealthStatus {
  overall: 'healthy' | 'degraded' | 'unhealthy';
  checks: Array<{
    name: string;
    status: 'healthy' | 'degraded' | 'unhealthy';
    cause?: string;
  }>;
}

// Dashboard Metrics Types
export interface EmailStats {
  sent24h: number;
  received24h: number;
  bounced24h: number;
}

export interface QueueStats {
  size: number;
  delayed: number;
  processingRate: number;
}

export interface StorageStats {
  totalMailboxes: number;
  totalMessages: number;
  totalSizeBytes: number;
}

export interface AcmeStatus {
  enabled: boolean;
  domain?: string;
  expiresAt?: string;
  daysUntilExpiry?: number;
  needsRenewal?: boolean;
}

export interface OAuthStatus {
  enabled: boolean;
  provisionedUsers?: number;
}

export interface DashboardMetrics {
  email: EmailStats;
  queue: QueueStats;
  storage: StorageStats;
  health: HealthStatus;
  acme?: AcmeStatus;
  oauth?: OAuthStatus;
}

// ACME Certificate Types
export interface AcmeStatusResponse {
  enabled: boolean;
  domain?: string;
  additionalDomains?: string[];
  provider?: string;
  challengeType?: string;
  challengeHttpPort?: number;
  renewalEnabled?: boolean;
  renewalSchedule?: string;
  lastRenewalCheck?: string;
  nextRenewalCheck?: string;
}

export interface CertificateInfo {
  domain: string;
  issuer: string;
  serialNumber: string;
  notBefore: string;
  notAfter: string;
  subjectAlternativeNames: string[];
  daysUntilExpiry: number;
  isExpired: boolean;
  needsRenewal: boolean;
}

// OAuth Types
export interface OAuthStatusResponse {
  enabled: boolean;
  provisioningEnabled?: boolean;
  oidcDiscoveryUrl?: string;
  jwksUrl?: string;
  claim?: string;
  allowedDomains?: string[];
  provisionedUsersCount?: number;
}

// Queue Types
export type MailQueuesResponse = string[];

export interface QueueDetailsResponse {
  name: string;
  size: number;
}

// User Management Types (Sprint 5)
export interface UserQuota {
  global: QuotaValues;
  domain: QuotaValues;
  user: QuotaValues;
  computed: QuotaValues;
  occupation: {
    count: number;
    size: number;
    ratio: number;
  };
}

export interface QuotaValues {
  count: number | null;
  size: number | null;
}

// Alias Types (Sprint 5)
export interface Alias {
  source: string;
}

// Queue Management Types (Sprint 5)
export interface QueueMail {
  name: string;
  sender: string;
  recipients: string[];
  nextDelivery?: string;
}

export interface QueueDetails {
  name: string;
  size: number;
}

// Log Types (Sprint 5)
export interface LogEntry {
  timestamp: string;
  level: LogLevel;
  component: string;
  thread: string;
  message: string;
  exception?: string;
}

export type LogLevel = 'TRACE' | 'DEBUG' | 'INFO' | 'WARN' | 'ERROR';

export interface LogFilters {
  level?: LogLevel;
  component?: string;
  search?: string;
  since?: string;
}

// Settings Types (Sprint 5)
export interface ServerInfo {
  version: string;
  javaVersion: string;
  hostname: string;
  startTime: string;
  uptime: number;
  os: {
    name: string;
    version: string;
    arch: string;
  };
  memory: {
    heapUsed: number;
    heapMax: number;
    nonHeapUsed: number;
  };
}

// OAuth Test Result (Sprint 5)
export interface OAuthTestResult {
  success: boolean;
  discoveryUrl?: string;
  issuer?: string;
  jwksUrl?: string;
  error?: string;
}

// Dashboard Enhancement Types (Sprint 5)
export interface ActivityStats {
  period: { start: string; end: string };
  daily: Array<{
    date: string;
    sent: number;
    received: number;
    bounced: number;
  }>;
  totals: {
    sent: number;
    received: number;
    bounced: number;
  };
}

export interface TopStats {
  type: 'senders' | 'recipients';
  entries: Array<{
    address: string;
    count: number;
    lastActivity: string;
  }>;
}

export interface ErrorSummary {
  period: { start: string; end: string };
  categories: Array<{
    type: string;
    count: number;
    lastOccurrence: string;
  }>;
  total: number;
}

// Task Types (Sprint 5)
export interface TaskStatus {
  status: 'waiting' | 'inProgress' | 'completed' | 'failed' | 'cancelled';
  type: string;
  startedDate?: string;
  completedDate?: string;
  additionalInformation?: Record<string, unknown>;
}

// API Error Types
export interface ApiError {
  statusCode: number;
  type: string;
  message: string;
  details?: string;
}
