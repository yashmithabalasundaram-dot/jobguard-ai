import React, { useEffect, useState } from 'react';
import { BookOpen, Bot, Send, Sparkles, Upload } from 'lucide-react';
import { aiService } from '../services/endpoints';
import { useApp } from '../store/AppContext';
import { FreeCourse } from '../types';

export const AiCareerPage: React.FC = () => {
  const [tab, setTab] = useState<'chat' | 'resume' | 'skills' | 'courses'>('chat');
  const [prompt, setPrompt] = useState('');
  const [messages, setMessages] = useState<{ role: 'user' | 'ai'; text: string }[]>([
    { role: 'ai', text: 'Hi! Ask me about resume optimization, interview preparation, or skill gaps.' },
  ]);
  const [chatLoading, setChatLoading] = useState(false);
  const [resumeFile, setResumeFile] = useState<File | null>(null);
  const [resumeInfo, setResumeInfo] = useState<any>(null);
  const [skillGap, setSkillGap] = useState<any>(null);
  const [courses, setCourses] = useState<FreeCourse[]>([]);
  const { showToast } = useApp();

  useEffect(() => {
    aiService.defaultResume().then((r) => r.data?.success && setResumeInfo(r.data.data)).catch(() => {});
    aiService.skillGap().then((r) => r.data?.success && setSkillGap(r.data.data)).catch(() => {});
    aiService.freeCourses().then((r) => r.data?.success && setCourses(r.data.data?.courses || r.data.data || [])).catch(() => {});
  }, []);

  const sendChat = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!prompt.trim()) return;
    const msg = prompt.trim();
    setMessages((prev) => [...prev, { role: 'user', text: msg }]);
    setPrompt('');
    setChatLoading(true);
    try {
      const res = await aiService.chat(msg);
      const reply = res.data?.data?.reply || res.data?.data?.response || res.data?.message || 'AI response received.';
      setMessages((prev) => [...prev, { role: 'ai', text: reply }]);
    } catch {
      setMessages((prev) => [...prev, { role: 'ai', text: 'Unable to reach AI chat endpoint right now.' }]);
    } finally {
      setChatLoading(false);
    }
  };

  const handleUploadResume = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!resumeFile) return showToast('Select a PDF/DOCX resume');
    const fd = new FormData();
    fd.append('resume', resumeFile);
    try {
      const res = await aiService.uploadResume(fd);
      if (res.data?.success) {
        setResumeInfo(res.data.data);
        showToast('Resume uploaded & analyzed!');
      } else {
        showToast(res.data?.message || 'Upload failed');
      }
    } catch {
      showToast('Resume upload failed');
    }
  };

  return (
    <div className="space-y-5">
      <h1 className="flex items-center gap-2 text-2xl font-extrabold">
        <Sparkles className="h-6 w-6 text-indigo-500" /> AI Career Suite
      </h1>

      <div className="flex flex-wrap gap-2">
        {[
          { id: 'chat', label: 'AI Assistant' },
          { id: 'resume', label: 'Resume & Parser' },
          { id: 'skills', label: 'Skill Gap Analysis' },
          { id: 'courses', label: 'Free Courses' },
        ].map((t) => (
          <button
            key={t.id}
            onClick={() => setTab(t.id as any)}
            className={`rounded-full px-4 py-2 text-xs font-semibold ${
              tab === t.id ? 'bg-indigo-600 text-white' : 'border border-slate-200 bg-white text-slate-600 dark:border-indigo-500/30 dark:bg-[#111836] dark:text-slate-300'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {tab === 'chat' && (
        <div className="flex h-[500px] flex-col rounded-2xl border border-slate-200 bg-white p-4 shadow-sm dark:border-indigo-500/20 dark:bg-[#111836]">
          <div className="flex-1 space-y-3 overflow-y-auto pr-2">
            {messages.map((m, idx) => (
              <div key={idx} className={`flex ${m.role === 'user' ? 'justify-end' : 'justify-start'}`}>
                <div className={`max-w-[80%] rounded-2xl px-4 py-2.5 text-sm ${
                  m.role === 'user' ? 'bg-indigo-600 text-white' : 'bg-slate-100 text-slate-800 dark:bg-[#1B2452] dark:text-slate-100'
                }`}>
                  {m.role === 'ai' && <Bot className="mb-1 inline h-4 w-4 text-indigo-500 mr-1.5" />}
                  {m.text}
                </div>
              </div>
            ))}
          </div>
          <form onSubmit={sendChat} className="mt-3 flex gap-2">
            <input
              type="text"
              value={prompt}
              onChange={(e) => setPrompt(e.target.value)}
              placeholder="Ask JobGuard AI anything..."
              className="flex-1 rounded-xl border border-slate-200 bg-slate-50 px-4 py-2.5 text-sm outline-none dark:border-indigo-500/30 dark:bg-[#17204A]"
            />
            <button type="submit" disabled={chatLoading} className="rounded-xl bg-indigo-600 px-4 py-2.5 text-white hover:bg-indigo-700">
              <Send className="h-4 w-4" />
            </button>
          </form>
        </div>
      )}

      {tab === 'resume' && (
        <div className="space-y-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm dark:border-indigo-500/20 dark:bg-[#111836]">
          <form onSubmit={handleUploadResume} className="flex flex-col gap-3 sm:flex-row sm:items-center">
            <input type="file" accept=".pdf,.doc,.docx" onChange={(e) => setResumeFile(e.target.files?.[0] || null)} className="text-xs" />
            <button type="submit" className="inline-flex items-center gap-2 rounded-xl bg-indigo-600 px-4 py-2 text-xs font-bold text-white">
              <Upload className="h-4 w-4" /> Upload & Analyze Resume
            </button>
          </form>
          {resumeInfo && (
            <div className="rounded-xl bg-slate-50 p-4 text-xs dark:bg-[#17204A]">
              <p className="font-bold">Current Resume: {resumeInfo.file_name || 'Uploaded'}</p>
              {resumeInfo.overall_score !== undefined && <p className="mt-1">AI Resume Score: {resumeInfo.overall_score}%</p>}
            </div>
          )}
        </div>
      )}

      {tab === 'skills' && (
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm dark:border-indigo-500/20 dark:bg-[#111836]">
          <h2 className="font-bold">Skill Gap Summary</h2>
          <pre className="mt-3 overflow-auto rounded-xl bg-slate-50 p-4 text-xs dark:bg-[#17204A]">
            {skillGap ? JSON.stringify(skillGap, null, 2) : 'Add your skills and target role in Profile to compute skill gaps.'}
          </pre>
        </div>
      )}

      {tab === 'courses' && (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {courses.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-slate-300 p-8 text-sm text-slate-500">No course recommendations loaded yet.</div>
          ) : (
            courses.map((c, idx) => (
              <div key={idx} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-indigo-500/20 dark:bg-[#111836]">
                <BookOpen className="h-5 w-5 text-amber-500" />
                <h3 className="mt-2 font-bold">{c.title}</h3>
                <p className="text-xs text-slate-500 dark:text-slate-300">{c.provider} {c.duration ? `• ${c.duration}` : ''}</p>
                {c.url && (
                  <a href={c.url} target="_blank" rel="noreferrer" className="mt-3 inline-block text-xs font-bold text-indigo-600 hover:underline dark:text-indigo-300">
                    Open Course &rarr;
                  </a>
                )}
              </div>
            ))
          )}
        </div>
      )}
    </div>
  );
};
