import { QueueList } from '@/components/queues/QueueList';

export function Queues() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Mail Queues</h1>
        <p className="text-muted-foreground">
          Monitor and manage mail queues and pending deliveries.
        </p>
      </div>

      <QueueList />
    </div>
  );
}
