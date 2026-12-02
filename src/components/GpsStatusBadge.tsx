import React from 'react';
import { AlertTriangle, MapPin, Radio } from 'lucide-react';
import { AppLanguage, GpsStatus } from '../types';
import { t } from '../i18n/translations';
import { formatAccuracy, getAccuracyTier } from '../utils/geo';

interface GpsStatusPillProps {
  status: GpsStatus;
  lang: AppLanguage;
}

export const GpsStatusPill: React.FC<GpsStatusPillProps> = ({ status, lang }) => {
  if (status.kind === 'ready') {
    return (
      <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-500/15 px-3 py-1 text-xs font-semibold text-emerald-700 dark:text-emerald-300">
        <span className="h-2 w-2 rounded-full bg-emerald-500" />
        {t(lang, 'gpsReady')}
      </span>
    );
  }
  if (status.kind === 'searching') {
    return (
      <span className="inline-flex items-center gap-1.5 rounded-full bg-amber-500/15 px-3 py-1 text-xs font-semibold text-amber-700 dark:text-amber-300">
        <Radio className="h-3.5 w-3.5 animate-pulse" />
        {t(lang, 'gpsSearching')}
      </span>
    );
  }
  return (
    <span className="inline-flex items-center gap-1.5 rounded-full bg-red-500/15 px-3 py-1 text-xs font-semibold text-red-700 dark:text-red-300">
      <AlertTriangle className="h-3.5 w-3.5" />
      {t(lang, 'gpsUnavailable')}
    </span>
  );
};

interface AccuracyBadgeProps {
  accuracyMeters: number;
  lang: AppLanguage;
}

export const AccuracyBadge: React.FC<AccuracyBadgeProps> = ({ accuracyMeters, lang }) => {
  const tier = getAccuracyTier(accuracyMeters);
  const labelMap = {
    high: t(lang, 'highAccuracy'),
    moderate: t(lang, 'moderateAccuracy'),
    low: t(lang, 'lowAccuracy'),
    unavailable: t(lang, 'gpsUnavailable'),
  };

  const styleMap = {
    high: 'border-emerald-500/40 bg-emerald-500/10 text-emerald-700 dark:text-emerald-300',
    moderate: 'border-amber-500/40 bg-amber-500/10 text-amber-700 dark:text-amber-300',
    low: 'border-red-500/40 bg-red-500/10 text-red-700 dark:text-red-300',
    unavailable: 'border-slate-500/40 bg-slate-500/10 text-slate-600 dark:text-slate-300',
  };

  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-lg border px-2.5 py-1 font-mono text-xs font-bold ${styleMap[tier]}`}
    >
      <MapPin className="h-3.5 w-3.5" />
      {formatAccuracy(accuracyMeters)} • {labelMap[tier]}
    </span>
  );
};
