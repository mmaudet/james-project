import { MailPlus, Clock, Activity, RefreshCw } from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Skeleton } from '@/components/ui/skeleton';
import { formatNumber } from '@/lib/utils';
import type { QueueStats } from '@/types';

interface QueueWidgetProps {
  data?: QueueStats;
  isLoading: boolean;
  onRefresh?: () => void;
}

export function QueueWidget({ data, isLoading, onRefresh }: QueueWidgetProps) {
  if (isLoading) {
    return (
      <Card>
        <CardHeader className="flex flex-row items-center justify-between space-y-0">
          <Skeleton className="h-5 w-24" />
          <Skeleton className="h-8 w-8" />
        </CardHeader>
        <CardContent className="space-y-4">
          {[1, 2, 3].map((i) => (
            <div key={i} className="flex items-center justify-between">
              <Skeleton className="h-4 w-24" />
              <Skeleton className="h-4 w-12" />
            </div>
          ))}
        </CardContent>
      </Card>
    );
  }

  const queueMetrics = [
    {
      label: 'Queue Size',
      value: data?.size ?? 0,
      icon: MailPlus,
      color: 'text-blue-600',
    },
    {
      label: 'Delayed',
      value: data?.delayed ?? 0,
      icon: Clock,
      color: 'text-orange-600',
    },
    {
      label: 'Processing Rate',
      value: data?.processingRate ?? 0,
      suffix: '/min',
      icon: Activity,
      color: 'text-green-600',
    },
  ];

  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between space-y-0">
        <CardTitle className="text-base font-semibold">Mail Queue</CardTitle>
        {onRefresh && (
          <Button
            variant="ghost"
            size="icon"
            onClick={onRefresh}
            aria-label="Refresh queue data"
          >
            <RefreshCw className="h-4 w-4" />
          </Button>
        )}
      </CardHeader>
      <CardContent className="space-y-4">
        {queueMetrics.map((metric) => (
          <div key={metric.label} className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <metric.icon className={`h-4 w-4 ${metric.color}`} />
              <span className="text-sm text-muted-foreground">{metric.label}</span>
            </div>
            <span className="font-medium">
              {formatNumber(metric.value)}
              {metric.suffix}
            </span>
          </div>
        ))}

        {(data?.size ?? 0) === 0 && (data?.delayed ?? 0) === 0 && (
          <p className="text-sm text-center text-muted-foreground py-2">
            Queue is empty
          </p>
        )}
      </CardContent>
    </Card>
  );
}
