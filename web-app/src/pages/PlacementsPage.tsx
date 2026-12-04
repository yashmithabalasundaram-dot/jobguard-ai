import React, { useEffect, useState } from 'react';
import { GraduationCap, MapPin } from 'lucide-react';
import { profileService } from '../services/endpoints';
import { PlacementDrive } from '../types';

export const PlacementsPage: React.FC = () => {
  const [drives, setDrives] = useState<PlacementDrive[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    profileService.placements().then((res) => {
      if (res.data?.success) setDrives(res.data.data?.drives || res.data.data || []);
    }).finally(() => setLoading(false));
  }, []);

  return (
    <div className="space-y-5">
      <h1 className="flex items-center gap-2 text-2xl font-extrabold">
        <GraduationCap className="h-6 w-6 text-amber-500" /> Placement Opportunities
      </h1>
      {loading ? (
        <div className="h-32 animate-pulse rounded-2xl bg-slate-200 dark:bg-indigo-950/60" />
      ) : drives.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 p-8 text-sm text-slate-500">No placement drives available.</div>
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {drives.map((d) => (
            <div key={d.id} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-indigo-500/20 dark:bg-[#111836]">
              <div className="flex items-start justify-between">
                <div>
                  <h3 className="font-bold">{d.role_title}</h3>
                  <p className="text-sm text-indigo-600 dark:text-indigo-300">{d.company_name}</p>
                </div>
                <span className="rounded-full bg-emerald-50 px-3 py-1 text-xs font-semibold text-emerald-700 dark:bg-emerald-500/20 dark:text-emerald-300">
                  {d.status}
                </span>
              </div>
              <p className="mt-2 flex items-center gap-1 text-xs text-slate-500 dark:text-slate-300">
                <MapPin className="h-3.5 w-3.5" /> {d.location || 'Campus / Remote'} • {d.package_ctc || 'Competitive CTC'}
              </p>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
