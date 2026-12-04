import React, { useEffect, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, ExternalLink, ShieldAlert, ShieldCheck, Send } from 'lucide-react';
import { applicationsService, jobsService } from '../services/endpoints';
import { useApp } from '../store/AppContext';
import { Job } from '../types';
import { inspectJobPosting } from '../utils/scamDetection';

export const JobDetailPage: React.FC = () => {
  const { id } = useParams();
  const location = useLocation();
  const navigate = useNavigate();
  const { user, showToast } = useApp();
  const [job, setJob] = useState<Job | null>((location.state as any)?.job || null);
  const [notes, setNotes] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [showApplyModal, setShowApplyModal] = useState(false);
  const [applicantName, setApplicantName] = useState(user?.full_name || '');
  const [applicantEmail, setApplicantEmail] = useState(user?.email || '');
  const [applicantPhone, setApplicantPhone] = useState(user?.phone || '');

  useEffect(() => {
    if (!job && id) {
      jobsService.detail(id).then((res) => {
        if (res.data?.success && res.data.data) setJob(res.data.data);
      }).catch(() => {});
    }
  }, [id, job]);

  if (!job) {
    return <div className="p-8 text-center text-sm text-slate-500">Loading job details...</div>;
  }

  const safety = inspectJobPosting(job);

  const handleSubmitApplication = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const res = await applicationsService.submit({
        job_id: job.id,
        status: 'Applied',
        notes: `Applicant: ${applicantName} | ${applicantEmail} | ${applicantPhone}. ${notes}`,
      });
      if (res.data?.success) {
        showToast('Application submitted & confirmation alert dispatched!');
        setShowApplyModal(false);
        navigate('/tracker');
      } else {
        showToast(res.data?.message || 'Submission failed');
      }
    } catch (err: any) {
      showToast(err.response?.data?.message || 'Error submitting application');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <button onClick={() => navigate(-1)} className="inline-flex items-center gap-2 text-sm font-semibold text-indigo-600 dark:text-indigo-300">
        <ArrowLeft className="h-4 w-4" /> Back
      </button>

      <div className="rounded-3xl border border-slate-200 bg-white p-6 shadow-sm dark:border-indigo-500/20 dark:bg-[#111836]">
        <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-start">
          <div>
            <h1 className="text-2xl font-extrabold">{job.title}</h1>
            <p className="mt-1 text-base font-medium text-indigo-600 dark:text-indigo-300">{job.company}</p>
            <p className="mt-1 text-xs text-slate-500 dark:text-slate-300">
              {job.location} • {job.workMode} • {job.salary} • Deadline: {job.deadline || 'Rolling Basis'}
            </p>
          </div>
          <div className="flex flex-wrap gap-2">
            {job.externalUrl && (
              <a
                href={job.externalUrl}
                target="_blank"
                rel="noreferrer"
                className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-4 py-2.5 text-xs font-semibold hover:border-indigo-400 dark:border-indigo-500/30"
              >
                <ExternalLink className="h-4 w-4" /> Official Portal
              </a>
            )}
            <button
              onClick={() => setShowApplyModal(true)}
              className="inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 px-5 py-2.5 text-xs font-bold text-white hover:bg-indigo-700"
            >
              <Send className="h-4 w-4" /> Review & Apply
            </button>
          </div>
        </div>

        {/* Scam Safety Report */}
        <div
          className={`mt-6 rounded-2xl border p-4 ${
            safety.isSuspicious
              ? 'border-rose-300 bg-rose-50 dark:border-rose-500/40 dark:bg-rose-500/15'
              : 'border-emerald-300 bg-emerald-50 dark:border-emerald-500/40 dark:bg-emerald-500/15'
          }`}
        >
          <div className="flex items-center gap-2 font-bold text-sm">
            {safety.isSuspicious ? (
              <ShieldAlert className="h-5 w-5 text-rose-600 dark:text-rose-300" />
            ) : (
              <ShieldCheck className="h-5 w-5 text-emerald-600 dark:text-emerald-300" />
            )}
            AI Scam Guard Report — Risk Score: {safety.riskScorePercent}%
          </div>
          <p className="mt-1 text-xs">{safety.recommendation}</p>
        </div>

        <div className="mt-6 space-y-4">
          <h2 className="text-base font-bold">Job Description</h2>
          <p className="whitespace-pre-line text-sm leading-relaxed text-slate-600 dark:text-slate-300">
            {job.description || 'No description provided.'}
          </p>

          {job.skills?.length > 0 && (
            <div>
              <h3 className="mb-2 text-sm font-bold">Required Skills</h3>
              <div className="flex flex-wrap gap-2">
                {job.skills.map((s) => (
                  <span key={s} className="rounded-lg bg-indigo-50 px-3 py-1 text-xs font-semibold text-indigo-700 dark:bg-indigo-500/20 dark:text-indigo-200">
                    {s}
                  </span>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>

      {showApplyModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <form onSubmit={handleSubmitApplication} className="w-full max-w-md space-y-3 rounded-2xl bg-white p-6 shadow-2xl dark:bg-[#0F1635]">
            <h3 className="text-lg font-bold">Review & Submit Application</h3>
            <p className="text-xs text-slate-500 dark:text-slate-300">Edit your details before submitting to {job.company}</p>
            <input
              type="text"
              required
              value={applicantName}
              onChange={(e) => setApplicantName(e.target.value)}
              placeholder="Full Name"
              className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-indigo-500/30 dark:bg-[#17204A]"
            />
            <input
              type="email"
              required
              value={applicantEmail}
              onChange={(e) => setApplicantEmail(e.target.value)}
              placeholder="Email Address"
              className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-indigo-500/30 dark:bg-[#17204A]"
            />
            <input
              type="tel"
              value={applicantPhone}
              onChange={(e) => setApplicantPhone(e.target.value)}
              placeholder="Phone Number"
              className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-indigo-500/30 dark:bg-[#17204A]"
            />
            <textarea
              rows={3}
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="Optional cover note..."
              className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-indigo-500/30 dark:bg-[#17204A]"
            />
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setShowApplyModal(false)} className="rounded-xl px-4 py-2 text-xs font-semibold text-slate-500">
                Cancel
              </button>
              <button type="submit" disabled={submitting} className="rounded-xl bg-indigo-600 px-5 py-2 text-xs font-bold text-white">
                {submitting ? 'Submitting...' : 'Submit Application'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
