import React from 'react';

export const BrandLogo: React.FC<{ size?: number }> = ({ size = 40 }) => (
  <div
    style={{ width: size, height: size }}
    className="flex items-center justify-center rounded-xl bg-gradient-to-br from-[#070D22] via-[#151942] to-[#231F5E] shadow-lg ring-1 ring-indigo-300/30 shrink-0"
  >
    <svg viewBox="0 0 108 108" className="w-full h-full p-1">
      <path
        d="M32.5,52 L32.5,48.5 C32.5,35.8 42.1,27.5 54,27.5 C65.9,27.5 75.5,35.8 75.5,48.5 L75.5,52"
        fill="none"
        stroke="#E0E7FF"
        strokeWidth="4.8"
        strokeLinecap="round"
      />
      <rect x="25" y="45.5" width="14" height="19" rx="4" fill="#EEF2FF" />
      <rect x="28" y="48.5" width="8" height="13" rx="2.5" fill="#38BDF8" />
      <rect x="69" y="45.5" width="14" height="19" rx="4" fill="#EEF2FF" />
      <rect x="72" y="48.5" width="8" height="13" rx="2.5" fill="#818CF8" />
      <path d="M32.5,64.5 C32.5,73.5 40,77.5 49.5,77.5" fill="none" stroke="#C7D2FE" strokeWidth="3.4" strokeLinecap="round" />
      <circle cx="52" cy="77.5" r="4" fill="#38BDF8" />
      <path d="M54,42 C54.8,48.2 56.8,50.2 63,51 C56.8,51.8 54.8,53.8 54,60 C53.2,53.8 51.2,51.8 45,51 C51.2,50.2 53.2,48.2 54,42 Z" fill="#FFFFFF" />
    </svg>
  </div>
);
