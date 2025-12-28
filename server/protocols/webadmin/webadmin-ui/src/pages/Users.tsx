import { UserList } from '@/components/users/UserList';
import { useUsers } from '@/api/users';

export function Users() {
  const { data: users, isLoading } = useUsers();

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Users</h1>
        <p className="text-muted-foreground">
          Manage user accounts, quotas, and email aliases.
        </p>
      </div>

      <UserList users={users ?? []} isLoading={isLoading} />
    </div>
  );
}
