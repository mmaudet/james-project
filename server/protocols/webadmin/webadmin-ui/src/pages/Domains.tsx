import { DomainList } from '@/components/domains/DomainList';
import { DnsHelper } from '@/components/domains/DnsHelper';
import { useDomains } from '@/api/domains';

export function Domains() {
  const { data: domains, isLoading } = useDomains();

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Domains</h1>
        <p className="text-muted-foreground">
          Manage the email domains handled by your mail server.
        </p>
      </div>

      {/* Domain List */}
      <DomainList domains={domains ?? []} isLoading={isLoading} />

      {/* DNS Helper */}
      <DnsHelper
        domain={domains && domains.length > 0 ? domains[0] : undefined}
      />
    </div>
  );
}
