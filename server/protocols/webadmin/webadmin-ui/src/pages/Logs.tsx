import { LogViewer } from '@/components/logs/LogViewer';

export function Logs() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Logs</h1>
        <p className="text-muted-foreground">
          Real-time log streaming and historical log viewer.
        </p>
      </div>

      <LogViewer />
    </div>
  );
}
