import { useState } from 'react';
import { Globe, Trash2, Search, Plus } from 'lucide-react';
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Skeleton } from '@/components/ui/skeleton';
import { AddDomainDialog } from './AddDomainDialog';
import { DeleteDomainDialog } from './DeleteDomainDialog';

interface DomainListProps {
  domains: string[];
  isLoading: boolean;
  selectedDomain?: string;
  onSelectDomain?: (domain: string) => void;
}

export function DomainList({ domains, isLoading, selectedDomain, onSelectDomain }: DomainListProps) {
  const [searchQuery, setSearchQuery] = useState('');
  const [addDialogOpen, setAddDialogOpen] = useState(false);
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false);
  const [domainToDelete, setDomainToDelete] = useState<string | null>(null);

  const filteredDomains = domains.filter((domain) =>
    domain.toLowerCase().includes(searchQuery.toLowerCase())
  );

  const handleDeleteClick = (domain: string) => {
    setDomainToDelete(domain);
    setDeleteDialogOpen(true);
  };

  const handleRowClick = (domain: string) => {
    onSelectDomain?.(domain);
  };

  if (isLoading) {
    return (
      <div className="space-y-4">
        <div className="flex items-center justify-between gap-4">
          <Skeleton className="h-10 w-64" />
          <Skeleton className="h-10 w-32" />
        </div>
        <div className="rounded-lg border">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Domain</TableHead>
                <TableHead className="w-20">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {[1, 2, 3, 4, 5].map((i) => (
                <TableRow key={i}>
                  <TableCell>
                    <Skeleton className="h-4 w-48" />
                  </TableCell>
                  <TableCell>
                    <Skeleton className="h-8 w-8" />
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div className="relative w-full sm:w-64">
          <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
          <Input
            placeholder="Search domains..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            className="pl-9"
            aria-label="Search domains"
          />
        </div>
        <Button onClick={() => setAddDialogOpen(true)}>
          <Plus className="h-4 w-4 mr-2" />
          Add Domain
        </Button>
      </div>

      <div className="rounded-lg border bg-card">
        {filteredDomains.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-12 text-center">
            <Globe className="h-12 w-12 text-muted-foreground mb-4" />
            <h3 className="text-lg font-medium">No domains found</h3>
            <p className="text-sm text-muted-foreground mt-1">
              {searchQuery
                ? 'Try adjusting your search query'
                : 'Add your first domain to get started'}
            </p>
            {!searchQuery && (
              <Button
                className="mt-4"
                onClick={() => setAddDialogOpen(true)}
              >
                <Plus className="h-4 w-4 mr-2" />
                Add Domain
              </Button>
            )}
          </div>
        ) : (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Domain Name</TableHead>
                <TableHead className="w-20 text-right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {filteredDomains.map((domain) => (
                <TableRow
                  key={domain}
                  className={`cursor-pointer ${selectedDomain === domain ? 'bg-muted' : ''}`}
                  onClick={() => handleRowClick(domain)}
                >
                  <TableCell>
                    <div className="flex items-center gap-2">
                      <Globe className="h-4 w-4 text-muted-foreground" />
                      <span className="font-medium">{domain}</span>
                      {selectedDomain === domain && (
                        <span className="text-xs text-muted-foreground">(selected for DNS helper)</span>
                      )}
                    </div>
                  </TableCell>
                  <TableCell className="text-right">
                    <Button
                      variant="ghost"
                      size="icon"
                      onClick={(e) => {
                        e.stopPropagation();
                        handleDeleteClick(domain);
                      }}
                      aria-label={`Delete domain ${domain}`}
                    >
                      <Trash2 className="h-4 w-4 text-destructive" />
                    </Button>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </div>

      <div className="text-sm text-muted-foreground">
        {filteredDomains.length} of {domains.length} domain(s)
      </div>

      <AddDomainDialog
        open={addDialogOpen}
        onOpenChange={setAddDialogOpen}
      />

      <DeleteDomainDialog
        open={deleteDialogOpen}
        onOpenChange={setDeleteDialogOpen}
        domain={domainToDelete}
      />
    </div>
  );
}
