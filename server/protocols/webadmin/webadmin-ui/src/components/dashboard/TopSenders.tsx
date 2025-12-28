import { useState } from 'react';
import { TrendingUp, Mail, Users } from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';
import { Tabs, TabsList, TabsTrigger, TabsContent } from '@/components/ui/tabs';
import { useTopStats } from '@/api/dashboard';
import { formatDistanceToNow } from 'date-fns';

function TopList({
  type,
}: {
  type: 'senders' | 'recipients';
}) {
  const { data, isLoading, error } = useTopStats(type, 10);

  if (isLoading) {
    return (
      <div className="space-y-3">
        {[1, 2, 3, 4, 5].map((i) => (
          <div key={i} className="flex items-center gap-3">
            <Skeleton className="h-8 w-8 rounded-full" />
            <Skeleton className="h-4 flex-1" />
            <Skeleton className="h-4 w-12" />
          </div>
        ))}
      </div>
    );
  }

  if (error || !data) {
    return (
      <div className="py-8 text-center text-muted-foreground">
        Unable to load data
      </div>
    );
  }

  if (data.entries.length === 0) {
    return (
      <div className="py-8 text-center text-muted-foreground">
        <p>No data available</p>
      </div>
    );
  }

  const maxCount = Math.max(...data.entries.map((e) => e.count));

  return (
    <div className="space-y-3">
      {data.entries.map((entry, index) => (
        <div key={entry.address} className="flex items-center gap-3">
          <div className="flex-shrink-0 w-6 text-center text-sm font-medium text-muted-foreground">
            {index + 1}
          </div>
          <div className="flex-1 min-w-0">
            <div className="flex items-center justify-between mb-1">
              <span className="text-sm font-medium truncate">{entry.address}</span>
              <span className="text-sm font-bold ml-2">{entry.count}</span>
            </div>
            <div className="h-1.5 bg-muted rounded-full overflow-hidden">
              <div
                className="h-full bg-primary rounded-full transition-all"
                style={{ width: `${(entry.count / maxCount) * 100}%` }}
              />
            </div>
            <span className="text-xs text-muted-foreground">
              Last: {formatDistanceToNow(new Date(entry.lastActivity), { addSuffix: true })}
            </span>
          </div>
        </div>
      ))}
    </div>
  );
}

export function TopSenders() {
  const [tab, setTab] = useState<'senders' | 'recipients'>('senders');

  return (
    <Card>
      <CardHeader className="pb-2">
        <CardTitle className="text-base flex items-center gap-2">
          <TrendingUp className="h-4 w-4" />
          Top Activity
        </CardTitle>
      </CardHeader>
      <CardContent>
        <Tabs value={tab} onValueChange={(v) => setTab(v as typeof tab)}>
          <TabsList className="grid w-full grid-cols-2">
            <TabsTrigger value="senders" className="flex items-center gap-1">
              <Mail className="h-3 w-3" />
              Senders
            </TabsTrigger>
            <TabsTrigger value="recipients" className="flex items-center gap-1">
              <Users className="h-3 w-3" />
              Recipients
            </TabsTrigger>
          </TabsList>
          <TabsContent value="senders" className="mt-4">
            <TopList type="senders" />
          </TabsContent>
          <TabsContent value="recipients" className="mt-4">
            <TopList type="recipients" />
          </TabsContent>
        </Tabs>
      </CardContent>
    </Card>
  );
}
