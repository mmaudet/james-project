import { useState } from 'react';
import { Globe, Loader2 } from 'lucide-react';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Alert, AlertDescription } from '@/components/ui/alert';
import { useAddDomain } from '@/api/domains';
import { toast } from '@/hooks/useToast';
import { getErrorMessage } from '@/api/client';
import { isValidDomain } from '@/lib/utils';

interface AddDomainDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

export function AddDomainDialog({ open, onOpenChange }: AddDomainDialogProps) {
  const [domainName, setDomainName] = useState('');
  const [error, setError] = useState<string | null>(null);
  const addDomain = useAddDomain();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);

    const trimmedDomain = domainName.trim().toLowerCase();

    if (!trimmedDomain) {
      setError('Domain name is required');
      return;
    }

    if (!isValidDomain(trimmedDomain)) {
      setError('Please enter a valid domain name (e.g., example.com)');
      return;
    }

    try {
      await addDomain.mutateAsync(trimmedDomain);
      toast({
        title: 'Domain added',
        description: `${trimmedDomain} has been added successfully.`,
        variant: 'success',
      });
      handleClose();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const handleClose = () => {
    setDomainName('');
    setError(null);
    onOpenChange(false);
  };

  return (
    <Dialog open={open} onOpenChange={handleClose}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle className="flex items-center gap-2">
            <Globe className="h-5 w-5" />
            Add Domain
          </DialogTitle>
          <DialogDescription>
            Add a new domain to your mail server. Users with email addresses on
            this domain will be able to send and receive mail.
          </DialogDescription>
        </DialogHeader>

        <form onSubmit={handleSubmit}>
          <div className="space-y-4 py-4">
            <div className="space-y-2">
              <Label htmlFor="domain-name">Domain Name</Label>
              <Input
                id="domain-name"
                type="text"
                placeholder="example.com"
                value={domainName}
                onChange={(e) => setDomainName(e.target.value)}
                disabled={addDomain.isPending}
                autoFocus
              />
              <p className="text-xs text-muted-foreground">
                Enter the domain name without www or http prefix.
              </p>
            </div>

            {error && (
              <Alert variant="destructive">
                <AlertDescription>{error}</AlertDescription>
              </Alert>
            )}
          </div>

          <DialogFooter>
            <Button
              type="button"
              variant="outline"
              onClick={handleClose}
              disabled={addDomain.isPending}
            >
              Cancel
            </Button>
            <Button type="submit" disabled={addDomain.isPending}>
              {addDomain.isPending && (
                <Loader2 className="h-4 w-4 mr-2 animate-spin" />
              )}
              Add Domain
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
