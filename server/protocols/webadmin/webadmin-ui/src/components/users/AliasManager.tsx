import { useState } from 'react';
import { Mail, Plus, Trash2, Loader2 } from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { useAddAlias, useDeleteAlias } from '@/api/aliases';
import { toast } from '@/hooks/useToast';
import { getErrorMessage } from '@/api/client';
import type { Alias } from '@/types';

interface AliasManagerProps {
  username: string;
  aliases: Alias[];
}

function isValidEmail(email: string): boolean {
  const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
  return emailRegex.test(email);
}

export function AliasManager({ username, aliases }: AliasManagerProps) {
  const [newAlias, setNewAlias] = useState('');
  const [error, setError] = useState<string | null>(null);

  const addAliasMutation = useAddAlias();
  const deleteAliasMutation = useDeleteAlias();

  const handleAddAlias = async () => {
    if (!newAlias.trim()) {
      setError('Please enter an email address');
      return;
    }

    if (!isValidEmail(newAlias)) {
      setError('Please enter a valid email address');
      return;
    }

    try {
      await addAliasMutation.mutateAsync({
        destinationAddress: username,
        sourceAddress: newAlias,
      });
      toast({
        title: 'Alias added',
        description: `${newAlias} now forwards to ${username}`,
        variant: 'success',
      });
      setNewAlias('');
      setError(null);
    } catch (err) {
      toast({
        title: 'Failed to add alias',
        description: getErrorMessage(err),
        variant: 'destructive',
      });
    }
  };

  const handleDeleteAlias = async (sourceAddress: string) => {
    try {
      await deleteAliasMutation.mutateAsync({
        destinationAddress: username,
        sourceAddress,
      });
      toast({
        title: 'Alias removed',
        description: `${sourceAddress} no longer forwards to ${username}`,
        variant: 'success',
      });
    } catch (err) {
      toast({
        title: 'Failed to remove alias',
        description: getErrorMessage(err),
        variant: 'destructive',
      });
    }
  };

  return (
    <Card>
      <CardHeader className="pb-2">
        <CardTitle className="text-sm font-medium flex items-center gap-2">
          <Mail className="h-4 w-4" />
          Email Aliases
        </CardTitle>
      </CardHeader>
      <CardContent className="space-y-4">
        {/* Add new alias */}
        <div className="space-y-2">
          <div className="flex gap-2">
            <Input
              placeholder="alias@example.com"
              value={newAlias}
              onChange={(e) => {
                setNewAlias(e.target.value);
                setError(null);
              }}
              onKeyDown={(e) => {
                if (e.key === 'Enter') {
                  e.preventDefault();
                  handleAddAlias();
                }
              }}
              disabled={addAliasMutation.isPending}
              aria-label="New alias email address"
              aria-invalid={!!error}
            />
            <Button
              size="icon"
              onClick={handleAddAlias}
              disabled={addAliasMutation.isPending}
              aria-label="Add alias"
            >
              {addAliasMutation.isPending ? (
                <Loader2 className="h-4 w-4 animate-spin" />
              ) : (
                <Plus className="h-4 w-4" />
              )}
            </Button>
          </div>
          {error && (
            <p className="text-sm text-destructive">{error}</p>
          )}
          <p className="text-xs text-muted-foreground">
            Emails sent to aliases will be forwarded to {username}
          </p>
        </div>

        {/* Alias list */}
        {aliases.length === 0 ? (
          <div className="text-center py-4 text-sm text-muted-foreground">
            No aliases configured
          </div>
        ) : (
          <div className="space-y-2">
            {aliases.map((alias) => (
              <div
                key={alias.source}
                className="flex items-center justify-between py-1 px-2 rounded bg-muted/50"
              >
                <div className="flex items-center gap-2">
                  <Badge variant="outline" className="font-normal">
                    {alias.source}
                  </Badge>
                  <span className="text-xs text-muted-foreground">
                    forwards to
                  </span>
                </div>
                <Button
                  variant="ghost"
                  size="icon"
                  className="h-7 w-7"
                  onClick={() => handleDeleteAlias(alias.source)}
                  disabled={deleteAliasMutation.isPending}
                  aria-label={`Remove alias ${alias.source}`}
                >
                  {deleteAliasMutation.isPending ? (
                    <Loader2 className="h-3 w-3 animate-spin" />
                  ) : (
                    <Trash2 className="h-3 w-3 text-destructive" />
                  )}
                </Button>
              </div>
            ))}
          </div>
        )}
      </CardContent>
    </Card>
  );
}
