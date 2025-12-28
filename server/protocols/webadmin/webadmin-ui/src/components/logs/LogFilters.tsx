import { Filter, X } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Select, SelectOption } from '@/components/ui/select';
import type { LogFilters as LogFiltersType, LogLevel } from '@/types';

interface LogFiltersProps {
  filters: LogFiltersType;
  onFiltersChange: (filters: LogFiltersType) => void;
}

const LOG_LEVELS: LogLevel[] = ['TRACE', 'DEBUG', 'INFO', 'WARN', 'ERROR'];

const TIME_RANGES = [
  { value: '', label: 'All Time' },
  { value: '1h', label: 'Last 1 Hour' },
  { value: '6h', label: 'Last 6 Hours' },
  { value: '24h', label: 'Last 24 Hours' },
  { value: '7d', label: 'Last 7 Days' },
];

const COMPONENTS = [
  { value: '', label: 'All Components' },
  { value: 'smtp', label: 'SMTP' },
  { value: 'imap', label: 'IMAP' },
  { value: 'jmap', label: 'JMAP' },
  { value: 'acme', label: 'ACME' },
  { value: 'oauth', label: 'OAuth' },
  { value: 'webadmin', label: 'WebAdmin' },
  { value: 'mailbox', label: 'Mailbox' },
  { value: 'queue', label: 'Queue' },
];

function getTimeRangeSince(range: string): string | undefined {
  if (!range) return undefined;

  const now = new Date();
  const multipliers: Record<string, number> = {
    h: 60 * 60 * 1000,
    d: 24 * 60 * 60 * 1000,
  };

  const match = range.match(/^(\d+)([hd])$/);
  if (match) {
    const [, value, unit] = match;
    const ms = parseInt(value, 10) * multipliers[unit];
    return new Date(now.getTime() - ms).toISOString();
  }

  return undefined;
}

export function LogFilters({ filters, onFiltersChange }: LogFiltersProps) {
  const hasActiveFilters = filters.level || filters.component || filters.since;

  const clearFilters = () => {
    onFiltersChange({});
  };

  const handleTimeRangeChange = (range: string) => {
    onFiltersChange({
      ...filters,
      since: getTimeRangeSince(range),
    });
  };

  return (
    <div className="flex flex-wrap items-center gap-3 p-3 rounded-lg border bg-card">
      <div className="flex items-center gap-2 text-sm font-medium text-muted-foreground">
        <Filter className="h-4 w-4" />
        Filters:
      </div>

      {/* Level Filter */}
      <Select
        value={filters.level ?? ''}
        onChange={(e) =>
          onFiltersChange({
            ...filters,
            level: e.target.value as LogLevel | undefined || undefined,
          })
        }
        className="w-32"
        aria-label="Filter by log level"
      >
        <SelectOption value="">All Levels</SelectOption>
        {LOG_LEVELS.map((level) => (
          <SelectOption key={level} value={level}>
            {level}
          </SelectOption>
        ))}
      </Select>

      {/* Component Filter */}
      <Select
        value={filters.component ?? ''}
        onChange={(e) =>
          onFiltersChange({
            ...filters,
            component: e.target.value || undefined,
          })
        }
        className="w-40"
        aria-label="Filter by component"
      >
        {COMPONENTS.map((comp) => (
          <SelectOption key={comp.value} value={comp.value}>
            {comp.label}
          </SelectOption>
        ))}
      </Select>

      {/* Time Range Filter */}
      <Select
        value=""
        onChange={(e) => handleTimeRangeChange(e.target.value)}
        className="w-36"
        aria-label="Filter by time range"
      >
        {TIME_RANGES.map((range) => (
          <SelectOption key={range.value} value={range.value}>
            {range.label}
          </SelectOption>
        ))}
      </Select>

      {/* Clear Filters */}
      {hasActiveFilters && (
        <Button variant="ghost" size="sm" onClick={clearFilters}>
          <X className="h-3 w-3 mr-1" />
          Clear
        </Button>
      )}
    </div>
  );
}
