import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bookmark, Briefcase, GraduationCap, Search, Sparkles, Upload } from 'lucide-react';
import { JobCard } from '../components/JobCard';
import { dashboardService, jobsService } from '../services/endpoints';
import { useApp } from '../store/AppContext';
import { DashboardStats, Job } from '../types';

export const DashboardPage: React.FC = () => {
  const [stats, setStats] = useState<DashboardStats | null>(null);
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();
  const { showToast } = useApp();

  const loadStats = async () => {
    try {
      const res = await dashboardService.getStats();
      if (res.data?.success) setStats(res.data.data);
    } catch {
      showToast('Failed to load dashboard');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadStats();
  }, []);

  const handleToggleSave = async (job: Job) => {
    try {
      await jobsService.toggleSave(job.id);
      loadStats();
    } catch {
      showToast('Unable to update bookmark');
    }
  };

  if (loading) {
    return (
      <div className="space-y-4">
        <div className="h-32 animate-pulse rounded-3xl bg-slate-200 dark:bg-indigo-950/60" />
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          {[1, 2, 3].map((n) => (
            <div key={n} className="h-24 animate-pulse rounded-2xl bg-slate-200 dark:bg-indigo-950/60" />
          ))}
        </div>
      </div>
    );
  }

  const hour = new Date().getHours();
  const greeting = hour < 12 ? 'Good Morning' : hour < 17 ? 'Good Afternoon' : 'Good Evening';

  return (
    <div className="space-y-6">
      {/* Header Banner */}
      <div className="rounded-3xl border border-indigo-400/20 bg-gradient-to-r from-[#0B122E] via-[#151942] to-[#231F5E] p-6 text-white shadow-xl">
        <div className="flex flex-col justify-between gap-4 md:flex-row md:items-center">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-indigo-300">AI Guard Active</p>
            <h1 className="mt-1 text-2xl font-extrabold sm:text-3xl">
              {greeting}, {stats?.userName || 'Job Seeker'} 👋
            </h1>
            <p className="mt-1 text-sm text-indigo-100/80">
              {stats?.hasResume
                ? `Resume active: ${stats.resumeFileName} • Profile ${stats.profileCompletion}% ready`
                : 'Upload your resume to unlock tailored AI job matches.'}
            </p>
          </div>
          <div className="flex items-center gap-4 rounded-2xl bg-white/10 px-5 py-3 backdrop-blur">
            <div>
              <p className="text-xs text-indigo-200">Profile Ready</p>
              <p className="text-2xl font-extrabold text-emerald-400">{stats?.profileCompletion ?? 20}%</p>
            </div>
            <button
              onClick={() => navigate('/ai')}
              className="rounded-xl bg-indigo-500 px-4 py-2 text-xs font-bold text-white hover:bg-indigo-400"
            >
              Optimize Resume
            </button>
          </div>
        </div>
      </div>

      {/* Metrics Grid */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <div onClick={() => navigate('/saved')} className="cursor-pointer rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition hover:border-indigo-400 dark:border-indigo-500/20 dark:bg-[#111836]">
          <Bookmark className="h-5 w-5 text-indigo-500" />
          <p className="mt-3 text-2xl font-extrabold">{stats?.totalSavedJobs ?? 0}</p>
          <p className="text-xs text-slate-500 dark:text-slate-300">Saved Jobs</p>
        </div>
        <div onClick={() => navigate('/tracker')} className="cursor-pointer rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition hover:border-indigo-400 dark:border-indigo-500/20 dark:bg-[#111836]">
          <Briefcase className="h-5 w-5 text-sky-500" />
          <p className="mt-3 text-2xl font-extrabold">{stats?.totalApplications ?? 0}</p>
          <p className="text-xs text-slate-500 dark:text-slate-300">Applied</p>
        </div>
        <div onClick={() => navigate('/placements')} className="cursor-pointer rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition hover:border-indigo-400 dark:border-indigo-500/20 dark:bg-[#111836]">
          <GraduationCap className="h-5 w-5 text-amber-500" />
          <p className="mt-3 text-2xl font-extrabold">{stats?.totalPlacements ?? 0}</p>
          <p className="text-xs text-slate-500 dark:text-slate-300">Placements</p>
        </div>
      </div>

      {/* Quick Actions */}
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
        <button onClick={() => navigate('/jobs')} className="flex items-center gap-2.5 rounded-2xl border border-slate-200 bg-white p-4 text-sm font-semibold shadow-sm hover:border-indigo-400 dark:border-indigo-500/20 dark:bg-[#111836]">
          <Search className="h-5 w-5 text-indigo-500" /> Search Jobs
        </button>
        <button onClick={() => navigate('/ai')} className="flex items-center gap-2.5 rounded-2xl border border-slate-200 bg-white p-4 text-sm font-semibold shadow-sm hover:border-indigo-400 dark:border-indigo-500/20 dark:bg-[#111836]">
          <Upload className="h-5 w-5 text-sky-500" /> Upload Resume
        </button>
        <button onClick={() => navigate('/ai?tab=courses')} className="flex items-center gap-2.5 rounded-2xl border border-slate-200 bg-white p-4 text-sm font-semibold shadow-sm hover:border-indigo-400 dark:border-indigo-500/20 dark:bg-[#111836]">
          <GraduationCap className="h-5 w-5 text-amber-500" /> Free Courses
        </button>
        <button onClick={() => navigate('/ai?tab=skills')} className="flex items-center gap-2.5 rounded-2xl border border-slate-200 bg-white p-4 text-sm font-semibold shadow-sm hover:border-indigo-400 dark:border-indigo-500/20 dark:bg-[#111836]">
          <Sparkles className="h-5 w-5 text-purple-500" /> Skill Gaps
        </button>
      </div>

      {/* Recommended Jobs */}
      <div>
        <div className="mb-3 flex items-center justify-between">
          <h2 className="text-lg font-extrabold">Recommended for You</h2>
          <button onClick={() => navigate('/jobs')} className="text-xs font-bold text-indigo-600 hover:underline dark:text-indigo-300">
            See All &rarr;
          </button>
        </div>
        {stats?.recommendedJobs?.length ? (
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
            {stats.recommendedJobs.map((job) => (
              <JobCard
                key={job.id}
                job={job}
                onSelect={(j) => navigate(`/jobs/${encodeURIComponent(j.id)}`, { state: { job: j } })}
                onToggleSave={handleToggleSave}
              />
            ))}
          </div>
        ) : (
          <div className="rounded-2xl border border-dashed border-slate-300 p-8 text-center text-sm text-slate-500 dark:border-indigo-500/30">
            No recommended vacancies found yet. Try updating your target role in Profile.
          </div>
        )}
      </div>
    </div>
  );
};
