import { useState } from 'react';
import {
  LineChart,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
  ResponsiveContainer,
} from 'recharts';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';
import { Badge } from '@/components/ui/badge';
import { useActivityStats } from '@/api/dashboard';
import { format, parseISO } from 'date-fns';

export function ActivityChart() {
  const [days, setDays] = useState(7);
  const { data, isLoading, error } = useActivityStats(days);

  if (isLoading) {
    return (
      <Card>
        <CardHeader>
          <CardTitle className="text-base">Email Activity</CardTitle>
        </CardHeader>
        <CardContent>
          <Skeleton className="h-[300px] w-full" />
        </CardContent>
      </Card>
    );
  }

  if (error || !data) {
    return (
      <Card>
        <CardHeader>
          <CardTitle className="text-base">Email Activity</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="h-[300px] flex items-center justify-center text-muted-foreground">
            Unable to load activity data
          </div>
        </CardContent>
      </Card>
    );
  }

  const chartData = data.daily.map((day) => ({
    date: format(parseISO(day.date), 'MMM d'),
    sent: day.sent,
    received: day.received,
    bounced: day.bounced,
  }));

  return (
    <Card className="col-span-full">
      <CardHeader className="flex flex-row items-center justify-between">
        <CardTitle className="text-base">Email Activity</CardTitle>
        <div className="flex gap-1">
          {[7, 14, 30].map((d) => (
            <Badge
              key={d}
              variant={days === d ? 'default' : 'outline'}
              className="cursor-pointer"
              onClick={() => setDays(d)}
            >
              {d}d
            </Badge>
          ))}
        </div>
      </CardHeader>
      <CardContent>
        <div className="h-[300px]">
          <ResponsiveContainer width="100%" height="100%">
            <LineChart data={chartData}>
              <CartesianGrid strokeDasharray="3 3" className="stroke-muted" />
              <XAxis
                dataKey="date"
                tick={{ fontSize: 12 }}
                className="text-muted-foreground"
              />
              <YAxis tick={{ fontSize: 12 }} className="text-muted-foreground" />
              <Tooltip
                contentStyle={{
                  backgroundColor: 'hsl(var(--card))',
                  border: '1px solid hsl(var(--border))',
                  borderRadius: '8px',
                }}
                labelStyle={{ fontWeight: 'bold' }}
              />
              <Legend />
              <Line
                type="monotone"
                dataKey="sent"
                stroke="hsl(var(--primary))"
                strokeWidth={2}
                dot={{ r: 3 }}
                name="Sent"
              />
              <Line
                type="monotone"
                dataKey="received"
                stroke="#22c55e"
                strokeWidth={2}
                dot={{ r: 3 }}
                name="Received"
              />
              <Line
                type="monotone"
                dataKey="bounced"
                stroke="#f97316"
                strokeWidth={2}
                dot={{ r: 3 }}
                name="Bounced"
              />
            </LineChart>
          </ResponsiveContainer>
        </div>

        {/* Totals */}
        <div className="flex justify-center gap-8 mt-4 pt-4 border-t">
          <div className="text-center">
            <p className="text-2xl font-bold text-primary">{data.totals.sent}</p>
            <p className="text-xs text-muted-foreground">Total Sent</p>
          </div>
          <div className="text-center">
            <p className="text-2xl font-bold text-green-600">{data.totals.received}</p>
            <p className="text-xs text-muted-foreground">Total Received</p>
          </div>
          <div className="text-center">
            <p className="text-2xl font-bold text-orange-600">{data.totals.bounced}</p>
            <p className="text-xs text-muted-foreground">Total Bounced</p>
          </div>
        </div>
      </CardContent>
    </Card>
  );
}
