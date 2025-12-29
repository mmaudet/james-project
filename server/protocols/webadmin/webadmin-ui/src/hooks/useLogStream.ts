import { useState, useEffect, useRef, useCallback } from 'react';
import { fetchLogs } from '@/api/logs';
import type { LogEntry, LogFilters } from '@/types';

interface UseLogStreamOptions {
  maxLogs?: number;
  pollingInterval?: number;
  enabled?: boolean;
}

interface UseLogStreamReturn {
  logs: LogEntry[];
  connected: boolean;
  error: string | null;
  clearLogs: () => void;
  reconnect: () => void;
}

/**
 * Hook for streaming logs using polling.
 * Polls the REST API at regular intervals to fetch new log entries.
 */
export function useLogStream(
  filters: LogFilters,
  options: UseLogStreamOptions = {}
): UseLogStreamReturn {
  const { maxLogs = 1000, pollingInterval = 3000, enabled = true } = options;

  const [logs, setLogs] = useState<LogEntry[]>([]);
  const [connected, setConnected] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const intervalRef = useRef<ReturnType<typeof setInterval> | null>(null);
  const mountedRef = useRef(true);
  const lastTimestampRef = useRef<string | null>(null);

  const poll = useCallback(async () => {
    if (!enabled || !mountedRef.current) return;

    try {
      const apiFilters = {
        ...filters,
        since: lastTimestampRef.current ?? undefined,
      };

      const newLogs = await fetchLogs(apiFilters);

      if (!mountedRef.current) return;

      if (newLogs.length > 0) {
        // Update last timestamp for next poll
        lastTimestampRef.current = newLogs[0].timestamp;

        setLogs((prev) => {
          // Merge new logs, avoiding duplicates by timestamp
          const existingTimestamps = new Set(prev.map((l) => l.timestamp));
          const uniqueNewLogs = newLogs.filter(
            (l) => !existingTimestamps.has(l.timestamp)
          );

          if (uniqueNewLogs.length === 0) return prev;

          const merged = [...prev, ...uniqueNewLogs];
          // Keep only the last maxLogs entries
          if (merged.length > maxLogs) {
            return merged.slice(-maxLogs);
          }
          return merged;
        });
      }

      setConnected(true);
      setError(null);
    } catch (e) {
      if (mountedRef.current) {
        setConnected(false);
        setError(e instanceof Error ? e.message : 'Failed to fetch logs');
      }
    }
  }, [enabled, filters, maxLogs]);

  const startPolling = useCallback(() => {
    // Initial fetch
    poll();

    // Set up polling interval
    if (intervalRef.current) {
      clearInterval(intervalRef.current);
    }
    intervalRef.current = setInterval(poll, pollingInterval);
  }, [poll, pollingInterval]);

  const stopPolling = useCallback(() => {
    if (intervalRef.current) {
      clearInterval(intervalRef.current);
      intervalRef.current = null;
    }
  }, []);

  const clearLogs = useCallback(() => {
    setLogs([]);
    lastTimestampRef.current = null;
  }, []);

  const reconnect = useCallback(() => {
    setError(null);
    lastTimestampRef.current = null;
    startPolling();
  }, [startPolling]);

  // Start/stop polling based on enabled state
  useEffect(() => {
    mountedRef.current = true;

    if (enabled) {
      startPolling();
    } else {
      stopPolling();
    }

    return () => {
      mountedRef.current = false;
      stopPolling();
    };
  }, [enabled, startPolling, stopPolling]);

  // Reset only when filters change (not when pausing)
  useEffect(() => {
    lastTimestampRef.current = null;
    setLogs([]);
    poll();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [filters.level, filters.component]);

  return {
    logs,
    connected,
    error,
    clearLogs,
    reconnect,
  };
}
