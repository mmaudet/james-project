import { useState } from 'react';
import { Trash2, Play, X, Loader2, AlertTriangle } from 'lucide-react';
import { Button } from '@/components/ui/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import { Alert, AlertDescription } from '@/components/ui/alert';
import { useDeleteMails, useForceDelivery } from '@/api/queues';
import { toast } from '@/hooks/useToast';
import { getErrorMessage } from '@/api/client';

interface BulkActionsProps {
  queueName: string;
  selectedCount: number;
  selectedMails: string[];
  hasDelayed: boolean;
  onClearSelection: () => void;
  onActionComplete: () => void;
}

export function BulkActions({
  queueName,
  selectedCount,
  selectedMails,
  hasDelayed,
  onClearSelection,
  onActionComplete,
}: BulkActionsProps) {
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false);

  const deleteMutation = useDeleteMails();
  const forceDeliveryMutation = useForceDelivery();

  const handleDeleteSelected = async () => {
    try {
      // Delete each selected mail by name
      for (const mailName of selectedMails) {
        await deleteMutation.mutateAsync({
          queueName,
          filters: { name: mailName },
        });
      }
      toast({
        title: 'Mails deleted',
        description: `${selectedCount} mail(s) have been removed from the queue.`,
        variant: 'success',
      });
      onClearSelection();
      onActionComplete();
      setDeleteDialogOpen(false);
    } catch (error) {
      toast({
        title: 'Failed to delete mails',
        description: getErrorMessage(error),
        variant: 'destructive',
      });
    }
  };

  const handleForceDelivery = async () => {
    try {
      await forceDeliveryMutation.mutateAsync(queueName);
      toast({
        title: 'Delivery forced',
        description: 'All delayed mails will be delivered immediately.',
        variant: 'success',
      });
      onClearSelection();
      onActionComplete();
    } catch (error) {
      toast({
        title: 'Failed to force delivery',
        description: getErrorMessage(error),
        variant: 'destructive',
      });
    }
  };

  const isLoading = deleteMutation.isPending || forceDeliveryMutation.isPending;

  return (
    <>
      <div className="sticky top-0 z-10 flex items-center justify-between gap-4 p-3 rounded-lg border bg-primary text-primary-foreground">
        <div className="flex items-center gap-2">
          <span className="font-medium">{selectedCount} selected</span>
          <Button
            variant="ghost"
            size="sm"
            onClick={onClearSelection}
            className="h-7 text-primary-foreground hover:text-primary-foreground/80 hover:bg-primary-foreground/10"
          >
            <X className="h-3 w-3 mr-1" />
            Clear
          </Button>
        </div>

        <div className="flex gap-2">
          {hasDelayed && (
            <Button
              variant="secondary"
              size="sm"
              onClick={handleForceDelivery}
              disabled={isLoading}
            >
              {forceDeliveryMutation.isPending ? (
                <Loader2 className="h-4 w-4 mr-1 animate-spin" />
              ) : (
                <Play className="h-4 w-4 mr-1" />
              )}
              Force Delivery
            </Button>
          )}
          <Button
            variant="secondary"
            size="sm"
            onClick={() => setDeleteDialogOpen(true)}
            disabled={isLoading}
            className="bg-destructive text-destructive-foreground hover:bg-destructive/90"
          >
            {deleteMutation.isPending ? (
              <Loader2 className="h-4 w-4 mr-1 animate-spin" />
            ) : (
              <Trash2 className="h-4 w-4 mr-1" />
            )}
            Delete Selected
          </Button>
        </div>
      </div>

      <Dialog open={deleteDialogOpen} onOpenChange={setDeleteDialogOpen}>
        <DialogContent className="sm:max-w-[425px]">
          <DialogHeader>
            <DialogTitle>Delete Selected Mails</DialogTitle>
            <DialogDescription>
              Are you sure you want to delete the selected mails?
            </DialogDescription>
          </DialogHeader>

          <Alert variant="destructive">
            <AlertTriangle className="h-4 w-4" />
            <AlertDescription>
              This action cannot be undone. <strong>{selectedCount}</strong> mail(s)
              will be permanently removed from the queue.
            </AlertDescription>
          </Alert>

          <DialogFooter>
            <Button
              variant="outline"
              onClick={() => setDeleteDialogOpen(false)}
              disabled={deleteMutation.isPending}
            >
              Cancel
            </Button>
            <Button
              variant="destructive"
              onClick={handleDeleteSelected}
              disabled={deleteMutation.isPending}
            >
              {deleteMutation.isPending && (
                <Loader2 className="mr-2 h-4 w-4 animate-spin" />
              )}
              Delete {selectedCount} Mail(s)
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </>
  );
}
