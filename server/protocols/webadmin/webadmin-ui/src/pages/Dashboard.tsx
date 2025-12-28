import { useMutation, useQueryClient } from '@tanstack/react-query';
import { StatsCards } from '@/components/dashboard/StatsCards';
import { QueueWidget } from '@/components/dashboard/QueueWidget';
import { HealthStatus } from '@/components/dashboard/HealthStatus';
import { CertWidget } from '@/components/dashboard/CertWidget';
import { ActivityChart } from '@/components/dashboard/ActivityChart';
import { TopSenders } from '@/components/dashboard/TopSenders';
import { ErrorSummary } from '@/components/dashboard/ErrorSummary';
import { useDashboardMetrics, useCertificateInfo, useAcmeStatus, triggerCertificateRenewal } from '@/api/dashboard';
import { useHealthCheck } from '@/api/health';
import { toast } from '@/hooks/useToast';
import { getErrorMessage } from '@/api/client';

export function Dashboard() {
  const queryClient = useQueryClient();

  const { data: dashboardData, isLoading: isDashboardLoading } = useDashboardMetrics();
  const { data: healthData, isLoading: isHealthLoading } = useHealthCheck();
  const { data: certData, isLoading: isCertLoading } = useCertificateInfo();
  const { data: acmeStatus, isLoading: isAcmeLoading } = useAcmeStatus();

  const renewMutation = useMutation({
    mutationFn: triggerCertificateRenewal,
    onSuccess: () => {
      toast({
        title: 'Renewal started',
        description: 'Certificate renewal has been initiated.',
        variant: 'success',
      });
      queryClient.invalidateQueries({ queryKey: ['certificate-info'] });
    },
    onError: (error) => {
      toast({
        title: 'Renewal failed',
        description: getErrorMessage(error),
        variant: 'destructive',
      });
    },
  });

  const handleRefreshQueue = () => {
    queryClient.invalidateQueries({ queryKey: ['dashboard-metrics'] });
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Dashboard</h1>
        <p className="text-muted-foreground">
          Overview of your mail server status and metrics.
        </p>
      </div>

      {/* Stats Cards */}
      <StatsCards data={dashboardData} isLoading={isDashboardLoading} />

      {/* Activity Chart - Full Width */}
      <ActivityChart />

      {/* Widgets Grid */}
      <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
        {/* Queue Widget */}
        <QueueWidget
          data={dashboardData?.queue}
          isLoading={isDashboardLoading}
          onRefresh={handleRefreshQueue}
        />

        {/* Health Status */}
        <HealthStatus
          data={healthData}
          isLoading={isHealthLoading}
        />

        {/* Certificate Widget */}
        <CertWidget
          certificate={certData}
          acmeStatus={acmeStatus}
          isLoading={isCertLoading || isAcmeLoading}
          onRenew={() => renewMutation.mutate()}
          isRenewing={renewMutation.isPending}
        />

        {/* Top Senders/Recipients */}
        <TopSenders />

        {/* Error Summary */}
        <ErrorSummary />
      </div>

      {/* Additional Info */}
      <div className="text-sm text-muted-foreground text-center pt-4">
        Data refreshes automatically every 30 seconds
      </div>
    </div>
  );
}
