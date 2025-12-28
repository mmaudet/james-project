import { useState } from 'react';
import { Download, Loader2 } from 'lucide-react';
import { Button } from '@/components/ui/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import { Select, SelectOption } from '@/components/ui/select';
import { exportLogs } from '@/api/logs';
import { toast } from '@/hooks/useToast';
import { getErrorMessage } from '@/api/client';
import type { LogFilters } from '@/types';

interface LogExportProps {
  filters: LogFilters;
}

export function LogExport({ filters }: LogExportProps) {
  const [dialogOpen, setDialogOpen] = useState(false);
  const [format, setFormat] = useState<'json' | 'text'>('json');
  const [isExporting, setIsExporting] = useState(false);

  const handleExport = async () => {
    setIsExporting(true);
    try {
      const blob = await exportLogs(format, filters);

      // Create download link
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `logs-${new Date().toISOString().split('T')[0]}.${format === 'json' ? 'json' : 'txt'}`;
      document.body.appendChild(a);
      a.click();
      document.body.removeChild(a);
      window.URL.revokeObjectURL(url);

      toast({
        title: 'Export successful',
        description: 'Logs have been exported successfully.',
        variant: 'success',
      });
      setDialogOpen(false);
    } catch (error) {
      toast({
        title: 'Export failed',
        description: getErrorMessage(error),
        variant: 'destructive',
      });
    } finally {
      setIsExporting(false);
    }
  };

  return (
    <>
      <Button variant="outline" size="sm" onClick={() => setDialogOpen(true)}>
        <Download className="h-4 w-4 mr-1" />
        Export
      </Button>

      <Dialog open={dialogOpen} onOpenChange={setDialogOpen}>
        <DialogContent className="sm:max-w-[400px]">
          <DialogHeader>
            <DialogTitle>Export Logs</DialogTitle>
            <DialogDescription>
              Export filtered logs to a file for offline analysis.
            </DialogDescription>
          </DialogHeader>

          <div className="space-y-4 py-4">
            <div className="space-y-2">
              <label className="text-sm font-medium">Format</label>
              <Select
                value={format}
                onChange={(e) => setFormat(e.target.value as 'json' | 'text')}
                aria-label="Export format"
              >
                <SelectOption value="json">JSON (structured)</SelectOption>
                <SelectOption value="text">Plain Text</SelectOption>
              </Select>
            </div>

            <div className="text-sm text-muted-foreground">
              <p>Current filters will be applied to the export:</p>
              <ul className="mt-2 space-y-1">
                <li>Level: {filters.level || 'All'}</li>
                <li>Component: {filters.component || 'All'}</li>
                <li>Search: {filters.search || 'None'}</li>
              </ul>
            </div>
          </div>

          <DialogFooter>
            <Button
              variant="outline"
              onClick={() => setDialogOpen(false)}
              disabled={isExporting}
            >
              Cancel
            </Button>
            <Button onClick={handleExport} disabled={isExporting}>
              {isExporting ? (
                <Loader2 className="h-4 w-4 mr-2 animate-spin" />
              ) : (
                <Download className="h-4 w-4 mr-2" />
              )}
              Export
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </>
  );
}
