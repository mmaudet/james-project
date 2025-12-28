import { useState } from 'react';
import { CheckCircle, AlertCircle, XCircle, ChevronDown, ChevronUp } from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Skeleton } from '@/components/ui/skeleton';
import { cn } from '@/lib/utils';
import type { HealthCheckResponse } from '@/types';

interface HealthStatusProps {
  data?: HealthCheckResponse;
  isLoading: boolean;
}

const statusConfig = {
  healthy: {
    icon: CheckCircle,
    color: 'text-green-600',
    bgColor: 'bg-green-100',
    label: 'Healthy',
    variant: 'success' as const,
  },
  degraded: {
    icon: AlertCircle,
    color: 'text-yellow-600',
    bgColor: 'bg-yellow-100',
    label: 'Degraded',
    variant: 'warning' as const,
  },
  unhealthy: {
    icon: XCircle,
    color: 'text-red-600',
    bgColor: 'bg-red-100',
    label: 'Unhealthy',
    variant: 'error' as const,
  },
};

export function HealthStatus({ data, isLoading }: HealthStatusProps) {
  const [expanded, setExpanded] = useState(false);

  if (isLoading) {
    return (
      <Card>
        <CardHeader className="flex flex-row items-center justify-between space-y-0">
          <Skeleton className="h-5 w-28" />
          <Skeleton className="h-6 w-20 rounded-full" />
        </CardHeader>
        <CardContent>
          <Skeleton className="h-4 w-full" />
          <Skeleton className="h-4 w-3/4 mt-2" />
        </CardContent>
      </Card>
    );
  }

  const status = data?.status ?? 'healthy';
  const config = statusConfig[status];
  const StatusIcon = config.icon;
  const checks = data?.checks ?? [];
  const unhealthyChecks = checks.filter((c) => c.status !== 'healthy');

  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between space-y-0">
        <CardTitle className="text-base font-semibold">System Health</CardTitle>
        <Badge variant={config.variant}>
          <StatusIcon className="h-3 w-3 mr-1" />
          {config.label}
        </Badge>
      </CardHeader>
      <CardContent className="space-y-3">
        <div className="flex items-center gap-2">
          <div className={cn('p-2 rounded-full', config.bgColor)}>
            <StatusIcon className={cn('h-5 w-5', config.color)} />
          </div>
          <div>
            <p className="text-sm font-medium">
              {checks.length} health checks
            </p>
            <p className="text-xs text-muted-foreground">
              {unhealthyChecks.length > 0
                ? `${unhealthyChecks.length} issue(s) detected`
                : 'All systems operational'}
            </p>
          </div>
        </div>

        {checks.length > 0 && (
          <Button
            variant="ghost"
            size="sm"
            className="w-full justify-between"
            onClick={() => setExpanded(!expanded)}
          >
            <span>View details</span>
            {expanded ? (
              <ChevronUp className="h-4 w-4" />
            ) : (
              <ChevronDown className="h-4 w-4" />
            )}
          </Button>
        )}

        {expanded && (
          <div className="space-y-2 pt-2 border-t">
            {checks.map((check) => {
              const checkConfig = statusConfig[check.status];
              const CheckIcon = checkConfig.icon;
              return (
                <div
                  key={check.componentName}
                  className="flex items-start gap-2 text-sm"
                >
                  <CheckIcon
                    className={cn('h-4 w-4 mt-0.5', checkConfig.color)}
                  />
                  <div className="flex-1">
                    <p className="font-medium">{check.componentName}</p>
                    {check.cause && (
                      <p className="text-xs text-muted-foreground">{check.cause}</p>
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </CardContent>
    </Card>
  );
}
