import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Eye, EyeOff, Lock, Mail } from 'lucide-react';
import { BrandLogo } from '../components/BrandLogo';
import { authService } from '../services/endpoints';
import { useApp } from '../store/AppContext';

export const LoginPage: React.FC = () => {
  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [showPwd, setShowPwd] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [googleEmail, setGoogleEmail] = useState('');
  const [showGoogleModal, setShowGoogleModal] = useState(false);
  const { setSession, showToast } = useApp();
  const navigate = useNavigate();

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    if (!identifier.trim() || !password) {
      setError('Please enter your email/mobile number and password.');
      return;
    }
    setLoading(true);
    try {
      const res = await authService.login(identifier.trim(), password);
      if (res.data?.success && res.data?.data?.token) {
        setSession(res.data.data.token, res.data.data.user);
        showToast('Welcome back to JobGuard AI!');
        navigate('/dashboard');
      } else {
        setError(res.data?.message || 'Login failed.');
      }
    } catch (err: any) {
      setError(err.response?.data?.message || 'Unable to reach backend. Ensure XAMPP Apache & MySQL are running.');
    } finally {
      setLoading(false);
    }
  };

  const handleGoogleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!googleEmail.includes('@')) return;
    setLoading(true);
    try {
      const res = await authService.googleLogin(googleEmail.trim());
      if (res.data?.success && res.data?.data?.token) {
        setSession(res.data.data.token, res.data.data.user);
        setShowGoogleModal(false);
        navigate('/dashboard');
      } else {
        setError(res.data?.message || 'Google sign-in failed.');
      }
    } catch (err: any) {
      setError(err.response?.data?.message || 'Google sign-in failed.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="aurora-bg flex min-h-screen items-center justify-center p-4">
      <div className="w-full max-w-md rounded-3xl border border-indigo-400/25 bg-white p-8 shadow-2xl dark:bg-[#0F1635] dark:text-white">
        <div className="mb-6 flex flex-col items-center text-center">
          <BrandLogo size={56} />
          <h1 className="mt-4 text-2xl font-extrabold">Welcome Back</h1>
          <p className="mt-1 text-sm text-slate-500 dark:text-slate-300">
            Log in with your existing JobGuard AI account
          </p>
        </div>

        {error && (
          <div className="mb-4 rounded-xl bg-rose-50 p-3 text-xs font-medium text-rose-700 dark:bg-rose-500/20 dark:text-rose-200">
            {error}
          </div>
        )}

        <form onSubmit={handleLogin} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-semibold uppercase tracking-wide text-slate-600 dark:text-slate-300">
              Email or Mobile Number
            </label>
            <div className="relative">
              <Mail className="absolute left-3.5 top-3 h-4 w-4 text-slate-400" />
              <input
                type="text"
                value={identifier}
                onChange={(e) => setIdentifier(e.target.value)}
                placeholder="name@example.com or 9876543210"
                className="w-full rounded-xl border border-slate-200 bg-slate-50 py-2.5 pl-10 pr-3 text-sm text-slate-900 outline-none focus:border-indigo-500 dark:border-indigo-500/30 dark:bg-[#17204A] dark:text-white"
              />
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold uppercase tracking-wide text-slate-600 dark:text-slate-300">
              Password
            </label>
            <div className="relative">
              <Lock className="absolute left-3.5 top-3 h-4 w-4 text-slate-400" />
              <input
                type={showPwd ? 'text' : 'password'}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Enter your password"
                className="w-full rounded-xl border border-slate-200 bg-slate-50 py-2.5 pl-10 pr-10 text-sm text-slate-900 outline-none focus:border-indigo-500 dark:border-indigo-500/30 dark:bg-[#17204A] dark:text-white"
              />
              <button
                type="button"
                onClick={() => setShowPwd(!showPwd)}
                className="absolute right-3 top-2.5 text-slate-400 hover:text-indigo-500"
              >
                {showPwd ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
              </button>
            </div>
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full rounded-xl bg-indigo-600 py-3 text-sm font-bold text-white shadow-md transition hover:bg-indigo-700 disabled:opacity-60"
          >
            {loading ? 'Signing in...' : 'Log In'}
          </button>
        </form>

        <div className="my-5 flex items-center gap-3 text-xs text-slate-400">
          <div className="h-px flex-1 bg-slate-200 dark:bg-indigo-500/20" />
          OR
          <div className="h-px flex-1 bg-slate-200 dark:bg-indigo-500/20" />
        </div>

        <button
          type="button"
          onClick={() => setShowGoogleModal(true)}
          className="w-full rounded-xl border border-slate-200 bg-white py-2.5 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 dark:border-indigo-500/30 dark:bg-[#17204A] dark:text-white"
        >
          Continue with Google
        </button>

        <p className="mt-6 text-center text-xs text-slate-500 dark:text-slate-300">
          Don&apos;t have an account?{' '}
          <Link to="/register" className="font-bold text-indigo-600 hover:underline dark:text-indigo-400">
            Create Account
          </Link>
        </p>
      </div>

      {showGoogleModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <form onSubmit={handleGoogleLogin} className="w-full max-w-sm rounded-2xl bg-white p-6 shadow-xl dark:bg-[#0F1635] dark:text-white">
            <h3 className="text-lg font-bold">Sign in with Google</h3>
            <p className="mt-1 text-xs text-slate-500 dark:text-slate-300">Enter your Google email address</p>
            <input
              type="email"
              required
              value={googleEmail}
              onChange={(e) => setGoogleEmail(e.target.value)}
              placeholder="you@gmail.com"
              className="mt-4 w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2.5 text-sm text-slate-900 outline-none focus:border-indigo-500 dark:border-indigo-500/30 dark:bg-[#17204A] dark:text-white"
            />
            <div className="mt-4 flex justify-end gap-2">
              <button type="button" onClick={() => setShowGoogleModal(false)} className="rounded-lg px-4 py-2 text-xs font-semibold text-slate-500">
                Cancel
              </button>
              <button type="submit" className="rounded-lg bg-indigo-600 px-4 py-2 text-xs font-bold text-white">
                Continue
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
