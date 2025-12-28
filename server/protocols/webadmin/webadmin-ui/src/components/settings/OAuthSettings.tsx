import { useState } from 'react';
import { Key, Eye, EyeOff, CheckCircle, XCircle, Loader2, ExternalLink } from 'lucide-react';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Skeleton } from '@/components/ui/skeleton';
import { SettingsCard } from './SettingsCard';
import { useOAuthStatus, useTestOAuthConnection } from '@/api/settings';
import { toast } from '@/hooks/useToast';
import { getErrorMessage } from '@/api/client';

export function OAuthSettings() {
  const { data: oauthStatus, isLoading } = useOAuthStatus();
  const testMutation = useTestOAuthConnection();
  const [showDiscoveryUrl, setShowDiscoveryUrl] = useState(false);

  const handleTestConnection = async () => {
    try {
      const result = await testMutation.mutateAsync();
      if (result.success) {
        toast({
          title: 'Connection successful',
          description: `Successfully connected to OIDC provider at ${result.issuer}`,
          variant: 'success',
        });
      } else {
        toast({
          title: 'Connection failed',
          description: result.error || 'Unable to connect to OIDC provider',
          variant: 'destructive',
        });
      }
    } catch (error) {
      toast({
        title: 'Test failed',
        description: getErrorMessage(error),
        variant: 'destructive',
      });
    }
  };

  if (isLoading) {
    return (
      <SettingsCard title="OAuth / OIDC" icon={Key}>
        <div className="space-y-4">
          <Skeleton className="h-4 w-48" />
          <Skeleton className="h-4 w-64" />
          <Skeleton className="h-4 w-32" />
        </div>
      </SettingsCard>
    );
  }

  const isEnabled = oauthStatus?.enabled ?? false;

  return (
    <SettingsCard
      title="OAuth / OIDC"
      description="Single sign-on authentication"
      icon={Key}
      status={{ enabled: isEnabled }}
    >
      {!isEnabled || !oauthStatus ? (
        <p className="text-sm text-muted-foreground">
          OAuth is not enabled. Configure it in your server settings to enable
          single sign-on authentication for IMAP and SMTP.
        </p>
      ) : (
        <div className="space-y-6">
          {/* Discovery URL */}
          <div className="space-y-2">
            <label className="text-sm text-muted-foreground">OIDC Discovery URL</label>
            <div className="flex items-center gap-2">
              <code className="flex-1 text-sm bg-muted px-3 py-2 rounded font-mono truncate">
                {showDiscoveryUrl
                  ? (oauthStatus.oidcDiscoveryUrl ?? 'Not configured')
                  : (oauthStatus.oidcDiscoveryUrl?.replace(/./g, '*').slice(0, 40) ?? 'Not configured') + '...'}
              </code>
              <Button
                variant="ghost"
                size="icon"
                onClick={() => setShowDiscoveryUrl(!showDiscoveryUrl)}
                aria-label={showDiscoveryUrl ? 'Hide URL' : 'Show URL'}
              >
                {showDiscoveryUrl ? (
                  <EyeOff className="h-4 w-4" />
                ) : (
                  <Eye className="h-4 w-4" />
                )}
              </Button>
              {oauthStatus.oidcDiscoveryUrl && (
                <Button
                  variant="ghost"
                  size="icon"
                  asChild
                  aria-label="Open in new tab"
                >
                  <a
                    href={oauthStatus.oidcDiscoveryUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                  >
                    <ExternalLink className="h-4 w-4" />
                  </a>
                </Button>
              )}
            </div>
          </div>

          {/* Configuration Details */}
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="text-sm text-muted-foreground">Username Claim</label>
              <p className="font-medium font-mono text-sm">{oauthStatus.claim ?? 'email'}</p>
            </div>
            <div>
              <label className="text-sm text-muted-foreground">User Provisioning</label>
              <Badge variant={oauthStatus.provisioningEnabled ? 'success' : 'secondary'}>
                {oauthStatus.provisioningEnabled ? 'Enabled' : 'Disabled'}
              </Badge>
            </div>
          </div>

          {/* Allowed Domains */}
          {oauthStatus.allowedDomains && oauthStatus.allowedDomains.length > 0 && (
            <div>
              <label className="text-sm text-muted-foreground">Allowed Domains</label>
              <div className="flex flex-wrap gap-1 mt-1">
                {oauthStatus.allowedDomains.map((domain) => (
                  <Badge key={domain} variant="outline" className="font-mono text-xs">
                    {domain}
                  </Badge>
                ))}
              </div>
            </div>
          )}

          {/* Provisioned Users Count */}
          {oauthStatus.provisioningEnabled && oauthStatus.provisionedUsersCount !== undefined && (
            <div className="p-4 rounded-lg bg-muted/50">
              <div className="flex items-center justify-between">
                <span className="text-sm text-muted-foreground">Provisioned Users</span>
                <span className="text-2xl font-bold">{oauthStatus.provisionedUsersCount}</span>
              </div>
              <p className="text-xs text-muted-foreground mt-1">
                Users automatically created via OAuth login
              </p>
            </div>
          )}

          {/* Test Connection */}
          <div className="pt-4 border-t">
            <Button
              variant="outline"
              className="w-full"
              onClick={handleTestConnection}
              disabled={testMutation.isPending}
            >
              {testMutation.isPending ? (
                <Loader2 className="h-4 w-4 mr-2 animate-spin" />
              ) : testMutation.data?.success ? (
                <CheckCircle className="h-4 w-4 mr-2 text-green-600" />
              ) : testMutation.data?.success === false ? (
                <XCircle className="h-4 w-4 mr-2 text-destructive" />
              ) : null}
              Test Connection
            </Button>
            {testMutation.data && (
              <p
                className={`text-sm mt-2 ${
                  testMutation.data.success ? 'text-green-600' : 'text-destructive'
                }`}
              >
                {testMutation.data.success
                  ? `Connected to: ${testMutation.data.issuer}`
                  : testMutation.data.error}
              </p>
            )}
          </div>
        </div>
      )}
    </SettingsCard>
  );
}
