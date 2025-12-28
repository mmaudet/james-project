import { Mail, Inbox, AlertTriangle, Database } from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';
import { formatNumber, formatBytes } from '@/lib/utils';
import type { DashboardMetrics } from '@/types';

interface StatsCardsProps {
  data?: DashboardMetrics;
  isLoading: boolean;
}

export function StatsCards({ data, isLoading }: StatsCardsProps) {
  const stats = [
    {
      title: 'Emails Sent (24h)',
      value: data?.email?.sent24h ?? 0,
      icon: Mail,
      format: formatNumber,
      color: 'text-blue-600',
      bgColor: 'bg-blue-100',
    },
    {
      title: 'Emails Received (24h)',
      value: data?.email?.received24h ?? 0,
      icon: Inbox,
      format: formatNumber,
      color: 'text-green-600',
      bgColor: 'bg-green-100',
    },
    {
      title: 'Bounced (24h)',
      value: data?.email?.bounced24h ?? 0,
      icon: AlertTriangle,
      format: formatNumber,
      color: 'text-orange-600',
      bgColor: 'bg-orange-100',
    },
    {
      title: 'Total Storage',
      value: data?.storage?.totalSizeBytes ?? 0,
      icon: Database,
      format: formatBytes,
      color: 'text-purple-600',
      bgColor: 'bg-purple-100',
    },
  ];

  if (isLoading) {
    return (
      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
        {[1, 2, 3, 4].map((i) => (
          <Card key={i}>
            <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
              <Skeleton className="h-4 w-24" />
              <Skeleton className="h-8 w-8 rounded-full" />
            </CardHeader>
            <CardContent>
              <Skeleton className="h-8 w-16" />
              <Skeleton className="h-3 w-20 mt-2" />
            </CardContent>
          </Card>
        ))}
      </div>
    );
  }

  return (
    <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
      {stats.map((stat) => (
        <Card key={stat.title}>
          <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
            <CardTitle className="text-sm font-medium text-muted-foreground">
              {stat.title}
            </CardTitle>
            <div className={`p-2 rounded-full ${stat.bgColor}`}>
              <stat.icon className={`h-4 w-4 ${stat.color}`} />
            </div>
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">{stat.format(stat.value)}</div>
            {stat.title === 'Total Storage' && data?.storage && (
              <p className="text-xs text-muted-foreground mt-1">
                {formatNumber(data.storage.totalMessages)} messages in{' '}
                {formatNumber(data.storage.totalMailboxes)} mailboxes
              </p>
            )}
          </CardContent>
        </Card>
      ))}
    </div>
  );
}
