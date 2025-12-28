import { Shield, ShieldAlert, ShieldX, RefreshCw, AlertCircle } from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Skeleton } from '@/components/ui/skeleton';
import { cn } from '@/lib/utils';
import type { CertificateInfo, AcmeStatus } from '@/types';

interface CertWidgetProps {
  certificate?: CertificateInfo;
  acmeStatus?: AcmeStatus;
  isLoading: boolean;
  onRenew?: () => void;
  isRenewing?: boolean;
}

export function CertWidget({
  certificate,
  acmeStatus,
  isLoading,
  onRenew,
  isRenewing = false,
}: CertWidgetProps) {
  if (isLoading) {
    return (
      <Card>
        <CardHeader className="flex flex-row items-center justify-between space-y-0">
          <Skeleton className="h-5 w-32" />
          <Skeleton className="h-8 w-8 rounded-full" />
        </CardHeader>
        <CardContent className="space-y-3">
          <Skeleton className="h-4 w-full" />
          <Skeleton className="h-4 w-2/3" />
          <Skeleton className="h-8 w-24" />
        </CardContent>
      </Card>
    );
  }

  // ACME not enabled
  if (!acmeStatus?.enabled) {
    return (
      <Card>
        <CardHeader className="flex flex-row items-center justify-between space-y-0">
          <CardTitle className="text-base font-semibold">
            TLS Certificate
          </CardTitle>
          <div className="p-2 rounded-full bg-gray-100">
            <AlertCircle className="h-4 w-4 text-gray-600" />
          </div>
        </CardHeader>
        <CardContent>
          <p className="text-sm text-muted-foreground">
            ACME certificate management is not enabled.
          </p>
          <p className="text-xs text-muted-foreground mt-2">
            Configure ACME in your server settings to enable automatic certificate management.
          </p>
        </CardContent>
      </Card>
    );
  }

  // No certificate yet
  if (!certificate) {
    return (
      <Card>
        <CardHeader className="flex flex-row items-center justify-between space-y-0">
          <CardTitle className="text-base font-semibold">
            TLS Certificate
          </CardTitle>
          <Badge variant="warning">No Certificate</Badge>
        </CardHeader>
        <CardContent className="space-y-3">
          <p className="text-sm text-muted-foreground">
            No TLS certificate has been issued yet.
          </p>
          {onRenew && (
            <Button
              size="sm"
              onClick={onRenew}
              disabled={isRenewing}
            >
              {isRenewing && <RefreshCw className="h-4 w-4 mr-2 animate-spin" />}
              Request Certificate
            </Button>
          )}
        </CardContent>
      </Card>
    );
  }

  const daysUntilExpiry = certificate.daysUntilExpiry;
  const isExpired = certificate.isExpired;
  const needsRenewal = certificate.needsRenewal || daysUntilExpiry < 30;

  let statusIcon = Shield;
  let statusColor = 'text-green-600';
  let statusBgColor = 'bg-green-100';
  let statusLabel = 'Valid';
  let badgeVariant: 'success' | 'warning' | 'error' = 'success';

  if (isExpired) {
    statusIcon = ShieldX;
    statusColor = 'text-red-600';
    statusBgColor = 'bg-red-100';
    statusLabel = 'Expired';
    badgeVariant = 'error';
  } else if (needsRenewal) {
    statusIcon = ShieldAlert;
    statusColor = 'text-yellow-600';
    statusBgColor = 'bg-yellow-100';
    statusLabel = `${daysUntilExpiry} days left`;
    badgeVariant = 'warning';
  }

  const StatusIcon = statusIcon;

  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between space-y-0">
        <CardTitle className="text-base font-semibold">
          TLS Certificate
        </CardTitle>
        <Badge variant={badgeVariant}>
          <StatusIcon className="h-3 w-3 mr-1" />
          {statusLabel}
        </Badge>
      </CardHeader>
      <CardContent className="space-y-3">
        <div className="flex items-center gap-2">
          <div className={cn('p-2 rounded-full', statusBgColor)}>
            <StatusIcon className={cn('h-5 w-5', statusColor)} />
          </div>
          <div>
            <p className="text-sm font-medium">{certificate.domain}</p>
            <p className="text-xs text-muted-foreground">
              Issued by {certificate.issuer}
            </p>
          </div>
        </div>

        <div className="text-sm space-y-1">
          <div className="flex justify-between">
            <span className="text-muted-foreground">Expires:</span>
            <span className="font-medium">
              {new Date(certificate.notAfter).toLocaleDateString()}
            </span>
          </div>
          {certificate.subjectAlternativeNames.length > 1 && (
            <div className="flex justify-between">
              <span className="text-muted-foreground">SANs:</span>
              <span className="font-medium">
                {certificate.subjectAlternativeNames.length} domains
              </span>
            </div>
          )}
        </div>

        {(needsRenewal || isExpired) && onRenew && (
          <Button
            size="sm"
            variant={isExpired ? 'destructive' : 'default'}
            onClick={onRenew}
            disabled={isRenewing}
            className="w-full"
          >
            {isRenewing && <RefreshCw className="h-4 w-4 mr-2 animate-spin" />}
            {isExpired ? 'Renew Now' : 'Renew Certificate'}
          </Button>
        )}
      </CardContent>
    </Card>
  );
}
