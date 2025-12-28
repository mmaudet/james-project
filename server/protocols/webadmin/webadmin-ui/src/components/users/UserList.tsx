import { useState } from 'react';
import { Users, Trash2, Search, Plus, Key, Mail as MailIcon, ChevronDown, ChevronRight } from 'lucide-react';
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
import { Badge } from '@/components/ui/badge';
import { UserForm } from './UserForm';
import { DeleteUserDialog } from './DeleteUserDialog';
import { UserQuota } from './UserQuota';
import { AliasManager } from './AliasManager';
import { useDebounce } from '@/hooks/useDebounce';
import { useUserQuota } from '@/api/users';
import { useAliasesForUser } from '@/api/aliases';

interface UserListProps {
  users: string[];
  isLoading: boolean;
}

export function UserList({ users, isLoading }: UserListProps) {
  const [searchQuery, setSearchQuery] = useState('');
  const [addDialogOpen, setAddDialogOpen] = useState(false);
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false);
  const [passwordDialogOpen, setPasswordDialogOpen] = useState(false);
  const [selectedUser, setSelectedUser] = useState<string | null>(null);
  const [expandedUser, setExpandedUser] = useState<string | null>(null);

  const debouncedSearch = useDebounce(searchQuery, 300);

  const filteredUsers = users.filter((user) =>
    user.toLowerCase().includes(debouncedSearch.toLowerCase())
  );

  const { data: quotaData } = useUserQuota(expandedUser);
  const { data: aliasesData } = useAliasesForUser(expandedUser);

  const handleDeleteClick = (user: string) => {
    setSelectedUser(user);
    setDeleteDialogOpen(true);
  };

  const handlePasswordClick = (user: string) => {
    setSelectedUser(user);
    setPasswordDialogOpen(true);
  };

  const handleRowClick = (user: string) => {
    setExpandedUser(expandedUser === user ? null : user);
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
                <TableHead className="w-8"></TableHead>
                <TableHead>Email</TableHead>
                <TableHead>Aliases</TableHead>
                <TableHead className="w-32">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {[1, 2, 3, 4, 5].map((i) => (
                <TableRow key={i}>
                  <TableCell><Skeleton className="h-4 w-4" /></TableCell>
                  <TableCell><Skeleton className="h-4 w-48" /></TableCell>
                  <TableCell><Skeleton className="h-4 w-16" /></TableCell>
                  <TableCell><Skeleton className="h-8 w-24" /></TableCell>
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
            placeholder="Search users..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            className="pl-9"
            aria-label="Search users"
          />
        </div>
        <Button onClick={() => setAddDialogOpen(true)}>
          <Plus className="h-4 w-4 mr-2" />
          Add User
        </Button>
      </div>

      <div className="rounded-lg border bg-card">
        {filteredUsers.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-12 text-center">
            <Users className="h-12 w-12 text-muted-foreground mb-4" />
            <h3 className="text-lg font-medium">No users found</h3>
            <p className="text-sm text-muted-foreground mt-1">
              {searchQuery
                ? 'Try adjusting your search query'
                : 'Add your first user to get started'}
            </p>
            {!searchQuery && (
              <Button className="mt-4" onClick={() => setAddDialogOpen(true)}>
                <Plus className="h-4 w-4 mr-2" />
                Add User
              </Button>
            )}
          </div>
        ) : (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead className="w-8"></TableHead>
                <TableHead>Email</TableHead>
                <TableHead className="hidden md:table-cell">Aliases</TableHead>
                <TableHead className="w-32 text-right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {filteredUsers.map((user) => (
                <>
                  <TableRow
                    key={user}
                    className="cursor-pointer"
                    onClick={() => handleRowClick(user)}
                  >
                    <TableCell>
                      {expandedUser === user ? (
                        <ChevronDown className="h-4 w-4 text-muted-foreground" />
                      ) : (
                        <ChevronRight className="h-4 w-4 text-muted-foreground" />
                      )}
                    </TableCell>
                    <TableCell>
                      <div className="flex items-center gap-2">
                        <MailIcon className="h-4 w-4 text-muted-foreground" />
                        <span className="font-medium">{user}</span>
                      </div>
                    </TableCell>
                    <TableCell className="hidden md:table-cell">
                      {expandedUser === user && aliasesData ? (
                        <Badge variant="secondary">{aliasesData.length}</Badge>
                      ) : (
                        <Badge variant="outline">-</Badge>
                      )}
                    </TableCell>
                    <TableCell className="text-right">
                      <div className="flex justify-end gap-1" onClick={(e) => e.stopPropagation()}>
                        <Button
                          variant="ghost"
                          size="icon"
                          onClick={() => handlePasswordClick(user)}
                          aria-label={`Change password for ${user}`}
                        >
                          <Key className="h-4 w-4" />
                        </Button>
                        <Button
                          variant="ghost"
                          size="icon"
                          onClick={() => handleDeleteClick(user)}
                          aria-label={`Delete user ${user}`}
                        >
                          <Trash2 className="h-4 w-4 text-destructive" />
                        </Button>
                      </div>
                    </TableCell>
                  </TableRow>
                  {expandedUser === user && (
                    <TableRow key={`${user}-expanded`}>
                      <TableCell colSpan={4} className="bg-muted/30 p-4">
                        <div className="grid gap-6 md:grid-cols-2">
                          <UserQuota username={user} quota={quotaData} />
                          <AliasManager
                            username={user}
                            aliases={aliasesData ?? []}
                          />
                        </div>
                      </TableCell>
                    </TableRow>
                  )}
                </>
              ))}
            </TableBody>
          </Table>
        )}
      </div>

      <div className="text-sm text-muted-foreground">
        {filteredUsers.length} of {users.length} user(s)
      </div>

      <UserForm
        open={addDialogOpen}
        onOpenChange={setAddDialogOpen}
        mode="create"
      />

      <UserForm
        open={passwordDialogOpen}
        onOpenChange={setPasswordDialogOpen}
        mode="password"
        username={selectedUser ?? undefined}
      />

      <DeleteUserDialog
        open={deleteDialogOpen}
        onOpenChange={setDeleteDialogOpen}
        username={selectedUser}
      />
    </div>
  );
}
