import React, { useEffect, useState } from 'react';
import { Bell, CheckCheck } from 'lucide-react';
import { profileService } from '../services/endpoints';
import { NotificationItem } from '../types';

export const NotificationsPage: React.FC = () => {
  const [items, setItems] = useState<NotificationItem[]>([]);

  const load = () => {
    profileService.notifications().then((r) => {
      if (r.data?.success) setItems(r.data.data?.notifications || r.data.data || []);
    }).catch(() => {});
  };

  useEffect(() => {
    load();
  }, []);

  const markAllRead = async () => {
    await profileService.markRead();
    load();
  };

  return (
    <div className="mx-auto max-w-3xl space-y-5">
      <div className="flex items-center justify-between">
        <h1 className="flex items-center gap-2 text-2xl font-extrabold">
          <Bell className="h-6 w-6 text-indigo-500" /> Notifications
        </h1>
        <button onClick={markAllRead} className="inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 px-3.5 py-2 text-xs font-bold text-white">
          <CheckCheck className="h-4 w-4" /> Mark All Read
        </button>
      </div>
      {items.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 p-8 text-center text-sm text-slate-500">No notifications yet.</div>
      ) : (
        <div className="space-y-3">
          {items.map((n) => (
            <div key={n.id} className={`rounded-2xl border p-4 ${n.is_read ? 'border-slate-200 bg-white dark:border-indigo-500/20 dark:bg-[#111836]' : 'border-indigo-400 bg-indigo-50/70 dark:bg-indigo-950/60'}`}>
              <p className="font-bold text-sm">{n.title}</p>
              <p className="mt-1 text-xs text-slate-600 dark:text-slate-300">{n.message}</p>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
