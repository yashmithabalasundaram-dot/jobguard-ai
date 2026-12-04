import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { BrandLogo } from '../components/BrandLogo';
import { authService } from '../services/endpoints';
import { useApp } from '../store/AppContext';
import { validatePhoneNumber } from '../utils/scamDetection';

export const RegisterPage: React.FC = () => {
  const [firstName, setFirstName] = useState('');
  const [secondName, setSecondName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [otpMode, setOtpMode] = useState(false);
  const [otp, setOtp] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const { setSession, showToast } = useApp();
  const navigate = useNavigate();

  const phoneCheck = phone ? validatePhoneNumber(phone) : null;

  const handleRegister = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    if (!firstName.trim()) return setError('First name is required.');
    if (!email.includes('@')) return setError('Valid email address is required.');
    const pCheck = validatePhoneNumber(phone);
    if (!pCheck.valid) return setError(pCheck.reason || 'Invalid phone number.');
    if (password.length < 6) return setError('Password must be at least 6 characters.');

    setLoading(true);
    try {
      const full_name = `${firstName.trim()} ${secondName.trim()}`.trim();
      const res = await authService.register({ full_name, email: email.trim(), phone: phone.trim(), password });
      if (res.data?.success) {
        if (res.data?.data?.token) {
          setSession(res.data.data.token, res.data.data.user);
          showToast('Account created!');
          navigate('/dashboard');
        } else {
          setOtpMode(true);
          showToast('OTP sent to your email.');
        }
      } else {
        setError(res.data?.message || 'Registration failed.');
      }
    } catch (err: any) {
      setError(err.response?.data?.message || 'Registration error.');
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    try {
      const res = await authService.verifyEmail(email.trim(), otp.trim());
      if (res.data?.success && res.data?.data?.token) {
        setSession(res.data.data.token, res.data.data.user);
        navigate('/dashboard');
      } else {
        setError(res.data?.message || 'Invalid OTP.');
      }
    } catch (err: any) {
      setError(err.response?.data?.message || 'Verification failed.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="aurora-bg flex min-h-screen items-center justify-center p-4">
      <div className="w-full max-w-md rounded-3xl border border-indigo-400/25 bg-white p-8 shadow-2xl dark:bg-[#0F1635] dark:text-white">
        <div className="mb-6 flex flex-col items-center text-center">
          <BrandLogo size={52} />
          <h1 className="mt-3 text-2xl font-extrabold">{otpMode ? 'Verify Email' : 'Create Account'}</h1>
          <p className="mt-1 text-xs text-slate-500 dark:text-slate-300">
            {otpMode ? `Enter the OTP sent to ${email}` : 'Only Second Name is optional; all other fields are required'}
          </p>
        </div>

        {error && (
          <div className="mb-4 rounded-xl bg-rose-50 p-3 text-xs font-medium text-rose-700 dark:bg-rose-500/20 dark:text-rose-200">
            {error}
          </div>
        )}

        {!otpMode ? (
          <form onSubmit={handleRegister} className="space-y-3.5">
            <div className="grid grid-cols-2 gap-3">
              <input
                type="text"
                placeholder="First Name *"
                value={firstName}
                onChange={(e) => setFirstName(e.target.value)}
                className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-2.5 text-sm outline-none focus:border-indigo-500 dark:border-indigo-500/30 dark:bg-[#17204A]"
              />
              <input
                type="text"
                placeholder="Second Name (Optional)"
                value={secondName}
                onChange={(e) => setSecondName(e.target.value)}
                className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-2.5 text-sm outline-none focus:border-indigo-500 dark:border-indigo-500/30 dark:bg-[#17204A]"
              />
            </div>
            <input
              type="email"
              placeholder="Email Address *"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2.5 text-sm outline-none focus:border-indigo-500 dark:border-indigo-500/30 dark:bg-[#17204A]"
            />
            <div>
              <input
                type="tel"
                placeholder="Phone Number * (e.g. 9876543210)"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2.5 text-sm outline-none focus:border-indigo-500 dark:border-indigo-500/30 dark:bg-[#17204A]"
              />
              {phoneCheck && (
                <p className={`mt-1 text-xs font-medium ${phoneCheck.valid ? 'text-emerald-600' : 'text-rose-500'}`}>
                  {phoneCheck.valid ? 'Valid phone number' : phoneCheck.reason}
                </p>
              )}
            </div>
            <input
              type="password"
              placeholder="Password * (min 6 chars)"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2.5 text-sm outline-none focus:border-indigo-500 dark:border-indigo-500/30 dark:bg-[#17204A]"
            />
            <button
              type="submit"
              disabled={loading}
              className="w-full rounded-xl bg-indigo-600 py-3 text-sm font-bold text-white shadow-md hover:bg-indigo-700 disabled:opacity-60"
            >
              {loading ? 'Creating...' : 'Create Account'}
            </button>
          </form>
        ) : (
          <form onSubmit={handleVerifyOtp} className="space-y-4">
            <input
              type="text"
              placeholder="Enter 6-digit OTP"
              value={otp}
              onChange={(e) => setOtp(e.target.value)}
              className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2.5 text-center text-lg font-bold tracking-widest outline-none focus:border-indigo-500 dark:border-indigo-500/30 dark:bg-[#17204A]"
            />
            <button type="submit" disabled={loading} className="w-full rounded-xl bg-indigo-600 py-3 text-sm font-bold text-white">
              {loading ? 'Verifying...' : 'Verify & Continue'}
            </button>
          </form>
        )}

        <p className="mt-5 text-center text-xs text-slate-500 dark:text-slate-300">
          Already have an account?{' '}
          <Link to="/login" className="font-bold text-indigo-600 hover:underline dark:text-indigo-400">
            Log In
          </Link>
        </p>
      </div>
    </div>
  );
};
