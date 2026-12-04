import React, { useEffect, useState } from 'react';
import { Bell, Moon, Sun } from 'lucide-react';
import { profileService } from '../services/endpoints';
import { useApp } from '../store/AppContext';

export const SettingsPage: React.FC = () => {
  const { darkMode, toggleTheme, showToast } = useApp();
  const [emailAlerts, setEmailAlerts] = useState(true);
  const [whatsappAlerts, setWhatsappAlerts] = useState(true);

  useEffect(() => {
    profileService.notificationPrefs().then((r) => {
      if (r.data?.success && r.data.data) {
        setEmailAlerts(Boolean(r.data.data.email_alerts ?? true));
        setWhatsappAlerts(Boolean(r.data.data.whatsapp_alerts ?? true));
      }
    }).catch(() => {});
  }, []);

  const saveAlerts = async (nextEmail: boolean, nextWa: boolean) => {
    setEmailAlerts(nextEmail);
    setWhatsappAlerts(nextWa);
    try {
      await profileService.saveNotificationPrefs({ email_alerts: nextEmail, whatsapp_alerts: nextWa });
      showToast('Alert preferences updated');
    } catch {
      showToast('Failed to update alert preferences');
    }
  };

  return (
    <div className="mx-auto max-w-2xl space-y-5">
      <h1 className="text-2xl font-extrabold">Settings & Privacy</h1>

      <div className="flex items-center justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-indigo-500/20 dark:bg-[#111836]">
        <div className="flex items-center gap-3">
          {darkMode ? <Moon className="h-5 w-5 text-indigo-400" /> : <Sun className="h-5 w-5 text-amber-500" />}
          <div>
            <p className="font-bold">Appearance Theme</p>
            <p className="text-xs text-slate-500 dark:text-slate-300">{darkMode ? 'Dark Aurora Theme' : 'Light Clean Theme'}</p>
          </div>
        </div>
        <button onClick={toggleTheme} className="rounded-xl bg-indigo-600 px-4 py-2 text-xs font-bold text-white">
          Switch to {darkMode ? 'Light' : 'Dark'}
        </button>
      </div>

      <div className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-indigo-500/20 dark:bg-[#111836]">
        <div className="flex items-center gap-2 font-bold">
          <Bell className="h-5 w-5 text-indigo-500" /> Encrypted Job Lifecycle Alerts
        </div>
        <label className="flex items-center justify-between text-sm">
          <span>Email Alerts (PHPMailer • Applied / Interview / Selected)</span>
          <input type="checkbox" checked={emailAlerts} onChange={(e) => saveAlerts(e.target.checked, whatsappAlerts)} className="h-4 w-4 accent-indigo-600" />
        </label>
        <label className="flex items-center justify-between text-sm">
          <span>WhatsApp Alerts (Server-only encrypted status updates)</span>
          <input type="checkbox" checked={whatsappAlerts} onChange={(e) => saveAlerts(emailAlerts, e.target.checked)} className="h-4 w-4 accent-indigo-600" />
        </label>
      </div>
    </div>
  );
};
