import React, { useEffect, useState } from 'react';
import { CheckCircle2, Clock } from 'lucide-react';
import { applicationsService } from '../services/endpoints';
import { useApp } from '../store/AppContext';
import { JobApplication } from '../types';

const STAGES = ['All', 'Visited', 'Applied', 'Under Review', 'Interview', 'Selected'];

export const TrackerPage: React.FC = () => {
  const [apps, setApps] = useState<JobApplication[]>([]);
  const [filter, setFilter] = useState('All');
  const [loading, setLoading] = useState(true);
  const { showToast } = useApp();

  const load = async () => {
    try {
      const res = await applicationsService.list();
      if (res.data?.success) setApps(res.data.data?.applications || res.data.data || []);
    } catch {
      showToast('Failed to load applications');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const updateStatus = async (app: JobApplication, status: string) => {
    try {
      await applicationsService.updateStatus({ application_id: app.id, job_id: app.job_id, status });
      showToast(`Status updated to ${status}`);
      load();
    } catch {
      showToast('Unable to update status');
    }
  };

  const filtered = filter === 'All' ? apps : apps.filter((a) => (a.status || '').toLowerCase().includes(filter.toLowerCase()));

  return (
    <div className="space-y-5">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-extrabold">Application Tracker ({apps.length})</h1>
          <p className="text-xs text-emerald-600 dark:text-emerald-400">
            AI Activity Tracker: Active • Encrypted Email & WhatsApp updates enabled
          </p>
        </div>
      </div>

      <div className="flex flex-wrap gap-2">
        {STAGES.map((st) => (
          <button
            key={st}
            onClick={() => setFilter(st)}
            className={`rounded-full px-4 py-1.5 text-xs font-semibold transition ${
              filter === st
                ? 'bg-indigo-600 text-white'
                : 'border border-slate-200 bg-white text-slate-600 dark:border-indigo-500/30 dark:bg-[#111836] dark:text-slate-300'
            }`}
          >
            {st}
          </button>
        ))}
      </div>

      {loading ? (
        <div className="h-40 animate-pulse rounded-2xl bg-slate-200 dark:bg-indigo-950/60" />
      ) : filtered.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 p-10 text-center text-sm text-slate-500 dark:border-indigo-500/30">
          No applications in this stage yet.
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {filtered.map((app) => (
            <div key={app.id} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-indigo-500/20 dark:bg-[#111836]">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <h3 className="font-bold">{app.job_title}</h3>
                  <p className="text-sm text-slate-500 dark:text-slate-300">{app.company_name}</p>
                </div>
                <span className="inline-flex items-center gap-1 rounded-full bg-amber-50 px-3 py-1 text-xs font-semibold text-amber-700 dark:bg-amber-500/20 dark:text-amber-300">
                  <Clock className="h-3.5 w-3.5" />
                  {app.status}
                </span>
              </div>
              <div className="mt-4 flex flex-wrap gap-2">
                {app.status === 'Portal Visited' && (
                  <button
                    onClick={() => updateStatus(app, 'Applied')}
                    className="inline-flex items-center gap-1 rounded-xl bg-indigo-600 px-3.5 py-2 text-xs font-bold text-white hover:bg-indigo-700"
                  >
                    <CheckCircle2 className="h-4 w-4" /> Confirm I Submitted
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
