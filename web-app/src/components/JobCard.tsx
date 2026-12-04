import React from 'react';
import { Bookmark, MapPin, ShieldAlert, ShieldCheck, Sparkles, Calendar } from 'lucide-react';
import { Job } from '../types';
import { inspectJobPosting } from '../utils/scamDetection';

interface JobCardProps {
  job: Job;
  onSelect: (job: Job) => void;
  onToggleSave?: (job: Job) => void;
}

export const JobCard: React.FC<JobCardProps> = ({ job, onSelect, onToggleSave }) => {
  const safety = inspectJobPosting(job);

  return (
    <div
      onClick={() => onSelect(job)}
      className="group cursor-pointer rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition-all hover:-translate-y-0.5 hover:border-indigo-400 hover:shadow-md dark:border-indigo-500/20 dark:bg-[#111836]/90 dark:hover:border-indigo-400/60"
    >
      <div className="flex items-start justify-between gap-3">
        <div className="flex items-start gap-3.5 min-w-0">
          <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-indigo-50 text-lg font-bold text-indigo-700 dark:bg-indigo-500/20 dark:text-indigo-300">
            {(job.company || 'J').charAt(0).toUpperCase()}
          </div>
          <div className="min-w-0">
            <h3 className="truncate text-base font-bold text-slate-900 group-hover:text-indigo-600 dark:text-white dark:group-hover:text-indigo-300">
              {job.title}
            </h3>
            <p className="truncate text-sm text-slate-500 dark:text-slate-300">{job.company}</p>
          </div>
        </div>
        {onToggleSave && (
          <button
            type="button"
            onClick={(e) => {
              e.stopPropagation();
              onToggleSave(job);
            }}
            className="rounded-lg p-2 text-slate-400 hover:bg-indigo-50 hover:text-indigo-600 dark:hover:bg-indigo-500/20"
            title={job.isSaved ? 'Remove bookmark' : 'Save job'}
          >
            <Bookmark className={`h-5 w-5 ${job.isSaved ? 'fill-indigo-600 text-indigo-600 dark:fill-indigo-400 dark:text-indigo-400' : ''}`} />
          </button>
        )}
      </div>

      <div className="mt-3 flex flex-wrap items-center gap-3 text-xs text-slate-600 dark:text-slate-300">
        <span className="inline-flex items-center gap-1 rounded-lg bg-slate-100 px-2.5 py-1 dark:bg-slate-800/80">
          <MapPin className="h-3.5 w-3.5 text-indigo-500" />
          {job.location} • {job.salary}
        </span>
        {job.deadline && (
          <span className="inline-flex items-center gap-1 rounded-lg bg-slate-100 px-2.5 py-1 dark:bg-slate-800/80">
            <Calendar className="h-3.5 w-3.5 text-sky-500" />
            {job.deadline}
          </span>
        )}
      </div>

      <div className="mt-3 flex flex-wrap items-center gap-2">
        <span className="rounded-full bg-slate-100 px-2.5 py-1 text-xs font-medium text-slate-700 dark:bg-slate-800 dark:text-slate-200">
          {job.workMode || job.type}
        </span>
        <span className="inline-flex items-center gap-1 rounded-full bg-indigo-50 px-2.5 py-1 text-xs font-semibold text-indigo-700 dark:bg-indigo-500/20 dark:text-indigo-300">
          <Sparkles className="h-3 w-3 text-emerald-500" />
          {job.matchScore}% Match
        </span>
        {safety.isSuspicious ? (
          <span className="inline-flex items-center gap-1 rounded-full bg-rose-50 px-2.5 py-1 text-xs font-semibold text-rose-700 dark:bg-rose-500/20 dark:text-rose-300">
            <ShieldAlert className="h-3.5 w-3.5" />
            Caution ({safety.riskScorePercent}%)
          </span>
        ) : (
          <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2.5 py-1 text-xs font-semibold text-emerald-700 dark:bg-emerald-500/20 dark:text-emerald-300">
            <ShieldCheck className="h-3.5 w-3.5" />
            Verified
          </span>
        )}
      </div>
    </div>
  );
};
