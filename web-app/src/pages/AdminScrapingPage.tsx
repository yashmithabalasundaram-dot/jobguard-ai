import React, { useEffect, useState } from 'react';
import { RefreshCw, Shield } from 'lucide-react';
import { profileService } from '../services/endpoints';
import { useApp } from '../store/AppContext';

export const AdminScrapingPage: React.FC = () => {
  const [status, setStatus] = useState<any>(null);
  const [running, setRunning] = useState(false);
  const { showToast } = useApp();

  const load = () => {
    profileService.scrapingStatus().then((r) => r.data?.success && setStatus(r.data.data)).catch(() => {});
  };

  useEffect(() => {
    load();
  }, []);

  const trigger = async () => {
    setRunning(true);
    try {
      await profileService.triggerScrape();
      showToast('Scrape cycle completed');
      load();
    } catch {
      showToast('Unable to trigger scrape');
    } finally {
      setRunning(false);
    }
  };

  return (
    <div className="space-y-5">
      <div className="flex items-center justify-between">
        <h1 className="flex items-center gap-2 text-2xl font-extrabold">
          <Shield className="h-6 w-6 text-indigo-500" /> Admin Job Scraper Status
        </h1>
        <button onClick={trigger} disabled={running} className="inline-flex items-center gap-2 rounded-xl bg-indigo-600 px-4 py-2 text-xs font-bold text-white">
          <RefreshCw className={`h-4 w-4 ${running ? 'animate-spin' : ''}`} /> {running ? 'Running...' : 'Trigger Scrape'}
        </button>
      </div>
      <pre className="overflow-auto rounded-2xl border border-slate-200 bg-white p-5 text-xs dark:border-indigo-500/20 dark:bg-[#111836]">
        {status ? JSON.stringify(status, null, 2) : 'Loading scraping telemetry...'}
      </pre>
    </div>
  );
};
