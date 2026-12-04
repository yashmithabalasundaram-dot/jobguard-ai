import { Job } from '../types';

export interface SafetyReport {
  isSuspicious: boolean;
  riskScorePercent: number;
  warningFlags: string[];
  recommendation: string;
}

export function inspectJobPosting(job: Job): SafetyReport {
  const text = `${job.title} ${job.description} ${job.salary}`.toLowerCase();
  const flags: string[] = [];

  if (text.includes('upfront') || text.includes('registration fee') || text.includes('pay $')) {
    flags.push('Requires upfront money/fee from applicant');
  }
  if (text.includes('5,000') || text.includes('10,000') || text.includes('unlimited income') || text.includes('earn big')) {
    flags.push('Unrealistically high salary for minimal requirements');
  }
  if (text.includes('no interview') || text.includes('instant hiring') || text.includes('no experience required')) {
    flags.push('Guaranteed instant hiring with zero screening process');
  }
  if (text.includes('telegram') || text.includes('whatsapp only') || text.includes('gmail.com')) {
    flags.push('Requests off-platform communication via unverified channels');
  }

  const isSuspicious = job.isScamFlagged || flags.length > 0;
  const riskScorePercent = isSuspicious ? Math.min(95, Math.max(60, flags.length * 30 + 35)) : 10;

  const recommendation = isSuspicious
    ? 'CAUTION: This listing shows scam warning indicators. Never pay upfront fees or share financial credentials.'
    : 'VERIFIED: This job listing matches standard employer verification standards.';

  return {
    isSuspicious,
    riskScorePercent,
    warningFlags: flags.length === 0 && isSuspicious ? [job.scamReason || 'Flagged by safety report'] : flags,
    recommendation,
  };
}

export function validatePhoneNumber(raw: string): { valid: boolean; reason?: string } {
  const digits = raw.replace(/\D/g, '');
  if (!digits) return { valid: false, reason: 'Phone number is required' };
  if (digits.length < 10 || digits.length > 15) {
    return { valid: false, reason: 'Invalid phone number (must be 10–15 digits)' };
  }
  if (/^(\d)\1+$/.test(digits)) {
    return { valid: false, reason: 'Invalid phone number (repeated digits)' };
  }
  if (digits.length === 10 && !/^[6-9]\d{9}$/.test(digits) && !/^[2-9]\d{9}$/.test(digits)) {
    return { valid: false, reason: 'Invalid phone number format' };
  }
  return { valid: true };
}
