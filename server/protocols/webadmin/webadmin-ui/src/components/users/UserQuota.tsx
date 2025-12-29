import { useState } from 'react';
import { HardDrive, Loader2, Edit } from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Progress } from '@/components/ui/progress';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import { Skeleton } from '@/components/ui/skeleton';
import { useSetUserQuota } from '@/api/users';
import { toast } from '@/hooks/useToast';
import { getErrorMessage } from '@/api/client';
import { formatBytes } from '@/lib/utils';
import type { UserQuota as UserQuotaType } from '@/types';

interface UserQuotaProps {
  username: string;
  quota?: UserQuotaType;
}

function getProgressVariant(ratio: number): 'success' | 'warning' | 'danger' {
  if (ratio < 0.7) return 'success';
  if (ratio < 0.9) return 'warning';
  return 'danger';
}

function formatQuotaValue(value: number | null): string {
  if (value === null || value === -1) return 'Unlimited';
  return formatBytes(value);
}

function formatCountValue(value: number | null): string {
  if (value === null || value === -1) return 'Unlimited';
  return value.toLocaleString();
}

export function UserQuota({ username, quota }: UserQuotaProps) {
  const [editDialogOpen, setEditDialogOpen] = useState(false);
  const [sizeValue, setSizeValue] = useState<string>('');
  const [countValue, setCountValue] = useState<string>('');
  const [sizeUnlimited, setSizeUnlimited] = useState(false);
  const [countUnlimited, setCountUnlimited] = useState(false);

  const setQuotaMutation = useSetUserQuota();

  const handleEditClick = () => {
    if (quota?.user) {
      setSizeUnlimited(quota.user.size === null || quota.user.size === -1);
      setCountUnlimited(quota.user.count === null || quota.user.count === -1);
      setSizeValue(quota.user.size && quota.user.size > 0 ? String(Math.round(quota.user.size / 1024 / 1024)) : '');
      setCountValue(quota.user.count && quota.user.count > 0 ? String(quota.user.count) : '');
    } else {
      setSizeUnlimited(true);
      setCountUnlimited(true);
      setSizeValue('');
      setCountValue('');
    }
    setEditDialogOpen(true);
  };

  const handleSaveQuota = async () => {
    try {
      const newQuota: { count?: number; size?: number } = {};

      if (countUnlimited) {
        newQuota.count = -1;
      } else if (countValue) {
        newQuota.count = parseInt(countValue, 10);
      }

      if (sizeUnlimited) {
        newQuota.size = -1;
      } else if (sizeValue) {
        // Convert MB to bytes
        newQuota.size = parseInt(sizeValue, 10) * 1024 * 1024;
      }

      await setQuotaMutation.mutateAsync({ username, quota: newQuota });
      toast({
        title: 'Quota updated',
        description: `Quota for ${username} has been updated.`,
        variant: 'success',
      });
      setEditDialogOpen(false);
    } catch (error) {
      toast({
        title: 'Failed to update quota',
        description: getErrorMessage(error),
        variant: 'destructive',
      });
    }
  };

  if (!quota) {
    return (
      <Card>
        <CardHeader className="pb-2">
          <CardTitle className="text-sm font-medium flex items-center gap-2">
            <HardDrive className="h-4 w-4" />
            Quota Usage
          </CardTitle>
        </CardHeader>
        <CardContent className="space-y-3">
          <Skeleton className="h-4 w-full" />
          <Skeleton className="h-2 w-full" />
          <Skeleton className="h-4 w-3/4" />
        </CardContent>
      </Card>
    );
  }

  const sizeRatio = quota.computed.size !== null && quota.occupation.size > 0
    ? quota.occupation.size / quota.computed.size
    : 0;

  const countRatio = quota.computed.count !== null && quota.occupation.count > 0
    ? quota.occupation.count / quota.computed.count
    : 0;

  return (
    <>
      <Card>
        <CardHeader className="pb-2">
          <div className="flex items-center justify-between">
            <CardTitle className="text-sm font-medium flex items-center gap-2">
              <HardDrive className="h-4 w-4" />
              Quota Usage
            </CardTitle>
            <Button variant="ghost" size="sm" onClick={handleEditClick}>
              <Edit className="h-3 w-3 mr-1" />
              Edit
            </Button>
          </div>
        </CardHeader>
        <CardContent className="space-y-4">
          {/* Size Quota */}
          <div className="space-y-2">
            <div className="flex justify-between text-sm">
              <span className="text-muted-foreground">Storage</span>
              <span className="font-medium">
                {formatBytes(quota.occupation.size)} / {formatQuotaValue(quota.computed.size)}
              </span>
            </div>
            {quota.computed.size !== null && quota.computed.size > 0 && (
              <Progress
                value={sizeRatio * 100}
                variant={getProgressVariant(sizeRatio)}
              />
            )}
          </div>

          {/* Count Quota */}
          <div className="space-y-2">
            <div className="flex justify-between text-sm">
              <span className="text-muted-foreground">Messages</span>
              <span className="font-medium">
                {quota.occupation.count.toLocaleString()} / {formatCountValue(quota.computed.count)}
              </span>
            </div>
            {quota.computed.count !== null && quota.computed.count > 0 && (
              <Progress
                value={countRatio * 100}
                variant={getProgressVariant(countRatio)}
              />
            )}
          </div>

          {/* Quota Sources */}
          <div className="text-xs text-muted-foreground pt-2 border-t space-y-1">
            <p>User limit: {formatQuotaValue(quota.user?.size ?? null)} / {formatCountValue(quota.user?.count ?? null)}</p>
            <p>Domain limit: {formatQuotaValue(quota.domain?.size ?? null)} / {formatCountValue(quota.domain?.count ?? null)}</p>
            <p>Global limit: {formatQuotaValue(quota.global?.size ?? null)} / {formatCountValue(quota.global?.count ?? null)}</p>
          </div>
        </CardContent>
      </Card>

      <Dialog open={editDialogOpen} onOpenChange={setEditDialogOpen}>
        <DialogContent className="sm:max-w-[400px]">
          <DialogHeader>
            <DialogTitle>Edit User Quota</DialogTitle>
            <DialogDescription>
              Set storage and message limits for {username}
            </DialogDescription>
          </DialogHeader>
          <div className="grid gap-4 py-4">
            <div className="space-y-2">
              <Label htmlFor="size-quota">Storage Limit (MB)</Label>
              <div className="flex items-center gap-2">
                <Input
                  id="size-quota"
                  type="number"
                  placeholder="e.g., 1024"
                  value={sizeValue}
                  onChange={(e) => setSizeValue(e.target.value)}
                  disabled={sizeUnlimited || setQuotaMutation.isPending}
                />
                <label className="flex items-center gap-1 text-sm whitespace-nowrap">
                  <input
                    type="checkbox"
                    checked={sizeUnlimited}
                    onChange={(e) => setSizeUnlimited(e.target.checked)}
                    disabled={setQuotaMutation.isPending}
                    className="rounded"
                  />
                  Unlimited
                </label>
              </div>
            </div>

            <div className="space-y-2">
              <Label htmlFor="count-quota">Message Limit</Label>
              <div className="flex items-center gap-2">
                <Input
                  id="count-quota"
                  type="number"
                  placeholder="e.g., 10000"
                  value={countValue}
                  onChange={(e) => setCountValue(e.target.value)}
                  disabled={countUnlimited || setQuotaMutation.isPending}
                />
                <label className="flex items-center gap-1 text-sm whitespace-nowrap">
                  <input
                    type="checkbox"
                    checked={countUnlimited}
                    onChange={(e) => setCountUnlimited(e.target.checked)}
                    disabled={setQuotaMutation.isPending}
                    className="rounded"
                  />
                  Unlimited
                </label>
              </div>
            </div>
          </div>
          <DialogFooter>
            <Button
              variant="outline"
              onClick={() => setEditDialogOpen(false)}
              disabled={setQuotaMutation.isPending}
            >
              Cancel
            </Button>
            <Button onClick={handleSaveQuota} disabled={setQuotaMutation.isPending}>
              {setQuotaMutation.isPending && (
                <Loader2 className="mr-2 h-4 w-4 animate-spin" />
              )}
              Save Changes
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </>
  );
}
