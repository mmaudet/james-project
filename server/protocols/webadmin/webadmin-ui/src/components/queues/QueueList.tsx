import { useState } from 'react';
import { Mail, RefreshCw, Inbox } from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Select, SelectOption } from '@/components/ui/select';
import { Skeleton } from '@/components/ui/skeleton';
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';
import { Checkbox } from '@/components/ui/checkbox';
import { QueueFilters } from './QueueFilters';
import { MailDetail } from './MailDetail';
import { BulkActions } from './BulkActions';
import { useQueues, useQueueDetails, useQueueMails } from '@/api/queues';
import { formatDistanceToNow } from 'date-fns';
import type { QueueMail } from '@/types';

interface QueueFiltersState {
  delayed: boolean | undefined;
  sender: string;
  recipient: string;
}

export function QueueList() {
  const [selectedQueue, setSelectedQueue] = useState<string | null>(null);
  const [selectedMails, setSelectedMails] = useState<Set<string>>(new Set());
  const [detailMail, setDetailMail] = useState<QueueMail | null>(null);
  const [filters, setFilters] = useState<QueueFiltersState>({
    delayed: undefined,
    sender: '',
    recipient: '',
  });

  const { data: queues, isLoading: queuesLoading } = useQueues();
  const { data: queueDetails, isLoading: detailsLoading, refetch: refetchDetails } = useQueueDetails(selectedQueue);
  const { data: mails, isLoading: mailsLoading, refetch: refetchMails } = useQueueMails(
    selectedQueue,
    { delayed: filters.delayed, limit: 100 }
  );

  // Auto-select first queue
  if (queues && queues.length > 0 && !selectedQueue) {
    setSelectedQueue(queues[0]);
  }

  const filteredMails = mails?.filter((mail) => {
    if (filters.sender && !mail.sender.toLowerCase().includes(filters.sender.toLowerCase())) {
      return false;
    }
    if (filters.recipient) {
      const hasMatchingRecipient = mail.recipients.some((r) =>
        r.toLowerCase().includes(filters.recipient.toLowerCase())
      );
      if (!hasMatchingRecipient) return false;
    }
    return true;
  }) ?? [];

  const handleSelectAll = () => {
    if (selectedMails.size === filteredMails.length) {
      setSelectedMails(new Set());
    } else {
      setSelectedMails(new Set(filteredMails.map((m) => m.name)));
    }
  };

  const handleSelectMail = (mailName: string) => {
    const newSelection = new Set(selectedMails);
    if (newSelection.has(mailName)) {
      newSelection.delete(mailName);
    } else {
      newSelection.add(mailName);
    }
    setSelectedMails(newSelection);
  };

  const handleRefresh = () => {
    refetchDetails();
    refetchMails();
  };

  const handleClearSelection = () => {
    setSelectedMails(new Set());
  };

  if (queuesLoading) {
    return (
      <div className="space-y-4">
        <Skeleton className="h-10 w-64" />
        <Skeleton className="h-64 w-full" />
      </div>
    );
  }

  return (
    <div className="space-y-4">
      {/* Queue Selector */}
      <div className="flex flex-col sm:flex-row gap-4 items-start sm:items-center justify-between">
        <div className="flex items-center gap-4">
          <Select
            value={selectedQueue ?? ''}
            onChange={(e) => {
              setSelectedQueue(e.target.value);
              setSelectedMails(new Set());
            }}
            className="w-48"
            aria-label="Select mail queue"
          >
            {queues?.map((queue) => (
              <SelectOption key={queue} value={queue}>
                {queue}
              </SelectOption>
            ))}
          </Select>

          {queueDetails && (
            <Badge variant="secondary" className="text-base">
              <Inbox className="h-4 w-4 mr-1" />
              {queueDetails.size} {queueDetails.size === 1 ? 'mail' : 'mails'}
            </Badge>
          )}
        </div>

        <Button variant="outline" onClick={handleRefresh}>
          <RefreshCw className="h-4 w-4 mr-2" />
          Refresh
        </Button>
      </div>

      {/* Filters */}
      <QueueFilters
        filters={filters}
        onFiltersChange={setFilters}
      />

      {/* Bulk Actions */}
      {selectedMails.size > 0 && selectedQueue && (
        <BulkActions
          queueName={selectedQueue}
          selectedCount={selectedMails.size}
          selectedMails={Array.from(selectedMails)}
          hasDelayed={filteredMails.some(
            (m) => selectedMails.has(m.name) && m.nextDelivery
          )}
          onClearSelection={handleClearSelection}
          onActionComplete={handleRefresh}
        />
      )}

      {/* Mail List */}
      <Card>
        <CardHeader className="pb-2">
          <CardTitle className="text-sm font-medium flex items-center gap-2">
            <Mail className="h-4 w-4" />
            Queue Contents
          </CardTitle>
        </CardHeader>
        <CardContent>
          {mailsLoading || detailsLoading ? (
            <div className="space-y-2">
              {[1, 2, 3, 4, 5].map((i) => (
                <Skeleton key={i} className="h-12 w-full" />
              ))}
            </div>
          ) : filteredMails.length === 0 ? (
            <div className="flex flex-col items-center justify-center py-12 text-center">
              <Inbox className="h-12 w-12 text-muted-foreground mb-4" />
              <h3 className="text-lg font-medium">Queue is empty</h3>
              <p className="text-sm text-muted-foreground mt-1">
                No mails currently waiting in this queue
              </p>
            </div>
          ) : (
            <div className="rounded-lg border overflow-hidden">
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead className="w-10">
                      <Checkbox
                        checked={selectedMails.size === filteredMails.length && filteredMails.length > 0}
                        indeterminate={selectedMails.size > 0 && selectedMails.size < filteredMails.length}
                        onChange={handleSelectAll}
                        aria-label="Select all mails"
                      />
                    </TableHead>
                    <TableHead>Name</TableHead>
                    <TableHead className="hidden md:table-cell">Sender</TableHead>
                    <TableHead className="hidden lg:table-cell">Recipients</TableHead>
                    <TableHead>Status</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {filteredMails.map((mail) => (
                    <TableRow
                      key={mail.name}
                      className="cursor-pointer"
                      onClick={() => setDetailMail(mail)}
                    >
                      <TableCell onClick={(e) => e.stopPropagation()}>
                        <Checkbox
                          checked={selectedMails.has(mail.name)}
                          onChange={() => handleSelectMail(mail.name)}
                          aria-label={`Select mail ${mail.name}`}
                        />
                      </TableCell>
                      <TableCell>
                        <span className="font-mono text-sm">{mail.name}</span>
                      </TableCell>
                      <TableCell className="hidden md:table-cell">
                        <span className="text-sm">{mail.sender}</span>
                      </TableCell>
                      <TableCell className="hidden lg:table-cell">
                        <div className="flex flex-wrap gap-1">
                          {mail.recipients.slice(0, 2).map((recipient) => (
                            <Badge key={recipient} variant="outline" className="text-xs">
                              {recipient}
                            </Badge>
                          ))}
                          {mail.recipients.length > 2 && (
                            <Badge variant="secondary" className="text-xs">
                              +{mail.recipients.length - 2}
                            </Badge>
                          )}
                        </div>
                      </TableCell>
                      <TableCell>
                        {mail.nextDelivery ? (
                          <Badge variant="warning" className="text-xs">
                            Delayed: {formatDistanceToNow(new Date(mail.nextDelivery), { addSuffix: true })}
                          </Badge>
                        ) : (
                          <Badge variant="success" className="text-xs">
                            Ready
                          </Badge>
                        )}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </div>
          )}
        </CardContent>
      </Card>

      {/* Mail Detail Panel */}
      <MailDetail
        mail={detailMail}
        queueName={selectedQueue}
        onClose={() => setDetailMail(null)}
        onActionComplete={handleRefresh}
      />
    </div>
  );
}
