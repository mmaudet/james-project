import { Server, RefreshCw, Cpu } from 'lucide-react';
import { Progress } from '@/components/ui/progress';
import { Skeleton } from '@/components/ui/skeleton';
import { SettingsCard } from './SettingsCard';
import { useServerInfo } from '@/api/settings';
import { formatBytes } from '@/lib/utils';
import { formatUptimeLong } from '@/api/settings';
import { format } from 'date-fns';

export function ServerInfo() {
  const { data, isLoading, refetch, isRefetching } = useServerInfo();

  if (isLoading) {
    return (
      <SettingsCard title="Server Information" icon={Server}>
        <div className="space-y-4">
          <Skeleton className="h-4 w-48" />
          <Skeleton className="h-4 w-64" />
          <Skeleton className="h-4 w-32" />
          <Skeleton className="h-8 w-full" />
        </div>
      </SettingsCard>
    );
  }

  if (!data) {
    return (
      <SettingsCard title="Server Information" icon={Server}>
        <p className="text-sm text-muted-foreground">
          Unable to load server information
        </p>
      </SettingsCard>
    );
  }

  const heapUsagePercent = (data.memory.heapUsed / data.memory.heapMax) * 100;

  return (
    <SettingsCard
      title="Server Information"
      description="Apache James mail server details"
      icon={Server}
      action={{
        label: isRefetching ? 'Refreshing...' : 'Refresh',
        onClick: () => refetch(),
        loading: isRefetching,
      }}
    >
      <div className="space-y-6">
        {/* Version Info */}
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className="text-sm text-muted-foreground">Version</label>
            <p className="font-medium">{data.version}</p>
          </div>
          <div>
            <label className="text-sm text-muted-foreground">Java Version</label>
            <p className="font-medium">{data.javaVersion}</p>
          </div>
          <div>
            <label className="text-sm text-muted-foreground">Hostname</label>
            <p className="font-medium font-mono text-sm">{data.hostname}</p>
          </div>
          <div>
            <label className="text-sm text-muted-foreground">Operating System</label>
            <p className="font-medium">
              {data.os.name} {data.os.version} ({data.os.arch})
            </p>
          </div>
        </div>

        {/* Uptime */}
        <div className="p-4 rounded-lg bg-muted/50">
          <div className="flex items-center gap-2 mb-2">
            <RefreshCw className="h-4 w-4 text-muted-foreground" />
            <label className="text-sm font-medium">Uptime</label>
          </div>
          <p className="text-lg font-semibold">{formatUptimeLong(data.uptime)}</p>
          <p className="text-sm text-muted-foreground">
            Started: {format(new Date(data.startTime), 'PPpp')}
          </p>
        </div>

        {/* Memory Usage */}
        <div className="space-y-4">
          <div className="flex items-center gap-2">
            <Cpu className="h-4 w-4 text-muted-foreground" />
            <label className="text-sm font-medium">Memory Usage</label>
          </div>

          {/* Heap Memory */}
          <div className="space-y-2">
            <div className="flex justify-between text-sm">
              <span className="text-muted-foreground">Heap Memory</span>
              <span className="font-medium">
                {formatBytes(data.memory.heapUsed)} / {formatBytes(data.memory.heapMax)}
              </span>
            </div>
            <Progress
              value={heapUsagePercent}
              variant={
                heapUsagePercent > 90
                  ? 'danger'
                  : heapUsagePercent > 70
                  ? 'warning'
                  : 'success'
              }
            />
            <p className="text-xs text-muted-foreground">
              {heapUsagePercent.toFixed(1)}% used
            </p>
          </div>

          {/* Non-Heap Memory */}
          <div className="flex justify-between text-sm p-2 rounded bg-muted/30">
            <span className="text-muted-foreground">Non-Heap Memory</span>
            <span className="font-medium">{formatBytes(data.memory.nonHeapUsed)}</span>
          </div>
        </div>
      </div>
    </SettingsCard>
  );
}
