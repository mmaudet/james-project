import { AlertTriangle, AlertCircle, Shield, Wifi, HardDrive, Link } from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { useErrorSummary } from '@/api/dashboard';
import { formatDistanceToNow } from 'date-fns';
import { useNavigate } from 'react-router-dom';
import { LucideIcon } from 'lucide-react';

const ERROR_ICONS: Record<string, LucideIcon> = {
  connection: Wifi,
  authentication: Shield,
  delivery: AlertCircle,
  quota: HardDrive,
};

const ERROR_COLORS: Record<string, string> = {
  connection: 'bg-blue-100 text-blue-800',
  authentication: 'bg-purple-100 text-purple-800',
  delivery: 'bg-orange-100 text-orange-800',
  quota: 'bg-red-100 text-red-800',
};

export function ErrorSummary() {
  const navigate = useNavigate();
  const { data, isLoading, error } = useErrorSummary(24);

  if (isLoading) {
    return (
      <Card>
        <CardHeader>
          <CardTitle className="text-base flex items-center gap-2">
            <AlertTriangle className="h-4 w-4" />
            Error Summary (24h)
          </CardTitle>
        </CardHeader>
        <CardContent>
          <div className="space-y-3">
            {[1, 2, 3, 4].map((i) => (
              <Skeleton key={i} className="h-12 w-full" />
            ))}
          </div>
        </CardContent>
      </Card>
    );
  }

  if (error || !data) {
    return (
      <Card>
        <CardHeader>
          <CardTitle className="text-base flex items-center gap-2">
            <AlertTriangle className="h-4 w-4" />
            Error Summary (24h)
          </CardTitle>
        </CardHeader>
        <CardContent>
          <div className="py-8 text-center text-muted-foreground">
            Unable to load error data
          </div>
        </CardContent>
      </Card>
    );
  }

  const handleViewLogs = (errorType: string) => {
    navigate(`/logs?level=ERROR&component=${errorType}`);
  };

  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between">
        <CardTitle className="text-base flex items-center gap-2">
          <AlertTriangle className="h-4 w-4" />
          Error Summary (24h)
        </CardTitle>
        <Badge variant={data.total > 0 ? 'error' : 'success'}>
          {data.total} total
        </Badge>
      </CardHeader>
      <CardContent>
        {data.total === 0 ? (
          <div className="py-8 text-center">
            <div className="inline-flex items-center justify-center w-12 h-12 rounded-full bg-green-100 text-green-600 mb-3">
              <AlertCircle className="h-6 w-6" />
            </div>
            <p className="text-sm font-medium">No errors in the last 24 hours</p>
            <p className="text-xs text-muted-foreground mt-1">
              All systems operating normally
            </p>
          </div>
        ) : (
          <div className="space-y-3">
            {data.categories.map((category) => {
              const Icon = ERROR_ICONS[category.type] || AlertCircle;
              const colorClass = ERROR_COLORS[category.type] || 'bg-gray-100 text-gray-800';

              return (
                <div
                  key={category.type}
                  className="flex items-center justify-between p-3 rounded-lg bg-muted/50 hover:bg-muted transition-colors cursor-pointer"
                  onClick={() => handleViewLogs(category.type)}
                >
                  <div className="flex items-center gap-3">
                    <div className={`p-2 rounded-lg ${colorClass}`}>
                      <Icon className="h-4 w-4" />
                    </div>
                    <div>
                      <p className="font-medium capitalize">{category.type}</p>
                      <p className="text-xs text-muted-foreground">
                        Last: {formatDistanceToNow(new Date(category.lastOccurrence), { addSuffix: true })}
                      </p>
                    </div>
                  </div>
                  <div className="flex items-center gap-2">
                    <Badge variant="error">{category.count}</Badge>
                    <Link className="h-4 w-4 text-muted-foreground" />
                  </div>
                </div>
              );
            })}

            <Button
              variant="outline"
              className="w-full mt-2"
              onClick={() => navigate('/logs?level=ERROR')}
            >
              View All Errors
            </Button>
          </div>
        )}
      </CardContent>
    </Card>
  );
}
