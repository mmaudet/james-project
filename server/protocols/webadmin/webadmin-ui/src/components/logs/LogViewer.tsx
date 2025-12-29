import { useState, useEffect, useRef, useCallback } from 'react';
import { RefreshCw, ArrowDown, Trash2, Pause, Play, X } from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { LogFilters } from './LogFilters';
import { LogEntry } from './LogEntry';
import { LogExport } from './LogExport';
import { LogSearch } from './LogSearch';
import { useLogStream } from '@/hooks/useLogStream';
import { useVirtualList } from '@/hooks/useVirtualList';
import { format } from 'date-fns';
import type { LogFilters as LogFiltersType, LogEntry as LogEntryType } from '@/types';

export function LogViewer() {
  const [filters, setFilters] = useState<LogFiltersType>({});
  const [autoScroll, setAutoScroll] = useState(true);
  const [paused, setPaused] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedLog, setSelectedLog] = useState<LogEntryType | null>(null);

  // Polling-based log streaming
  const { logs, connected, error, clearLogs, reconnect } = useLogStream(
    filters,
    { enabled: !paused, maxLogs: 1000, pollingInterval: 3000 }
  );

  // Filter logs based on search
  const filteredLogs = searchQuery
    ? logs.filter((log) =>
        log.message.toLowerCase().includes(searchQuery.toLowerCase()) ||
        log.component.toLowerCase().includes(searchQuery.toLowerCase())
      )
    : logs;

  // Virtual list for performance
  const {
    virtualItems,
    totalHeight,
    containerRef,
    scrollToBottom,
  } = useVirtualList({
    items: filteredLogs,
    itemHeight: 48,
    overscan: 10,
  });

  // Auto-scroll effect
  const prevLogsLengthRef = useRef(filteredLogs.length);
  useEffect(() => {
    if (autoScroll && filteredLogs.length > prevLogsLengthRef.current) {
      scrollToBottom('smooth');
    }
    prevLogsLengthRef.current = filteredLogs.length;
  }, [filteredLogs.length, autoScroll, scrollToBottom]);

  const handleScrollToBottom = useCallback(() => {
    scrollToBottom('smooth');
    setAutoScroll(true);
  }, [scrollToBottom]);

  const handleScroll = useCallback(() => {
    if (containerRef.current) {
      const { scrollTop, scrollHeight, clientHeight } = containerRef.current;
      const isAtBottom = scrollHeight - scrollTop - clientHeight < 50;
      setAutoScroll(isAtBottom);
    }
  }, [containerRef]);

  const handleLogClick = (log: LogEntryType) => {
    setSelectedLog(selectedLog?.timestamp === log.timestamp ? null : log);
  };

  return (
    <div className="space-y-4">
      {/* Status Bar */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <Badge
            variant={paused ? 'secondary' : (connected ? 'success' : 'error')}
            className="flex items-center gap-1"
          >
            {paused ? (
              <>
                <Pause className="h-3 w-3" />
                Paused
              </>
            ) : connected ? (
              <>
                <RefreshCw className="h-3 w-3 animate-spin" style={{ animationDuration: '3s' }} />
                Live
              </>
            ) : (
              <>
                <RefreshCw className="h-3 w-3" />
                Reconnecting...
              </>
            )}
          </Badge>
          {error && (
            <span className="text-sm text-destructive">{error}</span>
          )}
          <span className="text-sm text-muted-foreground">
            {filteredLogs.length} log entries
          </span>
        </div>

        <div className="flex items-center gap-2">
          <Button
            variant={paused ? 'default' : 'outline'}
            size="sm"
            onClick={() => setPaused(!paused)}
          >
            {paused ? (
              <>
                <Play className="h-4 w-4 mr-1" />
                Resume
              </>
            ) : (
              <>
                <Pause className="h-4 w-4 mr-1" />
                Pause
              </>
            )}
          </Button>
          <Button variant="outline" size="sm" onClick={clearLogs}>
            <Trash2 className="h-4 w-4 mr-1" />
            Clear
          </Button>
          {!connected && !paused && (
            <Button variant="outline" size="sm" onClick={reconnect}>
              Reconnect
            </Button>
          )}
        </div>
      </div>

      {/* Filters and Search */}
      <div className="flex flex-col lg:flex-row lg:items-center gap-4">
        <div className="flex-1">
          <LogFilters filters={filters} onFiltersChange={setFilters} />
        </div>
        <div className="flex items-center gap-2">
          <LogSearch value={searchQuery} onChange={setSearchQuery} />
          <LogExport filters={filters} />
        </div>
      </div>

      {/* Log List */}
      <Card>
        <CardHeader className="pb-2">
          <CardTitle className="text-sm font-medium">Log Stream</CardTitle>
        </CardHeader>
        <CardContent className="p-0">
          <div
            ref={containerRef}
            className="h-[400px] overflow-y-auto relative"
            onScroll={handleScroll}
          >
            <div style={{ height: totalHeight, position: 'relative' }}>
              {virtualItems.map(({ item, index, style }) => (
                <div key={index} style={style}>
                  <LogEntry
                    log={item}
                    isExpanded={false}
                    isSelected={selectedLog?.timestamp === item.timestamp}
                    onToggleExpand={() => handleLogClick(item)}
                    searchQuery={searchQuery}
                  />
                </div>
              ))}
            </div>

            {filteredLogs.length === 0 && (
              <div className="absolute inset-0 flex items-center justify-center">
                <div className="text-center text-muted-foreground">
                  <p>No log entries to display</p>
                  <p className="text-sm">
                    {paused ? 'Log streaming is paused' : 'Waiting for new logs...'}
                  </p>
                </div>
              </div>
            )}
          </div>

          {/* Scroll to bottom button */}
          {!autoScroll && (
            <Button
              size="sm"
              className="absolute bottom-4 right-4 shadow-lg"
              onClick={handleScrollToBottom}
            >
              <ArrowDown className="h-4 w-4 mr-1" />
              Latest
            </Button>
          )}
        </CardContent>
      </Card>

      {/* Selected Log Details Panel */}
      {selectedLog && (
        <Card>
          <CardHeader className="pb-2">
            <div className="flex items-center justify-between">
              <CardTitle className="text-sm font-medium">Log Details</CardTitle>
              <Button
                variant="ghost"
                size="sm"
                onClick={() => setSelectedLog(null)}
              >
                <X className="h-4 w-4" />
              </Button>
            </div>
          </CardHeader>
          <CardContent className="space-y-3">
            <div className="grid grid-cols-2 gap-4 text-sm">
              <div>
                <span className="text-muted-foreground">Timestamp: </span>
                <span className="font-mono">
                  {format(new Date(selectedLog.timestamp), 'yyyy-MM-dd HH:mm:ss.SSS')}
                </span>
              </div>
              <div>
                <span className="text-muted-foreground">Level: </span>
                <Badge variant="outline" className="ml-1">{selectedLog.level}</Badge>
              </div>
              <div>
                <span className="text-muted-foreground">Component: </span>
                <span className="font-mono">{selectedLog.component}</span>
              </div>
              <div>
                <span className="text-muted-foreground">Thread: </span>
                <span className="font-mono">{selectedLog.thread}</span>
              </div>
            </div>

            <div>
              <span className="text-sm text-muted-foreground">Message:</span>
              <pre className="mt-1 p-3 bg-muted rounded text-sm font-mono whitespace-pre-wrap break-all">
                {selectedLog.message}
              </pre>
            </div>

            {selectedLog.exception && (
              <div>
                <span className="text-sm text-destructive font-medium">Exception:</span>
                <pre className="mt-1 p-3 bg-red-50 border border-red-100 rounded text-sm font-mono whitespace-pre-wrap break-all text-red-800">
                  {selectedLog.exception}
                </pre>
              </div>
            )}
          </CardContent>
        </Card>
      )}
    </div>
  );
}
