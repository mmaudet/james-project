import { X, Filter } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';

interface QueueFiltersState {
  delayed: boolean | undefined;
  sender: string;
  recipient: string;
}

interface QueueFiltersProps {
  filters: QueueFiltersState;
  onFiltersChange: (filters: QueueFiltersState) => void;
}

export function QueueFilters({ filters, onFiltersChange }: QueueFiltersProps) {
  const hasActiveFilters = filters.delayed !== undefined || filters.sender || filters.recipient;

  const clearFilters = () => {
    onFiltersChange({
      delayed: undefined,
      sender: '',
      recipient: '',
    });
  };

  return (
    <div className="flex flex-col gap-3 p-4 rounded-lg border bg-card">
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-2 text-sm font-medium">
          <Filter className="h-4 w-4" />
          Filters
        </div>
        {hasActiveFilters && (
          <Button variant="ghost" size="sm" onClick={clearFilters}>
            <X className="h-3 w-3 mr-1" />
            Clear all
          </Button>
        )}
      </div>

      <div className="flex flex-wrap gap-4">
        {/* Delayed Filter */}
        <div className="flex items-center gap-2">
          <span className="text-sm text-muted-foreground">Status:</span>
          <div className="flex gap-1">
            <Badge
              variant={filters.delayed === undefined ? 'default' : 'outline'}
              className="cursor-pointer"
              onClick={() => onFiltersChange({ ...filters, delayed: undefined })}
            >
              All
            </Badge>
            <Badge
              variant={filters.delayed === false ? 'default' : 'outline'}
              className="cursor-pointer"
              onClick={() => onFiltersChange({ ...filters, delayed: false })}
            >
              Ready
            </Badge>
            <Badge
              variant={filters.delayed === true ? 'default' : 'outline'}
              className="cursor-pointer"
              onClick={() => onFiltersChange({ ...filters, delayed: true })}
            >
              Delayed
            </Badge>
          </div>
        </div>

        {/* Sender Filter */}
        <div className="flex items-center gap-2 flex-1 min-w-[200px]">
          <span className="text-sm text-muted-foreground whitespace-nowrap">Sender:</span>
          <Input
            placeholder="Filter by sender..."
            value={filters.sender}
            onChange={(e) => onFiltersChange({ ...filters, sender: e.target.value })}
            className="h-8"
            aria-label="Filter by sender"
          />
        </div>

        {/* Recipient Filter */}
        <div className="flex items-center gap-2 flex-1 min-w-[200px]">
          <span className="text-sm text-muted-foreground whitespace-nowrap">Recipient:</span>
          <Input
            placeholder="Filter by recipient..."
            value={filters.recipient}
            onChange={(e) => onFiltersChange({ ...filters, recipient: e.target.value })}
            className="h-8"
            aria-label="Filter by recipient"
          />
        </div>
      </div>
    </div>
  );
}
