import { ChevronDown, ChevronRight } from 'lucide-react';
import { Badge } from '@/components/ui/badge';
import { cn } from '@/lib/utils';
import { format } from 'date-fns';
import type { LogEntry as LogEntryType } from '@/types';

interface LogEntryProps {
  log: LogEntryType;
  isExpanded: boolean;
  onToggleExpand: () => void;
  searchQuery?: string;
}

function getLevelStyles(level: string): { badge: string; row: string } {
  switch (level) {
    case 'ERROR':
      return {
        badge: 'bg-red-100 text-red-800 border-red-200',
        row: 'bg-red-50 hover:bg-red-100/50',
      };
    case 'WARN':
      return {
        badge: 'bg-yellow-100 text-yellow-800 border-yellow-200',
        row: 'bg-yellow-50 hover:bg-yellow-100/50',
      };
    case 'INFO':
      return {
        badge: 'bg-blue-100 text-blue-800 border-blue-200',
        row: 'hover:bg-muted/50',
      };
    case 'DEBUG':
      return {
        badge: 'bg-gray-100 text-gray-600 border-gray-200',
        row: 'text-muted-foreground hover:bg-muted/50',
      };
    case 'TRACE':
      return {
        badge: 'bg-gray-50 text-gray-400 border-gray-100',
        row: 'text-muted-foreground/70 hover:bg-muted/30',
      };
    default:
      return {
        badge: 'bg-gray-100 text-gray-600',
        row: 'hover:bg-muted/50',
      };
  }
}

function highlightText(text: string, query: string): React.ReactNode {
  if (!query) return text;

  const parts = text.split(new RegExp(`(${query})`, 'gi'));
  return parts.map((part, index) =>
    part.toLowerCase() === query.toLowerCase() ? (
      <mark key={index} className="bg-yellow-200 px-0.5 rounded">
        {part}
      </mark>
    ) : (
      part
    )
  );
}

export function LogEntry({ log, isExpanded, onToggleExpand, searchQuery = '' }: LogEntryProps) {
  const styles = getLevelStyles(log.level);
  const hasException = !!log.exception;

  return (
    <div
      className={cn(
        'border-b cursor-pointer transition-colors',
        styles.row,
        isExpanded && 'bg-muted/30'
      )}
      onClick={onToggleExpand}
    >
      <div className="flex items-center gap-2 px-3 py-2 min-h-[48px]">
        {/* Expand Icon */}
        <div className="flex-shrink-0 w-4">
          {(hasException || log.message.length > 100) && (
            isExpanded ? (
              <ChevronDown className="h-4 w-4 text-muted-foreground" />
            ) : (
              <ChevronRight className="h-4 w-4 text-muted-foreground" />
            )
          )}
        </div>

        {/* Timestamp */}
        <span className="flex-shrink-0 text-xs text-muted-foreground font-mono w-20 hidden sm:block">
          {format(new Date(log.timestamp), 'HH:mm:ss')}
        </span>

        {/* Level Badge */}
        <Badge
          variant="outline"
          className={cn('flex-shrink-0 text-xs font-medium w-14 justify-center', styles.badge)}
        >
          {log.level}
        </Badge>

        {/* Component */}
        <span className="flex-shrink-0 text-xs text-muted-foreground font-mono w-20 hidden md:block truncate">
          [{highlightText(log.component, searchQuery)}]
        </span>

        {/* Message */}
        <span className={cn('flex-1 text-sm truncate', isExpanded && 'whitespace-normal')}>
          {highlightText(log.message, searchQuery)}
        </span>

        {/* Exception Indicator */}
        {hasException && !isExpanded && (
          <Badge variant="error" className="flex-shrink-0 text-xs">
            Exception
          </Badge>
        )}
      </div>

      {/* Expanded Content */}
      {isExpanded && (
        <div className="px-3 pb-3 space-y-3">
          {/* Full Timestamp */}
          <div className="text-xs">
            <span className="text-muted-foreground">Timestamp: </span>
            <span className="font-mono">{format(new Date(log.timestamp), 'yyyy-MM-dd HH:mm:ss.SSS')}</span>
          </div>

          {/* Thread */}
          <div className="text-xs">
            <span className="text-muted-foreground">Thread: </span>
            <span className="font-mono">{log.thread}</span>
          </div>

          {/* Full Message */}
          <div className="text-xs">
            <span className="text-muted-foreground">Message: </span>
            <pre className="mt-1 p-2 bg-muted rounded text-xs font-mono whitespace-pre-wrap break-all">
              {highlightText(log.message, searchQuery)}
            </pre>
          </div>

          {/* Exception */}
          {log.exception && (
            <div className="text-xs">
              <span className="text-destructive font-medium">Exception: </span>
              <pre className="mt-1 p-2 bg-red-50 border border-red-100 rounded text-xs font-mono whitespace-pre-wrap break-all text-red-800">
                {log.exception}
              </pre>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
