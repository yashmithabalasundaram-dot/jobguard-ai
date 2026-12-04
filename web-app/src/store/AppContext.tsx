import React, { createContext, useContext, useEffect, useState } from 'react';
import { User } from '../types';
import { authService } from '../services/endpoints';

interface AppContextType {
  user: User | null;
  token: string | null;
  darkMode: boolean;
  toggleTheme: () => void;
  setSession: (token: string, user: User) => void;
  logout: () => Promise<void>;
  toast: string | null;
  showToast: (msg: string) => void;
}

const AppContext = createContext<AppContextType | undefined>(undefined);

export const AppProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [token, setToken] = useState<string | null>(() => localStorage.getItem('jg_auth_token'));
  const [user, setUser] = useState<User | null>(() => {
    const raw = localStorage.getItem('jg_user');
    try {
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });
  const [darkMode, setDarkMode] = useState<boolean>(() => localStorage.getItem('jg_theme') !== 'light');
  const [toast, setToast] = useState<string | null>(null);

  useEffect(() => {
    const root = document.documentElement;
    if (darkMode) {
      root.classList.add('dark');
      localStorage.setItem('jg_theme', 'dark');
    } else {
      root.classList.remove('dark');
      localStorage.setItem('jg_theme', 'light');
    }
  }, [darkMode]);

  const showToast = (msg: string) => {
    setToast(msg);
    setTimeout(() => setToast(null), 3200);
  };

  const setSession = (newToken: string, newUser: User) => {
    localStorage.setItem('jg_auth_token', newToken);
    localStorage.setItem('jg_user', JSON.stringify(newUser));
    setToken(newToken);
    setUser(newUser);
  };

  const logout = async () => {
    try {
      await authService.logout();
    } catch {
      // ignore
    }
    localStorage.removeItem('jg_auth_token');
    localStorage.removeItem('jg_user');
    setToken(null);
    setUser(null);
  };

  return (
    <AppContext.Provider
      value={{
        user,
        token,
        darkMode,
        toggleTheme: () => setDarkMode((d) => !d),
        setSession,
        logout,
        toast,
        showToast,
      }}
    >
      {children}
      {toast && (
        <div className="fixed bottom-6 right-6 z-50 rounded-xl bg-indigo-950 px-4 py-3 text-sm font-medium text-white shadow-xl ring-1 ring-indigo-400/40">
          {toast}
        </div>
      )}
    </AppContext.Provider>
  );
};

export const useApp = () => {
  const ctx = useContext(AppContext);
  if (!ctx) throw new Error('useApp must be used inside AppProvider');
  return ctx;
};
