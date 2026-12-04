export interface User {
  id: string;
  full_name: string;
  email: string;
  phone?: string;
  is_verified?: boolean;
  headline?: string;
  bio?: string;
  location?: string;
  profile_completion_pct?: number;
}

export interface Job {
  id: string;
  title: string;
  company: string;
  companyWebsite?: string;
  companyEmail?: string;
  companyPhone?: string;
  companyLogo?: string;
  location: string;
  type: string;
  salary: string;
  experience: string;
  description: string;
  requirements: string[];
  skills: string[];
  isSaved: boolean;
  isScamFlagged: boolean;
  scamReason?: string | null;
  matchScore: number;
  deadline: string;
  externalUrl: string;
  workMode: string;
  sourceName: string;
  sourceId: string;
  postedDate?: string;
}

export interface DashboardStats {
  greeting: string;
  userName: string;
  profileCompletion: number;
  resumeScore: number;
  hasResume: boolean;
  resumeFileName: string | null;
  totalSavedJobs: number;
  totalApplications: number;
  totalPlacements: number;
  unreadNotifications: number;
  recommendedJobs: Job[];
}

export interface JobApplication {
  id: string;
  job_id: string;
  job_title: string;
  company_name: string;
  location?: string;
  work_mode?: string;
  status: string;
  applied_at?: string;
  updated_at?: string;
  external_url?: string;
  notes?: string;
}

export interface VaultDocument {
  id: string;
  title: string;
  category: string;
  original_name: string;
  mime_type?: string;
  file_size: number;
  created_at: string;
}

export interface NotificationItem {
  id: string;
  title: string;
  message: string;
  type: string;
  is_read: boolean;
  created_at: string;
}

export interface PlacementDrive {
  id: string;
  company_name: string;
  role_title: string;
  package_ctc?: string;
  location?: string;
  drive_date?: string;
  eligibility?: string;
  status: string;
  description?: string;
}

export interface FreeCourse {
  id?: string;
  title: string;
  provider: string;
  skill?: string;
  duration?: string;
  url?: string;
  description?: string;
}
