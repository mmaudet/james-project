import { useState, useEffect, useRef, useCallback } from 'react';
import type { LogEntry, LogFilters } from '@/types';

interface UseLogStreamOptions {
  maxLogs?: number;
  reconnectDelay?: number;
  enabled?: boolean;
}

interface UseLogStreamReturn {
  logs: LogEntry[];
  connected: boolean;
  error: string | null;
  clearLogs: () => void;
  reconnect: () => void;
}

export function useLogStream(
  filters: LogFilters,
  options: UseLogStreamOptions = {}
): UseLogStreamReturn {
  const { maxLogs = 1000, reconnectDelay = 3000, enabled = true } = options;

  const [logs, setLogs] = useState<LogEntry[]>([]);
  const [connected, setConnected] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const wsRef = useRef<WebSocket | null>(null);
  const reconnectTimeoutRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const mountedRef = useRef(true);

  const buildWebSocketUrl = useCallback(() => {
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const params = new URLSearchParams();

    if (filters.level) params.set('level', filters.level);
    if (filters.component) params.set('component', filters.component);

    const queryString = params.toString();
    return `${protocol}//${window.location.host}/admin/api/logs/stream${queryString ? `?${queryString}` : ''}`;
  }, [filters.level, filters.component]);

  const connect = useCallback(() => {
    if (!enabled || !mountedRef.current) return;

    // Clean up existing connection
    if (wsRef.current) {
      wsRef.current.close();
    }

    const url = buildWebSocketUrl();

    try {
      const ws = new WebSocket(url);

      ws.onopen = () => {
        if (mountedRef.current) {
          setConnected(true);
          setError(null);
        }
      };

      ws.onclose = () => {
        if (mountedRef.current) {
          setConnected(false);
          // Schedule reconnect
          reconnectTimeoutRef.current = setTimeout(() => {
            if (mountedRef.current) {
              connect();
            }
          }, reconnectDelay);
        }
      };

      ws.onerror = () => {
        if (mountedRef.current) {
          setError('WebSocket connection error');
          setConnected(false);
        }
      };

      ws.onmessage = (event) => {
        if (!mountedRef.current) return;

        try {
          const entry: LogEntry = JSON.parse(event.data);
          setLogs((prev) => {
            const newLogs = [...prev, entry];
            // Keep only the last maxLogs entries
            if (newLogs.length > maxLogs) {
              return newLogs.slice(-maxLogs);
            }
            return newLogs;
          });
        } catch (e) {
          console.error('Failed to parse log entry:', e);
        }
      };

      wsRef.current = ws;
    } catch (e) {
      if (mountedRef.current) {
        setError('Failed to create WebSocket connection');
      }
    }
  }, [enabled, buildWebSocketUrl, maxLogs, reconnectDelay]);

  const clearLogs = useCallback(() => {
    setLogs([]);
  }, []);

  const reconnect = useCallback(() => {
    if (reconnectTimeoutRef.current) {
      clearTimeout(reconnectTimeoutRef.current);
    }
    connect();
  }, [connect]);

  useEffect(() => {
    mountedRef.current = true;
    connect();

    return () => {
      mountedRef.current = false;
      if (reconnectTimeoutRef.current) {
        clearTimeout(reconnectTimeoutRef.current);
      }
      if (wsRef.current) {
        wsRef.current.close();
      }
    };
  }, [connect]);

  // Reconnect when filters change
  useEffect(() => {
    if (wsRef.current && wsRef.current.readyState === WebSocket.OPEN) {
      // Send filter update through WebSocket
      wsRef.current.send(
        JSON.stringify({
          type: 'filter',
          level: filters.level,
          component: filters.component,
        })
      );
    }
  }, [filters.level, filters.component]);

  return {
    logs,
    connected,
    error,
    clearLogs,
    reconnect,
  };
}
