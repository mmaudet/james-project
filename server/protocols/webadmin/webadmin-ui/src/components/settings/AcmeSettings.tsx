import { Shield, RefreshCw, AlertTriangle, CheckCircle, Loader2 } from 'lucide-react';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Progress } from '@/components/ui/progress';
import { Skeleton } from '@/components/ui/skeleton';
import { SettingsCard } from './SettingsCard';
import { useAcmeStatus, useCertificateInfo, useTriggerAcmeRenewal } from '@/api/settings';
import { toast } from '@/hooks/useToast';
import { getErrorMessage } from '@/api/client';
import { format, formatDistanceToNow } from 'date-fns';

export function AcmeSettings() {
  const { data: acmeStatus, isLoading: acmeLoading } = useAcmeStatus();
  const { data: certInfo, isLoading: certLoading } = useCertificateInfo();
  const renewMutation = useTriggerAcmeRenewal();

  const isLoading = acmeLoading || certLoading;

  const handleRenew = async () => {
    try {
      await renewMutation.mutateAsync();
      toast({
        title: 'Renewal initiated',
        description: 'Certificate renewal has been started.',
        variant: 'success',
      });
    } catch (error) {
      toast({
        title: 'Renewal failed',
        description: getErrorMessage(error),
        variant: 'destructive',
      });
    }
  };

  if (isLoading) {
    return (
      <SettingsCard title="ACME / TLS Certificates" icon={Shield}>
        <div className="space-y-4">
          <Skeleton className="h-4 w-48" />
          <Skeleton className="h-4 w-64" />
          <Skeleton className="h-8 w-full" />
        </div>
      </SettingsCard>
    );
  }

  const isEnabled = acmeStatus?.enabled ?? false;

  return (
    <SettingsCard
      title="ACME / TLS Certificates"
      description="Automatic certificate management"
      icon={Shield}
      status={{ enabled: isEnabled }}
    >
      {!isEnabled || !acmeStatus ? (
        <p className="text-sm text-muted-foreground">
          ACME is not enabled. Configure it in your server settings to enable
          automatic TLS certificate management.
        </p>
      ) : (
        <div className="space-y-6">
          {/* Domain Info */}
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="text-sm text-muted-foreground">Primary Domain</label>
              <p className="font-medium font-mono text-sm">{acmeStatus.domain ?? 'N/A'}</p>
            </div>
            <div>
              <label className="text-sm text-muted-foreground">Provider</label>
              <p className="font-medium capitalize">{acmeStatus.provider ?? 'N/A'}</p>
            </div>
            {acmeStatus.additionalDomains && acmeStatus.additionalDomains.length > 0 && (
              <div className="sm:col-span-2">
                <label className="text-sm text-muted-foreground">Additional Domains</label>
                <div className="flex flex-wrap gap-1 mt-1">
                  {acmeStatus.additionalDomains.map((domain) => (
                    <Badge key={domain} variant="outline" className="font-mono text-xs">
                      {domain}
                    </Badge>
                  ))}
                </div>
              </div>
            )}
          </div>

          {/* Certificate Status */}
          {certInfo && (
            <div className="p-4 rounded-lg bg-muted/50 space-y-4">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  {certInfo.isExpired ? (
                    <AlertTriangle className="h-5 w-5 text-destructive" />
                  ) : certInfo.needsRenewal ? (
                    <AlertTriangle className="h-5 w-5 text-yellow-600" />
                  ) : (
                    <CheckCircle className="h-5 w-5 text-green-600" />
                  )}
                  <span className="font-medium">Certificate Status</span>
                </div>
                <Badge
                  variant={
                    certInfo.isExpired
                      ? 'error'
                      : certInfo.needsRenewal
                      ? 'warning'
                      : 'success'
                  }
                >
                  {certInfo.isExpired
                    ? 'Expired'
                    : certInfo.needsRenewal
                    ? 'Renewal Needed'
                    : 'Valid'}
                </Badge>
              </div>

              <div className="space-y-2">
                <div className="flex justify-between text-sm">
                  <span className="text-muted-foreground">Days until expiry</span>
                  <span className="font-medium">{certInfo.daysUntilExpiry} days</span>
                </div>
                <Progress
                  value={Math.max(0, Math.min(100, 100 - (certInfo.daysUntilExpiry / 90) * 100))}
                  variant={
                    certInfo.daysUntilExpiry < 7
                      ? 'danger'
                      : certInfo.daysUntilExpiry < 30
                      ? 'warning'
                      : 'success'
                  }
                />
              </div>

              <div className="grid gap-2 text-sm">
                <div className="flex justify-between">
                  <span className="text-muted-foreground">Issuer</span>
                  <span className="font-medium">{certInfo.issuer}</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-muted-foreground">Valid From</span>
                  <span className="font-medium">{format(new Date(certInfo.notBefore), 'PP')}</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-muted-foreground">Expires</span>
                  <span className="font-medium">
                    {format(new Date(certInfo.notAfter), 'PP')} (
                    {formatDistanceToNow(new Date(certInfo.notAfter), { addSuffix: true })})
                  </span>
                </div>
              </div>

              {/* Renew Button */}
              <Button
                variant={certInfo.needsRenewal ? 'default' : 'outline'}
                className="w-full"
                onClick={handleRenew}
                disabled={renewMutation.isPending}
              >
                {renewMutation.isPending ? (
                  <Loader2 className="h-4 w-4 mr-2 animate-spin" />
                ) : (
                  <RefreshCw className="h-4 w-4 mr-2" />
                )}
                {certInfo.needsRenewal ? 'Renew Now' : 'Force Renewal'}
              </Button>
            </div>
          )}

          {/* Renewal Schedule */}
          {acmeStatus.renewalEnabled && (
            <div className="text-sm text-muted-foreground">
              <p>Auto-renewal: {acmeStatus.renewalSchedule || 'Daily'}</p>
              {acmeStatus.lastRenewalCheck && (
                <p>
                  Last check: {formatDistanceToNow(new Date(acmeStatus.lastRenewalCheck), { addSuffix: true })}
                </p>
              )}
              {acmeStatus.nextRenewalCheck && (
                <p>
                  Next check: {formatDistanceToNow(new Date(acmeStatus.nextRenewalCheck), { addSuffix: true })}
                </p>
              )}
            </div>
          )}
        </div>
      )}
    </SettingsCard>
  );
}
