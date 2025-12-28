import { NavLink } from 'react-router-dom';
import {
  LayoutDashboard,
  Globe,
  Users,
  Settings,
  Mail,
  Inbox,
  FileText,
  X,
} from 'lucide-react';
import { cn } from '@/lib/utils';
import { Button } from '@/components/ui/button';

interface SidebarProps {
  isOpen: boolean;
  onClose: () => void;
}

const navigation = [
  { name: 'Dashboard', href: '/dashboard', icon: LayoutDashboard, enabled: true },
  { name: 'Domains', href: '/domains', icon: Globe, enabled: true },
  { name: 'Users', href: '/users', icon: Users, enabled: true },
  { name: 'Queues', href: '/queues', icon: Inbox, enabled: true },
  { name: 'Logs', href: '/logs', icon: FileText, enabled: true },
  { name: 'Settings', href: '/settings', icon: Settings, enabled: true },
];

export function Sidebar({ isOpen, onClose }: SidebarProps) {
  return (
    <>
      {/* Mobile overlay */}
      {isOpen && (
        <div
          className="fixed inset-0 z-40 bg-black/50 lg:hidden"
          onClick={onClose}
          aria-hidden="true"
        />
      )}

      {/* Sidebar */}
      <aside
        className={cn(
          'fixed inset-y-0 left-0 z-50 flex w-64 flex-col bg-card border-r transition-transform duration-300 ease-in-out lg:translate-x-0 lg:static lg:z-auto',
          isOpen ? 'translate-x-0' : '-translate-x-full'
        )}
      >
        {/* Logo */}
        <div className="flex h-16 items-center justify-between px-4 border-b">
          <div className="flex items-center gap-2">
            <Mail className="h-8 w-8 text-primary" />
            <div>
              <h1 className="text-lg font-bold text-foreground">Apache James</h1>
              <p className="text-xs text-muted-foreground">WebAdmin</p>
            </div>
          </div>
          <Button
            variant="ghost"
            size="icon"
            className="lg:hidden"
            onClick={onClose}
            aria-label="Close sidebar"
          >
            <X className="h-5 w-5" />
          </Button>
        </div>

        {/* Navigation */}
        <nav className="flex-1 space-y-1 p-4">
          {navigation.map((item) => (
            <NavLink
              key={item.name}
              to={item.href}
              onClick={onClose}
              className={({ isActive }) =>
                cn(
                  'flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
                  isActive
                    ? 'bg-primary text-primary-foreground'
                    : 'text-muted-foreground hover:bg-accent hover:text-accent-foreground',
                  !item.enabled && 'pointer-events-none opacity-50'
                )
              }
              aria-disabled={!item.enabled}
            >
              <item.icon className="h-5 w-5" />
              {item.name}
              {!item.enabled && (
                <span className="ml-auto text-xs">(Soon)</span>
              )}
            </NavLink>
          ))}
        </nav>

        {/* Footer */}
        <div className="border-t p-4">
          <p className="text-xs text-muted-foreground text-center">
            Apache James Mail Server
          </p>
        </div>
      </aside>
    </>
  );
}
