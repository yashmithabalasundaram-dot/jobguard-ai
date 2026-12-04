import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Search } from 'lucide-react';
import { JobCard } from '../components/JobCard';
import { jobsService } from '../services/endpoints';
import { useApp } from '../store/AppContext';
import { Job } from '../types';

export const JobsPage: React.FC = () => {
  const [query, setQuery] = useState('');
  const [workMode, setWorkMode] = useState('All');
  const [jobs, setJobs] = useState<Job[]>([]);
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();
  const { showToast } = useApp();

  const fetchJobs = async (qStr: string, mode: string) => {
    setLoading(true);
    try {
      const res = await jobsService.search({
        q: qStr || undefined,
        work_mode: mode === 'All' ? undefined : mode,
        limit: 50,
      });
      if (res.data?.success) {
        setJobs(res.data.data?.jobs || []);
      }
    } catch {
      showToast('Failed to load jobs');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    const timer = setTimeout(() => {
      fetchJobs(query.trim(), workMode);
    }, 220);
    return () => clearTimeout(timer);
  }, [query, workMode]);

  const handleToggleSave = async (job: Job) => {
    try {
      await jobsService.toggleSave(job.id);
      setJobs((prev) => prev.map((j) => (j.id === job.id ? { ...j, isSaved: !j.isSaved } : j)));
    } catch {
      showToast('Unable to update bookmark');
    }
  };

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-extrabold">Search Job Roles</h1>
        <p className="text-sm text-slate-500 dark:text-slate-300">
          Personalized to your target role, skills, and upcoming deadlines
        </p>
      </div>

      <div className="flex flex-col gap-3 sm:flex-row">
        <div className="relative flex-1">
          <Search className="absolute left-3.5 top-3 h-4 w-4 text-slate-400" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search by role, company, skills..."
            className="w-full rounded-2xl border border-slate-200 bg-white py-2.5 pl-10 pr-4 text-sm outline-none focus:border-indigo-500 dark:border-indigo-500/30 dark:bg-[#111836]"
          />
        </div>
        <select
          value={workMode}
          onChange={(e) => setWorkMode(e.target.value)}
          className="rounded-2xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-medium outline-none focus:border-indigo-500 dark:border-indigo-500/30 dark:bg-[#111836]"
        >
          <option value="All">All Work Modes</option>
          <option value="Remote">Remote</option>
          <option value="Hybrid">Hybrid</option>
          <option value="On-Site">On-Site</option>
        </select>
      </div>

      {loading ? (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {[1, 2, 3, 4].map((n) => (
            <div key={n} className="h-40 animate-pulse rounded-2xl bg-slate-200 dark:bg-indigo-950/60" />
          ))}
        </div>
      ) : jobs.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 p-10 text-center text-sm text-slate-500 dark:border-indigo-500/30">
          No matching job roles found.
        </div>
      ) : (
        <>
          <p className="text-xs font-semibold text-slate-500 dark:text-indigo-200">Results ({jobs.length})</p>
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
            {jobs.map((job) => (
              <JobCard
                key={job.id}
                job={job}
                onSelect={(j) => navigate(`/jobs/${encodeURIComponent(j.id)}`, { state: { job: j } })}
                onToggleSave={handleToggleSave}
              />
            ))}
          </div>
        </>
      )}
    </div>
  );
};
