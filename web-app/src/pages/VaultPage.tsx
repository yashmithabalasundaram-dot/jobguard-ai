import React, { useEffect, useState } from 'react';
import { Download, FileText, Lock, Trash2, Upload } from 'lucide-react';
import { vaultService } from '../services/endpoints';
import { useApp } from '../store/AppContext';
import { VaultDocument } from '../types';

const CATEGORIES = ['All', 'Offer Letter', 'Payslip', 'Experience Letter', 'ID Proof', 'Other'];

export const VaultPage: React.FC = () => {
  const [docs, setDocs] = useState<VaultDocument[]>([]);
  const [category, setCategory] = useState('All');
  const [title, setTitle] = useState('');
  const [uploadCat, setUploadCat] = useState('Offer Letter');
  const [file, setFile] = useState<File | null>(null);
  const [loading, setLoading] = useState(true);
  const [uploading, setUploading] = useState(false);
  const { showToast } = useApp();

  const load = async (cat: string) => {
    setLoading(true);
    try {
      const res = await vaultService.list(cat);
      if (res.data?.success) setDocs(res.data.data?.documents || res.data.data || []);
    } catch {
      showToast('Failed to load Office Vault');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load(category);
  }, [category]);

  const handleUpload = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!file) return showToast('Select a file first');
    const fd = new FormData();
    fd.append('file', file);
    fd.append('title', title.trim() || file.name);
    fd.append('category', uploadCat);
    setUploading(true);
    try {
      const res = await vaultService.upload(fd);
      if (res.data?.success) {
        showToast('Document encrypted (AES-256-GCM) & saved safely!');
        setTitle('');
        setFile(null);
        load(category);
      } else {
        showToast(res.data?.message || 'Upload failed');
      }
    } catch {
      showToast('Upload failed');
    } finally {
      setUploading(false);
    }
  };

  const handleDownload = async (doc: VaultDocument) => {
    try {
      const res = await vaultService.downloadBlob(doc.id);
      const url = URL.createObjectURL(res.data);
      const a = document.createElement('a');
      a.href = url;
      a.download = doc.original_name || doc.title;
      a.click();
      URL.revokeObjectURL(url);
    } catch {
      showToast('Failed to decrypt/download file');
    }
  };

  const handleDelete = async (id: string) => {
    try {
      await vaultService.delete(id);
      showToast('Document removed from Vault');
      load(category);
    } catch {
      showToast('Delete failed');
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="flex items-center gap-2 text-2xl font-extrabold">
          <Lock className="h-6 w-6 text-indigo-500" /> Office Document Vault
        </h1>
        <p className="text-xs text-slate-500 dark:text-indigo-200">
          AES-256-GCM Encrypted Cloud Backup • Store Offer Letters, Payslips & IDs safely
        </p>
      </div>

      {/* Upload Card */}
      <form onSubmit={handleUpload} className="grid grid-cols-1 gap-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-indigo-500/20 dark:bg-[#111836] md:grid-cols-4">
        <input
          type="text"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          placeholder="Document title (e.g. Offer Letter)"
          className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm outline-none dark:border-indigo-500/30 dark:bg-[#17204A]"
        />
        <select
          value={uploadCat}
          onChange={(e) => setUploadCat(e.target.value)}
          className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm outline-none dark:border-indigo-500/30 dark:bg-[#17204A]"
        >
          {CATEGORIES.filter((c) => c !== 'All').map((c) => (
            <option key={c} value={c}>{c}</option>
          ))}
        </select>
        <input
          type="file"
          onChange={(e) => setFile(e.target.files?.[0] || null)}
          className="text-xs text-slate-500 file:mr-3 file:rounded-lg file:border-0 file:bg-indigo-50 file:px-3 file:py-2 file:text-xs file:font-semibold file:text-indigo-700"
        />
        <button type="submit" disabled={uploading} className="inline-flex items-center justify-center gap-2 rounded-xl bg-indigo-600 px-4 py-2 text-xs font-bold text-white hover:bg-indigo-700">
          <Upload className="h-4 w-4" /> {uploading ? 'Encrypting...' : 'Save Encrypted File'}
        </button>
      </form>

      <div className="flex flex-wrap gap-2">
        {CATEGORIES.map((c) => (
          <button
            key={c}
            onClick={() => setCategory(c)}
            className={`rounded-full px-4 py-1.5 text-xs font-semibold ${
              category === c ? 'bg-indigo-600 text-white' : 'border border-slate-200 bg-white text-slate-600 dark:border-indigo-500/30 dark:bg-[#111836] dark:text-slate-300'
            }`}
          >
            {c}
          </button>
        ))}
      </div>

      {loading ? (
        <div className="h-32 animate-pulse rounded-2xl bg-slate-200 dark:bg-indigo-950/60" />
      ) : docs.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 p-10 text-center text-sm text-slate-500 dark:border-indigo-500/30">
          Your Office Vault is empty. Upload files above to back them up safely.
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {docs.map((d) => (
            <div key={d.id} className="flex items-center justify-between rounded-2xl border border-slate-200 bg-white p-4 shadow-sm dark:border-indigo-500/20 dark:bg-[#111836]">
              <div className="flex items-center gap-3 min-w-0">
                <div className="rounded-xl bg-indigo-50 p-2.5 text-indigo-600 dark:bg-indigo-500/20 dark:text-indigo-300">
                  <FileText className="h-5 w-5" />
                </div>
                <div className="min-w-0">
                  <p className="truncate text-sm font-bold">{d.title}</p>
                  <p className="truncate text-xs text-slate-500 dark:text-slate-300">{d.category} • {(d.file_size / 1024).toFixed(1)} KB</p>
                </div>
              </div>
              <div className="flex gap-1.5">
                <button onClick={() => handleDownload(d)} className="rounded-lg p-2 text-indigo-600 hover:bg-indigo-50 dark:text-indigo-300 dark:hover:bg-white/10" title="Decrypt & Download">
                  <Download className="h-4 w-4" />
                </button>
                <button onClick={() => handleDelete(d.id)} className="rounded-lg p-2 text-rose-500 hover:bg-rose-50 dark:hover:bg-rose-500/20" title="Delete">
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
