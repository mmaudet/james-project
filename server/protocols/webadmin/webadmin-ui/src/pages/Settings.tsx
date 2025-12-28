import { ServerInfo } from '@/components/settings/ServerInfo';
import { AcmeSettings } from '@/components/settings/AcmeSettings';
import { OAuthSettings } from '@/components/settings/OAuthSettings';

export function Settings() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Settings</h1>
        <p className="text-muted-foreground">
          Server configuration and service status.
        </p>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <ServerInfo />
        <AcmeSettings />
        <OAuthSettings />
      </div>
    </div>
  );
}
