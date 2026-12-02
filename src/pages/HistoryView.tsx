import React, { useMemo, useState } from 'react';
import {
  CloudOff,
  Download,
  ExternalLink,
  Image as ImageIcon,
  RefreshCw,
  Search,
  Share2,
  Trash2,
  X,
} from 'lucide-react';
import { AppLanguage, GeoPhotoRecord, HistoryFilter } from '../types';
import { t } from '../i18n/translations';
import {
  buildGoogleMapsUrl,
  formatAccuracy,
  formatCoordinates,
  formatFileSize,
  formatIstDateTime,
  getIstDateKey,
  reverseGeocodeNominatim,
} from '../utils/geo';
import { downloadPhoto, openInGoogleMaps, shareToWhatsApp } from '../utils/share';

interface HistoryViewProps {
  lang: AppLanguage;
  photos: GeoPhotoRecord[];
  onDeletePhoto: (id: string) => Promise<void>;
  onUpdateAddress: (id: string, address: string, locality: string) => Promise<void>;
}

export const HistoryView: React.FC<HistoryViewProps> = ({
  lang,
  photos,
  onDeletePhoto,
  onUpdateAddress,
}) => {
  const [search, setSearch] = useState('');
  const [filter, setFilter] = useState<HistoryFilter>('all');
  const [selectedPhoto, setSelectedPhoto] = useState<GeoPhotoRecord | null>(null);
  const [isResolving, setIsResolving] = useState(false);

  const pendingPhotos = useMemo(
    () => photos.filter((p) => p.isAddressPending || !p.address),
    [photos]
  );

  const filteredPhotos = useMemo(() => {
    const q = search.trim().toLowerCase();
    const now = Date.now();
    const todayKey = getIstDateKey(now);
    const yesterdayKey = getIstDateKey(now - 86400000);
    const sevenDaysAgo = now - 7 * 86400000;
    const monthPrefix = todayKey.slice(0, 7);

    return photos.filter((p) => {
      const matchesSearch =
        !q ||
        p.address.toLowerCase().includes(q) ||
        p.locality.toLowerCase().includes(q) ||
        p.customNote.toLowerCase().includes(q);
      if (!matchesSearch) return false;

      const pKey = getIstDateKey(p.captureTimeMs);
      if (filter === 'today') return pKey === todayKey;
      if (filter === 'yesterday') return pKey === yesterdayKey;
      if (filter === 'week') return p.captureTimeMs >= sevenDaysAgo;
      if (filter === 'month') return pKey.startsWith(monthPrefix);
      return true;
    });
  }, [photos, search, filter]);

  const handleResolvePending = async () => {
    if (isResolving || pendingPhotos.length === 0) return;
    setIsResolving(true);
    try {
      for (const p of pendingPhotos) {
        const res = await reverseGeocodeNominatim(p.latitude, p.longitude);
        if (!res.isPending && res.address) {
          await onUpdateAddress(p.id, res.address, res.locality);
        }
      }
    } finally {
      setIsResolving(false);
    }
  };

  const chips: Array<{ key: HistoryFilter; label: string }> = [
    { key: 'all', label: t(lang, 'filterAll') },
    { key: 'today', label: t(lang, 'filterToday') },
    { key: 'yesterday', label: t(lang, 'filterYesterday') },
    { key: 'week', label: t(lang, 'filterWeek') },
    { key: 'month', label: t(lang, 'filterMonth') },
  ];

  return (
    <div className="mx-auto flex w-full max-w-xl flex-col gap-4 px-4 pb-24 pt-4">
      <h1 className="font-display text-2xl font-bold">{t(lang, 'historyTitle')}</h1>

      {/* Search */}
      <div className="relative">
        <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
        <input
          type="text"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder={t(lang, 'searchPlaceholder')}
          className="w-full rounded-2xl border border-slate-200 bg-white py-2.5 pl-10 pr-10 text-sm outline-none focus:border-emerald-600 dark:border-slate-800 dark:bg-[#121c18]"
        />
        {search && (
          <button
            type="button"
            onClick={() => setSearch('')}
            className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400"
          >
            <X className="h-4 w-4" />
          </button>
        )}
      </div>

      {/* Filter Chips */}
      <div className="flex gap-2 overflow-x-auto pb-1">
        {chips.map((c) => (
          <button
            key={c.key}
            type="button"
            onClick={() => setFilter(c.key)}
            className={`shrink-0 rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
              filter === c.key
                ? 'bg-emeraldBrand-700 text-white'
                : 'bg-slate-200/75 text-slate-700 dark:bg-[#192621] dark:text-slate-300'
            }`}
          >
            {c.label}
          </button>
        ))}
      </div>

      {/* Pending Offline Addresses Banner */}
      {pendingPhotos.length > 0 && (
        <div className="flex items-center justify-between gap-3 rounded-2xl bg-amber-500/15 p-3.5 text-amber-800 dark:text-amber-200">
          <div className="flex items-center gap-2 text-xs font-medium">
            <CloudOff className="h-4 w-4 shrink-0" />
            <span>
              {pendingPhotos.length} {t(lang, 'pendingBanner')}
            </span>
          </div>
          <button
            type="button"
            disabled={isResolving}
            onClick={() => void handleResolvePending()}
            className="inline-flex shrink-0 items-center gap-1.5 rounded-xl bg-amber-600 px-3 py-2 text-xs font-bold text-white disabled:opacity-60"
          >
            <RefreshCw className={`h-3.5 w-3.5 ${isResolving ? 'animate-spin' : ''}`} />
            {t(lang, 'fetchPendingAddresses')}
          </button>
        </div>
      )}

      {/* Photo List */}
      {filteredPhotos.length === 0 ? (
        <div className="flex flex-col items-center justify-center gap-2 py-16 text-center text-slate-500 dark:text-slate-400">
          <ImageIcon className="h-12 w-12 opacity-40" />
          <p className="text-sm font-semibold">{t(lang, 'noHistoryFound')}</p>
        </div>
      ) : (
        <div className="space-y-3">
          {filteredPhotos.map((photo) => (
            <div
              key={photo.id}
              className="flex items-center gap-3 rounded-2xl border border-slate-200 bg-white p-2.5 shadow-sm dark:border-emerald-950/60 dark:bg-[#121c18]"
            >
              <button
                type="button"
                onClick={() => setSelectedPhoto(photo)}
                className="h-20 w-20 shrink-0 overflow-hidden rounded-xl"
              >
                <img
                  src={photo.imageDataUrl}
                  alt={photo.fileName}
                  className="h-full w-full object-cover"
                />
              </button>

              <button
                type="button"
                onClick={() => setSelectedPhoto(photo)}
                className="min-w-0 flex-1 text-left"
              >
                <p className="line-clamp-2 text-sm font-semibold leading-snug">
                  {photo.isAddressPending || !photo.address
                    ? t(lang, 'offlinePendingAddress')
                    : photo.address}
                </p>
                <p className="mt-1 font-mono text-[11px] text-slate-500 dark:text-slate-400">
                  {formatIstDateTime(photo.captureTimeMs)}
                </p>
                <div className="mt-1 flex items-center gap-2">
                  <span className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-[10px] font-bold dark:bg-[#192621]">
                    {formatAccuracy(photo.accuracyMeters)}
                  </span>
                  {photo.customNote && (
                    <span className="truncate text-xs text-emeraldBrand-700 dark:text-emerald-300">
                      {photo.customNote}
                    </span>
                  )}
                </div>
              </button>

              <div className="flex flex-col gap-1.5">
                <button
                  type="button"
                  onClick={() => void shareToWhatsApp(photo)}
                  aria-label={t(lang, 'shareOnWhatsApp')}
                  className="flex h-10 w-10 items-center justify-center rounded-full bg-whatsapp/15 text-whatsapp"
                >
                  <Share2 className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  onClick={() => {
                    if (window.confirm(t(lang, 'confirmDelete'))) {
                      void onDeletePhoto(photo.id);
                    }
                  }}
                  aria-label={t(lang, 'deletePhoto')}
                  className="flex h-10 w-10 items-center justify-center rounded-full bg-red-500/10 text-red-500"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Detail Inspector Modal */}
      {selectedPhoto && (
        <div className="fixed inset-0 z-40 flex items-end justify-center bg-black/80 sm:items-center sm:p-4">
          <div className="flex max-h-[92vh] w-full max-w-lg flex-col overflow-hidden rounded-t-3xl bg-white dark:bg-[#121c18] sm:rounded-3xl">
            <div className="relative bg-black">
              <img
                src={selectedPhoto.imageDataUrl}
                alt={selectedPhoto.fileName}
                className="max-h-72 w-full object-contain"
              />
              <button
                type="button"
                onClick={() => setSelectedPhoto(null)}
                className="absolute right-3 top-3 flex h-10 w-10 items-center justify-center rounded-full bg-black/70 text-white"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="space-y-3 overflow-y-auto p-5 text-sm">
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => void shareToWhatsApp(selectedPhoto)}
                  className="flex min-h-[46px] flex-1 items-center justify-center gap-2 rounded-xl bg-whatsapp px-4 font-bold text-white"
                >
                  <Share2 className="h-4 w-4" />
                  {t(lang, 'shareOnWhatsApp')}
                </button>
                <button
                  type="button"
                  onClick={() => downloadPhoto(selectedPhoto)}
                  className="flex min-h-[46px] items-center justify-center rounded-xl border border-slate-300 px-3 dark:border-slate-700"
                >
                  <Download className="h-4 w-4" />
                </button>
              </div>

              <div>
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  {t(lang, 'istTimestamp')}
                </p>
                <p className="font-mono font-medium">
                  {formatIstDateTime(selectedPhoto.captureTimeMs)}
                </p>
              </div>

              <div>
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  {t(lang, 'fieldAddress')}
                </p>
                <p className="font-medium">
                  {selectedPhoto.isAddressPending || !selectedPhoto.address
                    ? t(lang, 'offlinePendingAddress')
                    : selectedPhoto.address}
                </p>
              </div>

              <div>
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  {t(lang, 'coordinatesLabel')}
                </p>
                <p className="font-mono font-medium">
                  {formatCoordinates(selectedPhoto.latitude, selectedPhoto.longitude)} (
                  {formatAccuracy(selectedPhoto.accuracyMeters)})
                </p>
              </div>

              <div className="flex items-center justify-between gap-2">
                <div className="min-w-0">
                  <p className="text-xs text-slate-500 dark:text-slate-400">
                    {t(lang, 'mapsLinkLabel')}
                  </p>
                  <p className="truncate font-mono text-xs text-emeraldBrand-700 dark:text-emerald-300">
                    {buildGoogleMapsUrl(selectedPhoto.latitude, selectedPhoto.longitude)}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() =>
                    openInGoogleMaps(selectedPhoto.latitude, selectedPhoto.longitude)
                  }
                  className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-emerald-500/15 text-emeraldBrand-700 dark:text-emerald-300"
                >
                  <ExternalLink className="h-4 w-4" />
                </button>
              </div>

              <div>
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  {t(lang, 'resolutionAndSize')}
                </p>
                <p className="font-mono text-xs">
                  {selectedPhoto.widthPx} × {selectedPhoto.heightPx} •{' '}
                  {formatFileSize(selectedPhoto.fileSizeBytes)}
                </p>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
