import { useState, useEffect } from 'react';
import { DomainList } from '@/components/domains/DomainList';
import { DnsHelper } from '@/components/domains/DnsHelper';
import { useDomains } from '@/api/domains';

export function Domains() {
  const { data: domains, isLoading } = useDomains();
  const [selectedDomain, setSelectedDomain] = useState<string | undefined>();

  // Auto-select first non-localhost domain when domains change
  useEffect(() => {
    if (domains && domains.length > 0) {
      const nonLocalDomain = domains.find(d => d !== 'localhost');
      if (nonLocalDomain && !selectedDomain) {
        setSelectedDomain(nonLocalDomain);
      } else if (!domains.includes(selectedDomain || '')) {
        // If selected domain was deleted, select another
        setSelectedDomain(nonLocalDomain || domains[0]);
      }
    }
  }, [domains, selectedDomain]);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Domains</h1>
        <p className="text-muted-foreground">
          Manage the email domains handled by your mail server.
        </p>
      </div>

      {/* Domain List */}
      <DomainList
        domains={domains ?? []}
        isLoading={isLoading}
        selectedDomain={selectedDomain}
        onSelectDomain={setSelectedDomain}
      />

      {/* DNS Helper */}
      <DnsHelper domain={selectedDomain} />
    </div>
  );
}
