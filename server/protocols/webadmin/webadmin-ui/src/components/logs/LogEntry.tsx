import { Badge } from '@/components/ui/badge';
import { cn } from '@/lib/utils';
import { format } from 'date-fns';
import type { LogEntry as LogEntryType } from '@/types';

interface LogEntryProps {
  log: LogEntryType;
  isExpanded: boolean;
  isSelected?: boolean;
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

export function LogEntry({ log, isSelected = false, onToggleExpand, searchQuery = '' }: LogEntryProps) {
  const styles = getLevelStyles(log.level);
  const hasException = !!log.exception;

  return (
    <div
      className={cn(
        'border-b cursor-pointer transition-colors h-full',
        styles.row,
        isSelected && 'bg-primary/10 border-l-2 border-l-primary'
      )}
      onClick={onToggleExpand}
    >
      <div className="flex items-center gap-2 px-3 py-2 h-full">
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
        <span className="flex-1 text-sm truncate">
          {highlightText(log.message, searchQuery)}
        </span>

        {/* Exception Indicator */}
        {hasException && (
          <Badge variant="destructive" className="flex-shrink-0 text-xs">
            Exception
          </Badge>
        )}
      </div>
    </div>
  );
}
