import { AlertTriangle, Loader2 } from 'lucide-react';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import { Button } from '@/components/ui/button';
import { Alert, AlertDescription } from '@/components/ui/alert';
import { useDeleteDomain } from '@/api/domains';
import { toast } from '@/hooks/useToast';
import { getErrorMessage } from '@/api/client';
import { useState } from 'react';

interface DeleteDomainDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  domain: string | null;
}

export function DeleteDomainDialog({
  open,
  onOpenChange,
  domain,
}: DeleteDomainDialogProps) {
  const [error, setError] = useState<string | null>(null);
  const deleteDomain = useDeleteDomain();

  const handleDelete = async () => {
    if (!domain) return;

    setError(null);

    try {
      await deleteDomain.mutateAsync(domain);
      toast({
        title: 'Domain deleted',
        description: `${domain} has been removed.`,
        variant: 'default',
      });
      handleClose();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const handleClose = () => {
    setError(null);
    onOpenChange(false);
  };

  return (
    <Dialog open={open} onOpenChange={handleClose}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle className="flex items-center gap-2 text-destructive">
            <AlertTriangle className="h-5 w-5" />
            Delete Domain
          </DialogTitle>
          <DialogDescription>
            Are you sure you want to delete this domain? This action cannot be
            undone.
          </DialogDescription>
        </DialogHeader>

        <div className="py-4">
          <div className="rounded-lg bg-muted p-4">
            <p className="text-sm font-medium">Domain to delete:</p>
            <p className="text-lg font-bold text-foreground">{domain}</p>
          </div>

          <div className="mt-4 text-sm text-muted-foreground">
            <p>
              <strong>Warning:</strong> Deleting this domain will:
            </p>
            <ul className="list-disc list-inside mt-2 space-y-1">
              <li>Remove all users associated with this domain</li>
              <li>Delete all mailboxes and their contents</li>
              <li>Invalidate all email addresses on this domain</li>
            </ul>
          </div>

          {error && (
            <Alert variant="destructive" className="mt-4">
              <AlertDescription>{error}</AlertDescription>
            </Alert>
          )}
        </div>

        <DialogFooter>
          <Button
            type="button"
            variant="outline"
            onClick={handleClose}
            disabled={deleteDomain.isPending}
          >
            Cancel
          </Button>
          <Button
            type="button"
            variant="destructive"
            onClick={handleDelete}
            disabled={deleteDomain.isPending}
          >
            {deleteDomain.isPending && (
              <Loader2 className="h-4 w-4 mr-2 animate-spin" />
            )}
            Delete Domain
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
