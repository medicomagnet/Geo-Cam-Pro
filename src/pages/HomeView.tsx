import React, { useState } from 'react';
import {
  Camera,
  Check,
  Copy,
  Image as ImageIcon,
  MapPin,
  RefreshCw,
  Share2,
} from 'lucide-react';
import { AppLanguage, GeoPhotoRecord, GpsStatus } from '../types';
import { t } from '../i18n/translations';
import {
  formatAccuracy,
  formatCoordinates,
  formatIstTime,
  getIstDateKey,
} from '../utils/geo';
import { copyToClipboard, shareToWhatsApp } from '../utils/share';
import { AccuracyBadge, GpsStatusPill } from '../components/GpsStatusBadge';

interface HomeViewProps {
  lang: AppLanguage;
  gpsStatus: GpsStatus;
  isRefreshingGps: boolean;
  onRefreshGps: () => void;
  photos: GeoPhotoRecord[];
  onOpenCamera: () => void;
  onOpenHistory: () => void;
  onSelectPhoto: (photo: GeoPhotoRecord) => void;
}

export const HomeView: React.FC<HomeViewProps> = ({
  lang,
  gpsStatus,
  isRefreshingGps,
  onRefreshGps,
  photos,
  onOpenCamera,
  onOpenHistory,
  onSelectPhoto,
}) => {
  const [copied, setCopied] = useState(false);

  const todayKey = getIstDateKey(Date.now());
  const todaysPhotos = photos.filter((p) => getIstDateKey(p.captureTimeMs) === todayKey);
  const recentThree = todaysPhotos.slice(0, 3);

  const handleCopy = async (text: string) => {
    const ok = await copyToClipboard(text);
    if (ok) {
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
    }
  };

  return (
    <div className="mx-auto flex w-full max-w-xl flex-col gap-5 px-4 pb-24 pt-4">
      {/* Header */}
      <header className="flex items-center justify-between">
        <div className="flex items-center gap-2.5">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-emeraldBrand-700 text-white shadow-sm">
            <MapPin className="h-5 w-5" />
          </div>
          <h1 className="font-display text-xl font-bold tracking-tight">
            {t(lang, 'appName')}
          </h1>
        </div>
        <GpsStatusPill status={gpsStatus} lang={lang} />
      </header>

      {/* Live Location Card */}
      <section className="rounded-2xl border border-slate-200/80 bg-white p-4 shadow-sm dark:border-emerald-950/60 dark:bg-[#121c18]">
        <div className="mb-3 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <MapPin className="h-5 w-5 text-emeraldBrand-700 dark:text-emerald-400" />
            <h2 className="font-display text-base font-semibold">
              {t(lang, 'liveLocationTitle')}
            </h2>
          </div>
          <button
            type="button"
            onClick={onRefreshGps}
            aria-label={t(lang, 'refreshGps')}
            className="flex h-11 w-11 items-center justify-center rounded-xl bg-emerald-500/10 text-emeraldBrand-700 transition hover:bg-emerald-500/20 dark:text-emerald-300"
          >
            <RefreshCw className={`h-5 w-5 ${isRefreshingGps ? 'animate-spin' : ''}`} />
          </button>
        </div>

        {gpsStatus.kind === 'searching' && (
          <div className="rounded-xl bg-slate-100 p-3.5 text-sm text-slate-600 dark:bg-[#192621] dark:text-slate-300">
            {t(lang, 'searchingGpsBanner')}
          </div>
        )}

        {(gpsStatus.kind === 'denied' || gpsStatus.kind === 'error') && (
          <div className="rounded-xl bg-red-500/10 p-3.5 text-sm text-red-700 dark:text-red-300">
            {t(lang, 'gpsDeniedBanner')}
          </div>
        )}

        {gpsStatus.kind === 'ready' && (
          <div className="space-y-3">
            <p className="text-sm font-semibold leading-snug">
              {gpsStatus.snapshot.isAddressPending || !gpsStatus.snapshot.address
                ? t(lang, 'offlinePendingAddress')
                : gpsStatus.snapshot.address}
            </p>

            <div className="flex items-center justify-between gap-2 rounded-xl bg-slate-100/90 px-3 py-2 dark:bg-[#192621]">
              <span className="truncate font-mono text-xs font-medium sm:text-sm">
                {formatCoordinates(
                  gpsStatus.snapshot.latitude,
                  gpsStatus.snapshot.longitude
                )}
              </span>
              <button
                type="button"
                onClick={() =>
                  handleCopy(
                    formatCoordinates(
                      gpsStatus.snapshot.latitude,
                      gpsStatus.snapshot.longitude
                    )
                  )
                }
                aria-label={t(lang, 'copyLocation')}
                className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg text-emeraldBrand-700 hover:bg-emerald-500/15 dark:text-emerald-300"
              >
                {copied ? <Check className="h-4 w-4" /> : <Copy className="h-4 w-4" />}
              </button>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2">
              <AccuracyBadge
                accuracyMeters={gpsStatus.snapshot.accuracyMeters}
                lang={lang}
              />
              {copied && (
                <span className="text-xs font-medium text-emerald-600 dark:text-emerald-400">
                  {t(lang, 'coordinatesCopied')}
                </span>
              )}
            </div>
          </div>
        )}
      </section>

      {/* Primary Hero CTA */}
      <button
        type="button"
        onClick={onOpenCamera}
        className="flex min-h-[72px] w-full items-center justify-center gap-3.5 rounded-2xl bg-gradient-to-r from-[#0b6e4f] via-[#0e805c] to-[#3f6374] px-5 py-4 text-left text-white shadow-lg shadow-emerald-900/20 transition active:scale-[0.99]"
      >
        <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full bg-white/15">
          <Camera className="h-6 w-6" />
        </div>
        <div>
          <div className="font-display text-lg font-bold leading-tight">
            {t(lang, 'captureGeoPhoto')}
          </div>
          <div className="text-xs text-white/85">{t(lang, 'captureSubtitle')}</div>
        </div>
      </button>

      {/* Today's Captures Strip */}
      <section className="space-y-3">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="font-display text-lg font-bold">{t(lang, 'todaysCaptures')}</h2>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              {todaysPhotos.length} {t(lang, 'capturedTodayCount')}
            </p>
          </div>
          <button
            type="button"
            onClick={onOpenHistory}
            className="min-h-[44px] rounded-xl border border-slate-300 px-3.5 text-xs font-semibold hover:bg-slate-100 dark:border-slate-700 dark:hover:bg-[#192621]"
          >
            {t(lang, 'viewAll')}
          </button>
        </div>

        {recentThree.length === 0 ? (
          <div className="flex items-center gap-3.5 rounded-2xl border border-dashed border-slate-300 bg-slate-100/60 p-4 dark:border-slate-800 dark:bg-[#121c18]/70">
            <ImageIcon className="h-8 w-8 shrink-0 text-emeraldBrand-700 dark:text-emerald-400" />
            <div>
              <p className="text-sm font-semibold">{t(lang, 'noCapturesToday')}</p>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                {t(lang, 'noCapturesHint')}
              </p>
            </div>
          </div>
        ) : (
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            {recentThree.map((photo) => (
              <div
                key={photo.id}
                className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm dark:border-emerald-950/60 dark:bg-[#121c18]"
              >
                <button
                  type="button"
                  onClick={() => onSelectPhoto(photo)}
                  className="relative block h-32 w-full overflow-hidden"
                >
                  <img
                    src={photo.imageDataUrl}
                    alt={photo.fileName}
                    className="h-full w-full object-cover"
                  />
                  <span className="absolute right-2 top-2 rounded-full bg-black/70 px-2 py-0.5 font-mono text-[10px] font-semibold text-white">
                    {formatAccuracy(photo.accuracyMeters)}
                  </span>
                </button>
                <div className="space-y-2 p-2.5">
                  <p className="truncate text-xs font-semibold">
                    {photo.locality || photo.address || t(lang, 'offlinePendingAddress')}
                  </p>
                  <p className="font-mono text-[11px] text-slate-500 dark:text-slate-400">
                    {formatIstTime(photo.captureTimeMs)}
                  </p>
                  <button
                    type="button"
                    onClick={() => void shareToWhatsApp(photo)}
                    className="flex min-h-[40px] w-full items-center justify-center gap-1.5 rounded-xl bg-whatsapp px-3 text-xs font-bold text-white transition hover:brightness-105"
                  >
                    <Share2 className="h-3.5 w-3.5" />
                    {t(lang, 'whatsapp')}
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  );
};
