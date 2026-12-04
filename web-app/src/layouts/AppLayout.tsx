import React, { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  Bell,
  Bookmark,
  Briefcase,
  ClipboardCheck,
  GraduationCap,
  Home,
  Lock,
  LogOut,
  Menu,
  Moon,
  Search,
  Settings,
  Shield,
  Sparkles,
  Sun,
  User as UserIcon,
  X,
} from 'lucide-react';
import { BrandLogo } from '../components/BrandLogo';
import { useApp } from '../store/AppContext';

const navItems = [
  { to: '/dashboard', label: 'Home', icon: Home },
  { to: '/jobs', label: 'Search Jobs', icon: Search },
  { to: '/saved', label: 'Saved Jobs', icon: Bookmark },
  { to: '/tracker', label: 'Tracker', icon: ClipboardCheck },
  { to: '/vault', label: 'Office Vault', icon: Lock },
  { to: '/ai', label: 'AI & Skills', icon: Sparkles },
  { to: '/placements', label: 'Placements', icon: GraduationCap },
  { to: '/profile', label: 'Profile', icon: UserIcon },
  { to: '/settings', label: 'Settings', icon: Settings },
  { to: '/admin/scraping', label: 'Admin Scraper', icon: Shield },
];

export const AppLayout: React.FC = () => {
  const { user, darkMode, toggleTheme, logout } = useApp();
  const navigate = useNavigate();
  const [mobileOpen, setMobileOpen] = useState(false);

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 dark:aurora-bg dark:text-slate-100">
      {/* Mobile topbar */}
      <header className="sticky top-0 z-30 flex items-center justify-between border-b border-slate-200 bg-white/90 px-4 py-3 backdrop-blur dark:border-indigo-500/20 dark:bg-[#070D22]/90 lg:hidden">
        <div className="flex items-center gap-2.5">
          <BrandLogo size={34} />
          <span className="font-bold tracking-tight">JobGuard AI</span>
        </div>
        <div className="flex items-center gap-2">
          <button onClick={toggleTheme} className="rounded-lg p-2 hover:bg-slate-100 dark:hover:bg-white/10">
            {darkMode ? <Sun className="h-5 w-5 text-amber-300" /> : <Moon className="h-5 w-5 text-indigo-600" />}
          </button>
          <button onClick={() => navigate('/notifications')} className="rounded-lg p-2 hover:bg-slate-100 dark:hover:bg-white/10">
            <Bell className="h-5 w-5" />
          </button>
          <button onClick={() => setMobileOpen(!mobileOpen)} className="rounded-lg p-2 hover:bg-slate-100 dark:hover:bg-white/10">
            {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
          </button>
        </div>
      </header>

      <div className="mx-auto flex max-w-7xl">
        {/* Desktop Sidebar */}
        <aside
          className={`${
            mobileOpen ? 'fixed inset-y-0 left-0 z-40 block' : 'hidden'
          } w-64 shrink-0 border-r border-slate-200 bg-white p-4 dark:border-indigo-500/20 dark:bg-[#0B112B]/95 lg:sticky lg:top-0 lg:block lg:h-screen`}
        >
          <div className="mb-6 flex items-center gap-3 px-2">
            <BrandLogo size={40} />
            <div>
              <h1 className="text-base font-extrabold tracking-tight text-slate-900 dark:text-white">JobGuard AI</h1>
              <p className="text-[11px] font-medium text-emerald-600 dark:text-emerald-400">AI Guard Active</p>
            </div>
          </div>

          <nav className="space-y-1">
            {navItems.map(({ to, label, icon: Icon }) => (
              <NavLink
                key={to}
                to={to}
                onClick={() => setMobileOpen(false)}
                className={({ isActive }) =>
                  `flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition ${
                    isActive
                      ? 'bg-indigo-600 text-white shadow-sm'
                      : 'text-slate-600 hover:bg-indigo-50 hover:text-indigo-700 dark:text-slate-300 dark:hover:bg-white/10 dark:hover:text-white'
                  }`
                }
              >
                <Icon className="h-4 w-4 shrink-0" />
                {label}
              </NavLink>
            ))}
          </nav>

          <div className="mt-6 border-t border-slate-200 pt-4 dark:border-indigo-500/20">
            <div className="mb-3 flex items-center gap-2.5 px-2">
              <div className="flex h-9 w-9 items-center justify-center rounded-full bg-indigo-600 text-sm font-bold text-white">
                {(user?.full_name || 'U').charAt(0).toUpperCase()}
              </div>
              <div className="min-w-0">
                <p className="truncate text-sm font-semibold">{user?.full_name || 'Job Seeker'}</p>
                <p className="truncate text-xs text-slate-500 dark:text-slate-400">{user?.email || ''}</p>
              </div>
            </div>
            <div className="flex gap-2">
              <button
                onClick={toggleTheme}
                className="flex flex-1 items-center justify-center gap-1.5 rounded-xl border border-slate-200 py-2 text-xs font-medium hover:bg-slate-100 dark:border-indigo-500/30 dark:hover:bg-white/10"
              >
                {darkMode ? <Sun className="h-4 w-4 text-amber-300" /> : <Moon className="h-4 w-4 text-indigo-600" />}
                {darkMode ? 'Light' : 'Dark'}
              </button>
              <button
                onClick={handleLogout}
                className="flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-rose-50 py-2 text-xs font-semibold text-rose-600 hover:bg-rose-100 dark:bg-rose-500/15 dark:text-rose-300"
              >
                <LogOut className="h-4 w-4" />
                Logout
              </button>
            </div>
          </div>
        </aside>

        {/* Main Content */}
        <main className="min-w-0 flex-1 p-4 sm:p-6 lg:p-8">
          <div className="mb-6 hidden items-center justify-between lg:flex">
            <div className="flex items-center gap-2 text-xs font-medium text-slate-500 dark:text-indigo-200/80">
              <Briefcase className="h-4 w-4 text-indigo-500" />
              Connected to Live JobGuard AI PHP + MySQL Backend
            </div>
            <button
              onClick={() => navigate('/notifications')}
              className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold shadow-sm hover:border-indigo-400 dark:border-indigo-500/30 dark:bg-[#111836]"
            >
              <Bell className="h-4 w-4 text-indigo-500" />
              Notifications
            </button>
          </div>
          <Outlet />
        </main>
      </div>
    </div>
  );
};
