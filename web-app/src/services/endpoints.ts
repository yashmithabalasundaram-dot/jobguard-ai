import { api } from './api';

export const authService = {
  login: (email: string, password: string) =>
    api.post('/auth/login.php', { email, password }),
  register: (payload: { full_name: string; email: string; phone: string; password: string }) =>
    api.post('/auth/register.php', payload),
  googleLogin: (email: string, full_name?: string) =>
    api.post('/auth/google_login.php', { email, full_name }),
  verifyEmail: (email: string, otp: string) =>
    api.post('/auth/verify_email.php', { email, otp }),
  resendOtp: (email: string) =>
    api.post('/auth/resend_otp.php', { email }),
  forgotPassword: (email: string) =>
    api.post('/auth/forgot_password.php', { email }),
  resetPassword: (payload: { email: string; otp: string; new_password: string }) =>
    api.post('/auth/reset_password.php', payload),
  me: () => api.get('/auth/me.php'),
  logout: () => api.post('/auth/logout.php'),
};

export const dashboardService = {
  getStats: () => api.get('/dashboard/stats.php'),
};

export const jobsService = {
  search: (params: Record<string, string | number | undefined>) =>
    api.get('/jobs/search.php', { params }),
  detail: (id: string) => api.get('/jobs/detail.php', { params: { id } }),
  filters: () => api.get('/jobs/filters.php'),
  savedList: () => api.get('/saved_jobs/list.php'),
  toggleSave: (job_id: string) => api.post('/saved_jobs/toggle.php', { job_id }),
};

export const applicationsService = {
  list: () => api.get('/applications/list.php'),
  submit: (payload: { job_id: string; status?: string; notes?: string }) =>
    api.post('/applications/submit.php', payload),
  applyAi: (payload: { job_id: string; resume_id?: string; cover_letter?: string }) =>
    api.post('/applications/apply_ai.php', payload),
  updateStatus: (payload: { application_id?: string; job_id?: string; status: string }) =>
    api.post('/applications/update_status.php', payload),
};

export const vaultService = {
  list: (category?: string) =>
    api.get('/vault/list.php', { params: category && category !== 'All' ? { category } : {} }),
  upload: (formData: FormData) =>
    api.post('/vault/upload.php', formData, { headers: { 'Content-Type': 'multipart/form-data' } }),
  downloadUrl: (id: string) => {
    const base = import.meta.env.VITE_API_BASE_URL || '/api';
    const token = localStorage.getItem('jg_auth_token') || '';
    return `${base}/vault/download.php?id=${encodeURIComponent(id)}&token=${encodeURIComponent(token)}`;
  },
  downloadBlob: (id: string) =>
    api.get('/vault/download.php', { params: { id }, responseType: 'blob' }),
  delete: (id: string) => api.post('/vault/delete.php', { id }),
};

export const aiService = {
  chat: (message: string) => api.post('/ai/chat.php', { message }),
  skillGap: () => api.get('/ai/skill_gap.php'),
  roadmap: () => api.get('/ai/roadmap.php'),
  assessment: () => api.get('/ai/skill_assessment.php'),
  freeCourses: () => api.get('/courses/free_recommendations.php'),
  uploadResume: (formData: FormData) =>
    api.post('/resume/upload.php', formData, { headers: { 'Content-Type': 'multipart/form-data' } }),
  defaultResume: () => api.get('/resume/default.php'),
};

export const profileService = {
  get: () => api.get('/profile/get.php'),
  update: (payload: Record<string, string>) => api.post('/profile/update.php', payload),
  getPreferences: () => api.get('/profile/preferences.php'),
  savePreferences: (payload: Record<string, unknown>) => api.post('/profile/preferences.php', payload),
  getSkills: () => api.get('/skills/list.php'),
  updateSkills: (skills: string[]) => api.post('/skills/update.php', { skills }),
  getEducation: () => api.get('/education/list.php'),
  saveEducation: (payload: Record<string, string>) => api.post('/education/save.php', payload),
  placements: () => api.get('/placements/list.php'),
  notifications: () => api.get('/notifications/list.php'),
  markRead: (id?: string) => api.post('/notifications/mark_read.php', id ? { id } : {}),
  notificationPrefs: () => api.get('/notifications/preferences.php'),
  saveNotificationPrefs: (payload: Record<string, boolean>) =>
    api.post('/notifications/preferences.php', payload),
  scrapingStatus: () => api.get('/admin/scraping_status.php'),
  triggerScrape: () => api.post('/admin/trigger_scrape.php', { source_id: 'all' }),
};
