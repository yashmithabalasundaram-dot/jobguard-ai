import React, { useEffect, useState } from 'react';
import { Save } from 'lucide-react';
import { profileService } from '../services/endpoints';
import { useApp } from '../store/AppContext';
import { validatePhoneNumber } from '../utils/scamDetection';

export const ProfilePage: React.FC = () => {
  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');
  const [headline, setHeadline] = useState('');
  const [location, setLocation] = useState('');
  const [preferredRoles, setPreferredRoles] = useState('');
  const [skillsText, setSkillsText] = useState('');
  const { showToast } = useApp();

  useEffect(() => {
    profileService.get().then((r) => {
      const d = r.data?.data;
      if (d) {
        setFullName(d.full_name || '');
        setPhone(d.phone || '');
        setHeadline(d.headline || '');
        setLocation(d.location || '');
      }
    }).catch(() => {});
    profileService.getPreferences().then((r) => {
      if (r.data?.success && r.data.data) setPreferredRoles(r.data.data.preferred_roles || '');
    }).catch(() => {});
    profileService.getSkills().then((r) => {
      const list = r.data?.data?.skills || r.data?.data || [];
      if (Array.isArray(list)) setSkillsText(list.map((s: any) => s.skill_name || s).join(', '));
    }).catch(() => {});
  }, []);

  const phoneCheck = phone ? validatePhoneNumber(phone) : null;

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (phoneCheck && !phoneCheck.valid) return showToast(phoneCheck.reason || 'Invalid phone number');
    try {
      await profileService.update({ full_name: fullName, phone, headline, location });
      await profileService.savePreferences({ preferred_roles: preferredRoles });
      const skills = skillsText.split(',').map((s) => s.trim()).filter(Boolean);
      await profileService.updateSkills(skills);
      showToast('Profile, target job role & skills updated!');
    } catch {
      showToast('Failed to save profile');
    }
  };

  return (
    <form onSubmit={handleSave} className="mx-auto max-w-2xl space-y-5 rounded-3xl border border-slate-200 bg-white p-6 shadow-sm dark:border-indigo-500/20 dark:bg-[#111836]">
      <h1 className="text-2xl font-extrabold">My Profile & Target Role</h1>
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        <div>
          <label className="mb-1 block text-xs font-semibold">Full Name *</label>
          <input value={fullName} onChange={(e) => setFullName(e.target.value)} required className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-indigo-500/30 dark:bg-[#17204A]" />
        </div>
        <div>
          <label className="mb-1 block text-xs font-semibold">Phone Number *</label>
          <input value={phone} onChange={(e) => setPhone(e.target.value)} required className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-indigo-500/30 dark:bg-[#17204A]" />
          {phoneCheck && <p className={`mt-1 text-xs ${phoneCheck.valid ? 'text-emerald-500' : 'text-rose-500'}`}>{phoneCheck.valid ? 'Valid phone number' : phoneCheck.reason}</p>}
        </div>
        <div>
          <label className="mb-1 block text-xs font-semibold">Headline</label>
          <input value={headline} onChange={(e) => setHeadline(e.target.value)} placeholder="e.g. Data Analyst / Android Dev" className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-indigo-500/30 dark:bg-[#17204A]" />
        </div>
        <div>
          <label className="mb-1 block text-xs font-semibold">Location</label>
          <input value={location} onChange={(e) => setLocation(e.target.value)} placeholder="e.g. Chennai / Remote" className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-indigo-500/30 dark:bg-[#17204A]" />
        </div>
      </div>

      <div>
        <label className="mb-1 block text-xs font-semibold">Targeted Job Role (drives Recommended & Search)</label>
        <input value={preferredRoles} onChange={(e) => setPreferredRoles(e.target.value)} placeholder="e.g. Data Analyst, AI ML Engineer" className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-indigo-500/30 dark:bg-[#17204A]" />
      </div>

      <div>
        <label className="mb-1 block text-xs font-semibold">Skills (comma separated)</label>
        <input value={skillsText} onChange={(e) => setSkillsText(e.target.value)} placeholder="Kotlin, Python, SQL, React" className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-indigo-500/30 dark:bg-[#17204A]" />
      </div>

      <button type="submit" className="inline-flex items-center gap-2 rounded-xl bg-indigo-600 px-5 py-2.5 text-sm font-bold text-white hover:bg-indigo-700">
        <Save className="h-4 w-4" /> Save Changes
      </button>
    </form>
  );
};
