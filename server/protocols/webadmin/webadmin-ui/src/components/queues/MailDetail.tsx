import { X, Clock, User, Users, Trash2, Play, Loader2 } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { useDeleteMails, useForceDelivery } from '@/api/queues';
import { toast } from '@/hooks/useToast';
import { getErrorMessage } from '@/api/client';
import { formatDistanceToNow, format } from 'date-fns';
import type { QueueMail } from '@/types';

interface MailDetailProps {
  mail: QueueMail | null;
  queueName: string | null;
  onClose: () => void;
  onActionComplete: () => void;
}

export function MailDetail({ mail, queueName, onClose, onActionComplete }: MailDetailProps) {
  const deleteMutation = useDeleteMails();
  const forceDeliveryMutation = useForceDelivery();

  if (!mail) return null;

  const handleDelete = async () => {
    if (!queueName) return;

    try {
      await deleteMutation.mutateAsync({
        queueName,
        filters: { name: mail.name },
      });
      toast({
        title: 'Mail deleted',
        description: `Mail ${mail.name} has been removed from the queue.`,
        variant: 'success',
      });
      onClose();
      onActionComplete();
    } catch (error) {
      toast({
        title: 'Failed to delete mail',
        description: getErrorMessage(error),
        variant: 'destructive',
      });
    }
  };

  const handleForceDelivery = async () => {
    if (!queueName) return;

    try {
      await forceDeliveryMutation.mutateAsync(queueName);
      toast({
        title: 'Delivery forced',
        description: 'Delayed mails will be delivered immediately.',
        variant: 'success',
      });
      onClose();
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
    <div className="fixed inset-0 z-50 bg-black/50" onClick={onClose}>
      <div
        className="fixed right-0 top-0 h-full w-full max-w-md bg-background shadow-xl overflow-y-auto animate-in slide-in-from-right"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div className="sticky top-0 bg-background border-b p-4 flex items-center justify-between">
          <h2 className="text-lg font-semibold">Mail Details</h2>
          <Button variant="ghost" size="icon" onClick={onClose} aria-label="Close">
            <X className="h-4 w-4" />
          </Button>
        </div>

        {/* Content */}
        <div className="p-4 space-y-4">
          {/* Mail Name */}
          <Card>
            <CardHeader className="pb-2">
              <CardTitle className="text-sm font-medium">Mail ID</CardTitle>
            </CardHeader>
            <CardContent>
              <code className="text-sm bg-muted px-2 py-1 rounded break-all">
                {mail.name}
              </code>
            </CardContent>
          </Card>

          {/* Sender */}
          <Card>
            <CardHeader className="pb-2">
              <CardTitle className="text-sm font-medium flex items-center gap-2">
                <User className="h-4 w-4" />
                Sender
              </CardTitle>
            </CardHeader>
            <CardContent>
              <Badge variant="outline">{mail.sender}</Badge>
            </CardContent>
          </Card>

          {/* Recipients */}
          <Card>
            <CardHeader className="pb-2">
              <CardTitle className="text-sm font-medium flex items-center gap-2">
                <Users className="h-4 w-4" />
                Recipients ({mail.recipients.length})
              </CardTitle>
            </CardHeader>
            <CardContent>
              <div className="flex flex-wrap gap-2">
                {mail.recipients.map((recipient) => (
                  <Badge key={recipient} variant="secondary">
                    {recipient}
                  </Badge>
                ))}
              </div>
            </CardContent>
          </Card>

          {/* Delivery Status */}
          <Card>
            <CardHeader className="pb-2">
              <CardTitle className="text-sm font-medium flex items-center gap-2">
                <Clock className="h-4 w-4" />
                Delivery Status
              </CardTitle>
            </CardHeader>
            <CardContent>
              {mail.nextDelivery ? (
                <div className="space-y-2">
                  <Badge variant="warning">Delayed</Badge>
                  <p className="text-sm text-muted-foreground">
                    Scheduled for: {format(new Date(mail.nextDelivery), 'PPpp')}
                  </p>
                  <p className="text-sm text-muted-foreground">
                    ({formatDistanceToNow(new Date(mail.nextDelivery), { addSuffix: true })})
                  </p>
                </div>
              ) : (
                <Badge variant="success">Ready for delivery</Badge>
              )}
            </CardContent>
          </Card>

          {/* Actions */}
          <div className="flex gap-2 pt-4 border-t">
            {mail.nextDelivery && (
              <Button
                variant="outline"
                className="flex-1"
                onClick={handleForceDelivery}
                disabled={isLoading}
              >
                {forceDeliveryMutation.isPending ? (
                  <Loader2 className="h-4 w-4 mr-2 animate-spin" />
                ) : (
                  <Play className="h-4 w-4 mr-2" />
                )}
                Force Delivery
              </Button>
            )}
            <Button
              variant="destructive"
              className="flex-1"
              onClick={handleDelete}
              disabled={isLoading}
            >
              {deleteMutation.isPending ? (
                <Loader2 className="h-4 w-4 mr-2 animate-spin" />
              ) : (
                <Trash2 className="h-4 w-4 mr-2" />
              )}
              Delete Mail
            </Button>
          </div>
        </div>
      </div>
    </div>
  );
}
