import { LucideIcon } from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle, CardDescription } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { cn } from '@/lib/utils';

interface SettingsCardProps {
  title: string;
  description?: string;
  icon?: LucideIcon;
  status?: {
    enabled: boolean;
    label?: string;
  };
  action?: {
    label: string;
    onClick: () => void;
    loading?: boolean;
    disabled?: boolean;
  };
  children: React.ReactNode;
  className?: string;
}

export function SettingsCard({
  title,
  description,
  icon: Icon,
  status,
  action,
  children,
  className,
}: SettingsCardProps) {
  return (
    <Card className={cn('', className)}>
      <CardHeader className="pb-3">
        <div className="flex items-start justify-between gap-4">
          <div className="flex items-center gap-3">
            {Icon && (
              <div className="p-2 rounded-lg bg-primary/10">
                <Icon className="h-5 w-5 text-primary" />
              </div>
            )}
            <div>
              <CardTitle className="text-lg flex items-center gap-2">
                {title}
                {status && (
                  <Badge variant={status.enabled ? 'success' : 'secondary'}>
                    {status.label ?? (status.enabled ? 'Enabled' : 'Disabled')}
                  </Badge>
                )}
              </CardTitle>
              {description && (
                <CardDescription className="mt-1">{description}</CardDescription>
              )}
            </div>
          </div>
          {action && (
            <Button
              variant="outline"
              size="sm"
              onClick={action.onClick}
              disabled={action.disabled || action.loading}
            >
              {action.loading ? 'Loading...' : action.label}
            </Button>
          )}
        </div>
      </CardHeader>
      <CardContent>{children}</CardContent>
    </Card>
  );
}
