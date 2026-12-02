import React, { useState } from 'react';
import {
  ArrowLeft,
  Check,
  Copy,
  Download,
  ExternalLink,
  RotateCcw,
  Share2,
  ShieldCheck,
} from 'lucide-react';
import { AppLanguage, GeoPhotoRecord } from '../types';
import { t } from '../i18n/translations';
import { formatAccuracy, formatFileSize } from '../utils/geo';
import {
  copyToClipboard,
  downloadPhoto,
  openInGoogleMaps,
  shareMore,
  shareToWhatsApp,
} from '../utils/share';

interface PreviewViewProps {
  lang: AppLanguage;
  photo: GeoPhotoRecord;
  onDone: () => void;
  onRetake: (photoId: string) => Promise<void>;
}

export const PreviewView: React.FC<PreviewViewProps> = ({
  lang,
  photo,
  onDone,
  onRetake,
}) => {
  const [copied, setCopied] = useState(false);

  const handleCopyLocation = async () => {
    const text = `${photo.address || t(lang, 'offlinePendingAddress')}\n${photo.latitude.toFixed(
      6
    )}, ${photo.longitude.toFixed(6)}\nhttps://maps.google.com/?q=${photo.latitude.toFixed(
      6
    )},${photo.longitude.toFixed(6)}`;
    const ok = await copyToClipboard(text);
    if (ok) {
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
    }
  };

  return (
    <div className="relative flex h-full w-full flex-col bg-[#0a0f0d] text-white">
      {/* Top Integrity Bar */}
      <div className="safe-pt absolute inset-x-0 top-0 z-10 flex items-center gap-3 px-3">
        <button
          type="button"
          onClick={onDone}
          aria-label="Done"
          className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-black/65 text-white backdrop-blur-md"
        >
          <ArrowLeft className="h-5 w-5" />
        </button>

        <div className="flex min-w-0 flex-1 items-center gap-2 rounded-2xl bg-black/70 px-3 py-2 backdrop-blur-md">
          <ShieldCheck className="h-5 w-5 shrink-0 text-emerald-400" />
          <div className="min-w-0">
            <p className="truncate text-xs font-semibold">
              {t(lang, 'savedOriginalQuality')} • {formatAccuracy(photo.accuracyMeters)}{' '}
              {t(lang, 'accuracyLabel')}
            </p>
            <p className="font-mono text-[11px] text-white/70">
              {photo.widthPx} × {photo.heightPx} • {formatFileSize(photo.fileSizeBytes)}
            </p>
          </div>
        </div>
      </div>

      {/* Full-Resolution Watermarked Photo */}
      <div className="flex flex-1 items-center justify-center overflow-hidden p-2">
        <img
          src={photo.imageDataUrl}
          alt={photo.fileName}
          className="max-h-full max-w-full rounded-lg object-contain"
        />
      </div>

      {/* One-Handed Bottom Action Bar */}
      <div className="safe-pb rounded-t-3xl bg-[#0e1613]/95 px-4 pt-4 shadow-2xl backdrop-blur-md">
        <div className="mx-auto flex max-w-xl flex-col gap-2.5">
          <button
            type="button"
            onClick={() => void shareToWhatsApp(photo)}
            className="flex min-h-[52px] w-full items-center justify-center gap-2.5 rounded-2xl bg-whatsapp px-5 font-display text-base font-bold text-white shadow-md transition hover:brightness-105"
          >
            <Share2 className="h-5 w-5" />
            {t(lang, 'shareOnWhatsApp')}
          </button>

          <div className="grid grid-cols-4 gap-2">
            <button
              type="button"
              onClick={() => void shareMore(photo)}
              className="flex min-h-[46px] flex-col items-center justify-center gap-0.5 rounded-xl border border-white/15 px-2 text-[11px] font-medium hover:bg-white/10"
            >
              <Share2 className="h-4 w-4 text-emerald-400" />
              <span className="truncate">{t(lang, 'shareMore')}</span>
            </button>

            <button
              type="button"
              onClick={() => openInGoogleMaps(photo.latitude, photo.longitude)}
              className="flex min-h-[46px] flex-col items-center justify-center gap-0.5 rounded-xl border border-white/15 px-2 text-[11px] font-medium hover:bg-white/10"
            >
              <ExternalLink className="h-4 w-4 text-emerald-400" />
              <span className="truncate">Maps</span>
            </button>

            <button
              type="button"
              onClick={() => void handleCopyLocation()}
              className="flex min-h-[46px] flex-col items-center justify-center gap-0.5 rounded-xl border border-white/15 px-2 text-[11px] font-medium hover:bg-white/10"
            >
              {copied ? (
                <Check className="h-4 w-4 text-emerald-400" />
              ) : (
                <Copy className="h-4 w-4 text-slate-200" />
              )}
              <span className="truncate">{copied ? 'Copied' : 'Copy'}</span>
            </button>

            <button
              type="button"
              onClick={() => void onRetake(photo.id)}
              className="flex min-h-[46px] flex-col items-center justify-center gap-0.5 rounded-xl border border-red-400/30 px-2 text-[11px] font-medium text-red-400 hover:bg-red-500/10"
            >
              <RotateCcw className="h-4 w-4" />
              <span className="truncate">{t(lang, 'retake')}</span>
            </button>
          </div>

          <button
            type="button"
            onClick={() => downloadPhoto(photo)}
            className="flex min-h-[40px] items-center justify-center gap-1.5 text-xs font-medium text-slate-300 hover:text-white"
          >
            <Download className="h-3.5 w-3.5" />
            {t(lang, 'downloadJpeg')}
          </button>
        </div>
      </div>
    </div>
  );
};
