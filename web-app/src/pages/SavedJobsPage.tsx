import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { JobCard } from '../components/JobCard';
import { jobsService } from '../services/endpoints';
import { useApp } from '../store/AppContext';
import { Job } from '../types';

export const SavedJobsPage: React.FC = () => {
  const [jobs, setJobs] = useState<Job[]>([]);
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();
  const { showToast } = useApp();

  const load = async () => {
    try {
      const res = await jobsService.savedList();
      if (res.data?.success) setJobs(res.data.data?.jobs || res.data.data || []);
    } catch {
      showToast('Failed to load saved jobs');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handleToggle = async (job: Job) => {
    await jobsService.toggleSave(job.id);
    load();
  };

  return (
    <div className="space-y-5">
      <h1 className="text-2xl font-extrabold">Saved Jobs ({jobs.length})</h1>
      {loading ? (
        <div className="h-40 animate-pulse rounded-2xl bg-slate-200 dark:bg-indigo-950/60" />
      ) : jobs.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 p-10 text-center text-sm text-slate-500 dark:border-indigo-500/30">
          No saved jobs yet. Bookmark any job from Home or Search.
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {jobs.map((job) => (
            <JobCard
              key={job.id}
              job={{ ...job, isSaved: true }}
              onSelect={(j) => navigate(`/jobs/${encodeURIComponent(j.id)}`, { state: { job: j } })}
              onToggleSave={handleToggle}
            />
          ))}
        </div>
      )}
    </div>
  );
};
