import { useState } from 'react';
import { Copy, Check, ChevronDown, ChevronUp, Info } from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { toast } from '@/hooks/useToast';
import { cn } from '@/lib/utils';

interface DnsHelperProps {
  domain?: string;
  hostname?: string;
}

export function DnsHelper({ domain, hostname }: DnsHelperProps) {
  const [expanded, setExpanded] = useState(false);
  const [copiedIndex, setCopiedIndex] = useState<number | null>(null);

  const serverHostname = hostname || `mail.${domain || 'example.com'}`;
  const domainName = domain || 'example.com';

  const dnsRecords = [
    {
      type: 'MX',
      name: domainName,
      value: `10 ${serverHostname}.`,
      description: 'Mail exchanger record - directs mail to your server',
    },
    {
      type: 'A',
      name: serverHostname,
      value: 'YOUR_SERVER_IP',
      description: 'Address record - points hostname to your server IP',
    },
    {
      type: 'TXT',
      name: domainName,
      value: `v=spf1 mx a:${serverHostname} ~all`,
      description: 'SPF record - prevents email spoofing',
    },
    {
      type: 'TXT',
      name: `_dmarc.${domainName}`,
      value: 'v=DMARC1; p=quarantine; rua=mailto:postmaster@' + domainName,
      description: 'DMARC record - email authentication policy',
    },
    {
      type: 'TXT',
      name: `default._domainkey.${domainName}`,
      value: 'v=DKIM1; k=rsa; p=YOUR_DKIM_PUBLIC_KEY',
      description: 'DKIM record - email signing (configure after setup)',
    },
  ];

  const handleCopy = async (value: string, index: number) => {
    try {
      await navigator.clipboard.writeText(value);
      setCopiedIndex(index);
      toast({
        title: 'Copied to clipboard',
        description: 'DNS record value has been copied.',
      });
      setTimeout(() => setCopiedIndex(null), 2000);
    } catch {
      toast({
        title: 'Copy failed',
        description: 'Could not copy to clipboard.',
        variant: 'destructive',
      });
    }
  };

  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between space-y-0">
        <CardTitle className="text-base font-semibold flex items-center gap-2">
          <Info className="h-4 w-4" />
          DNS Configuration Helper
        </CardTitle>
        <Button
          variant="ghost"
          size="sm"
          onClick={() => setExpanded(!expanded)}
        >
          {expanded ? (
            <>
              <ChevronUp className="h-4 w-4 mr-1" />
              Hide
            </>
          ) : (
            <>
              <ChevronDown className="h-4 w-4 mr-1" />
              Show
            </>
          )}
        </Button>
      </CardHeader>

      {expanded && (
        <CardContent className="space-y-4">
          <p className="text-sm text-muted-foreground">
            Configure these DNS records at your domain registrar to properly
            route emails and improve deliverability.
          </p>

          <div className="space-y-3">
            {dnsRecords.map((record, index) => (
              <div
                key={index}
                className="rounded-lg border bg-muted/50 p-3 space-y-2"
              >
                <div className="flex items-start justify-between gap-2">
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center gap-2">
                      <span className="inline-flex items-center rounded-md bg-primary/10 px-2 py-1 text-xs font-medium text-primary">
                        {record.type}
                      </span>
                      <span className="text-sm font-mono truncate">
                        {record.name}
                      </span>
                    </div>
                    <p className="text-xs text-muted-foreground mt-1">
                      {record.description}
                    </p>
                  </div>
                  <Button
                    variant="ghost"
                    size="icon"
                    onClick={() => handleCopy(record.value, index)}
                    className="shrink-0"
                    aria-label={`Copy ${record.type} record value`}
                  >
                    {copiedIndex === index ? (
                      <Check className="h-4 w-4 text-green-600" />
                    ) : (
                      <Copy className="h-4 w-4" />
                    )}
                  </Button>
                </div>
                <div
                  className={cn(
                    'text-xs font-mono bg-background rounded p-2 break-all',
                    record.value.includes('YOUR_') && 'text-muted-foreground'
                  )}
                >
                  {record.value}
                </div>
              </div>
            ))}
          </div>

          <p className="text-xs text-muted-foreground">
            <strong>Note:</strong> DNS changes may take up to 48 hours to
            propagate. Replace placeholder values (YOUR_SERVER_IP,
            YOUR_DKIM_PUBLIC_KEY) with your actual configuration.
          </p>
        </CardContent>
      )}
    </Card>
  );
}
