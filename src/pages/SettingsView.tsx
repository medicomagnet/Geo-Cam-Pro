import React from 'react';
import {
  AppLanguage,
  AppSettings,
  ThemeMode,
  WatermarkCardStyle,
  WatermarkConfig,
  WatermarkFontSize,
  WatermarkPosition,
  WatermarkTemplate,
} from '../types';
import { t } from '../i18n/translations';
import { WatermarkPreviewOverlay } from '../components/WatermarkPreviewOverlay';

interface SettingsViewProps {
  settings: AppSettings;
  onUpdateSettings: (next: AppSettings) => void;
}

export const SettingsView: React.FC<SettingsViewProps> = ({
  settings,
  onUpdateSettings,
}) => {
  const lang = settings.language;
  const wm = settings.watermark;

  const updateWm = (patch: Partial<WatermarkConfig>) => {
    onUpdateSettings({
      ...settings,
      watermark: { ...wm, ...patch },
    });
  };

  const samplePayload = {
    dateTimeText: '01-12-2026 09:45:12 AM IST',
    addressText: 'District Hospital Campus, Civil Lines, Robertsganj, Sonbhadra, UP',
    coordinatesText: '24.691482° N, 83.068419° E',
    accuracyText: '±8m',
    mapsUrlText: 'maps.google.com/?q=24.691482,83.068419',
    customNote: 'Field Inspection Site A',
  };

  const templates: Array<{ id: WatermarkTemplate; label: string }> = [
    { id: 'minimal_professional', label: t(lang, 'tplMinimal') },
    { id: 'classic_location_card', label: t(lang, 'tplClassic') },
    { id: 'compact_corner', label: t(lang, 'tplCompact') },
    { id: 'modern_glass_banner', label: t(lang, 'tplGlass') },
    { id: 'clean_text_overlay', label: t(lang, 'tplClean') },
  ];

  return (
    <div className="mx-auto flex w-full max-w-xl flex-col gap-5 px-4 pb-24 pt-4">
      <h1 className="font-display text-2xl font-bold">{t(lang, 'settingsTitle')}</h1>

      {/* Live Watermark Studio Preview */}
      <section className="space-y-3">
        <h2 className="font-display text-lg font-bold">{t(lang, 'watermarkStudio')}</h2>
        <div
          className={`relative flex h-48 w-full flex-col overflow-hidden rounded-2xl bg-gradient-to-br from-[#1f3b31] via-[#335c67] to-[#283618] p-3 ${
            wm.position === 'top' ? 'justify-start' : 'justify-end'
          }`}
        >
          <WatermarkPreviewOverlay payload={samplePayload} config={wm} />
        </div>

        <div className="space-y-4 rounded-2xl border border-slate-200 bg-white p-4 dark:border-emerald-950/60 dark:bg-[#121c18]">
          {/* Templates */}
          <div>
            <p className="mb-2 text-xs font-bold uppercase tracking-wider text-slate-500">
              {t(lang, 'templateLabel')}
            </p>
            <div className="flex flex-wrap gap-2">
              {templates.map((tpl) => (
                <button
                  key={tpl.id}
                  type="button"
                  onClick={() => updateWm({ template: tpl.id })}
                  className={`rounded-xl px-3 py-1.5 text-xs font-semibold transition ${
                    wm.template === tpl.id
                      ? 'bg-emeraldBrand-700 text-white'
                      : 'bg-slate-100 text-slate-700 dark:bg-[#192621] dark:text-slate-300'
                  }`}
                >
                  {tpl.label}
                </button>
              ))}
            </div>
          </div>

          {/* Position */}
          <div>
            <p className="mb-2 text-xs font-bold uppercase tracking-wider text-slate-500">
              {t(lang, 'positionLabel')}
            </p>
            <div className="flex gap-2">
              {(['bottom', 'top'] as WatermarkPosition[]).map((pos) => (
                <button
                  key={pos}
                  type="button"
                  onClick={() => updateWm({ position: pos })}
                  className={`rounded-xl px-3.5 py-1.5 text-xs font-semibold ${
                    wm.position === pos
                      ? 'bg-emeraldBrand-700 text-white'
                      : 'bg-slate-100 text-slate-700 dark:bg-[#192621] dark:text-slate-300'
                  }`}
                >
                  {pos === 'bottom' ? t(lang, 'posBottom') : t(lang, 'posTop')}
                </button>
              ))}
            </div>
          </div>

          {/* Card Style */}
          <div>
            <p className="mb-2 text-xs font-bold uppercase tracking-wider text-slate-500">
              {t(lang, 'cardStyleLabel')}
            </p>
            <div className="flex gap-2">
              {(['dark', 'light', 'transparent'] as WatermarkCardStyle[]).map((cs) => (
                <button
                  key={cs}
                  type="button"
                  onClick={() => updateWm({ cardStyle: cs })}
                  className={`rounded-xl px-3.5 py-1.5 text-xs font-semibold ${
                    wm.cardStyle === cs
                      ? 'bg-emeraldBrand-700 text-white'
                      : 'bg-slate-100 text-slate-700 dark:bg-[#192621] dark:text-slate-300'
                  }`}
                >
                  {cs === 'dark'
                    ? t(lang, 'styleDark')
                    : cs === 'light'
                    ? t(lang, 'styleLight')
                    : t(lang, 'styleTransparent')}
                </button>
              ))}
            </div>
          </div>

          {/* Font Size */}
          <div>
            <p className="mb-2 text-xs font-bold uppercase tracking-wider text-slate-500">
              {t(lang, 'fontSizeLabel')}
            </p>
            <div className="flex gap-2">
              {(['small', 'medium', 'large'] as WatermarkFontSize[]).map((fs) => (
                <button
                  key={fs}
                  type="button"
                  onClick={() => updateWm({ fontSize: fs })}
                  className={`rounded-xl px-3.5 py-1.5 text-xs font-semibold ${
                    wm.fontSize === fs
                      ? 'bg-emeraldBrand-700 text-white'
                      : 'bg-slate-100 text-slate-700 dark:bg-[#192621] dark:text-slate-300'
                  }`}
                >
                  {fs === 'small'
                    ? t(lang, 'sizeSmall')
                    : fs === 'medium'
                    ? t(lang, 'sizeMedium')
                    : t(lang, 'sizeLarge')}
                </button>
              ))}
            </div>
          </div>

          {/* Opacity */}
          <div>
            <div className="mb-1 flex justify-between text-xs font-semibold">
              <span>{t(lang, 'opacityLabel')}</span>
              <span className="font-mono text-emeraldBrand-700 dark:text-emerald-300">
                {Math.round(wm.opacity * 100)}%
              </span>
            </div>
            <input
              type="range"
              min={0.4}
              max={1.0}
              step={0.02}
              value={wm.opacity}
              onChange={(e) => updateWm({ opacity: Number(e.target.value) })}
              className="w-full accent-emerald-600"
            />
          </div>

          {/* Field Toggles */}
          <div className="space-y-2 border-t border-slate-200 pt-3 dark:border-slate-800">
            <p className="text-xs font-bold uppercase tracking-wider text-slate-500">
              {t(lang, 'fieldsLabel')}
            </p>
            {(
              [
                ['showDateTime', t(lang, 'fieldDateTime')],
                ['showAddress', t(lang, 'fieldAddress')],
                ['showCoordinates', t(lang, 'fieldCoordinates')],
                ['showAccuracy', t(lang, 'fieldAccuracy')],
                ['showMapsUrl', t(lang, 'fieldMapsUrl')],
                ['showCustomNote', t(lang, 'fieldCustomNote')],
              ] as Array<[keyof WatermarkConfig, string]>
            ).map(([key, label]) => (
              <label key={key} className="flex cursor-pointer items-center justify-between py-1">
                <span className="text-sm">{label}</span>
                <input
                  type="checkbox"
                  checked={Boolean(wm[key])}
                  onChange={(e) => updateWm({ [key]: e.target.checked })}
                  className="h-4 w-4 accent-emerald-600"
                />
              </label>
            ))}
          </div>
        </div>
      </section>

      {/* Camera & GPS Settings */}
      <section className="space-y-3 rounded-2xl border border-slate-200 bg-white p-4 dark:border-emerald-950/60 dark:bg-[#121c18]">
        <h2 className="font-display text-base font-bold">{t(lang, 'cameraGpsSettings')}</h2>
        <label className="flex cursor-pointer items-center justify-between py-1">
          <span className="text-sm">{t(lang, 'gridLinesSetting')}</span>
          <input
            type="checkbox"
            checked={settings.gridLinesEnabled}
            onChange={(e) =>
              onUpdateSettings({ ...settings, gridLinesEnabled: e.target.checked })
            }
            className="h-4 w-4 accent-emerald-600"
          />
        </label>

        <div>
          <p className="mb-2 text-xs font-semibold text-slate-500">
            {t(lang, 'weakGpsThreshold')}
          </p>
          <div className="flex gap-2">
            {[25, 40, 60, 0].map((m) => (
              <button
                key={m}
                type="button"
                onClick={() =>
                  onUpdateSettings({ ...settings, weakGpsThresholdMeters: m })
                }
                className={`rounded-xl px-3 py-1.5 text-xs font-semibold ${
                  settings.weakGpsThresholdMeters === m
                    ? 'bg-emeraldBrand-700 text-white'
                    : 'bg-slate-100 text-slate-700 dark:bg-[#192621] dark:text-slate-300'
                }`}
              >
                {m === 0 ? t(lang, 'off') : `${m}m`}
              </button>
            ))}
          </div>
        </div>
      </section>

      {/* App Preferences */}
      <section className="space-y-4 rounded-2xl border border-slate-200 bg-white p-4 dark:border-emerald-950/60 dark:bg-[#121c18]">
        <h2 className="font-display text-base font-bold">{t(lang, 'appPreferences')}</h2>
        <div>
          <p className="mb-2 text-xs font-semibold text-slate-500">
            {t(lang, 'themeLabel')}
          </p>
          <div className="flex gap-2">
            {(['system', 'light', 'dark'] as ThemeMode[]).map((tm) => (
              <button
                key={tm}
                type="button"
                onClick={() => onUpdateSettings({ ...settings, themeMode: tm })}
                className={`rounded-xl px-3.5 py-1.5 text-xs font-semibold ${
                  settings.themeMode === tm
                    ? 'bg-emeraldBrand-700 text-white'
                    : 'bg-slate-100 text-slate-700 dark:bg-[#192621] dark:text-slate-300'
                }`}
              >
                {tm === 'system'
                  ? t(lang, 'themeSystem')
                  : tm === 'light'
                  ? t(lang, 'themeLight')
                  : t(lang, 'themeDark')}
              </button>
            ))}
          </div>
        </div>

        <div>
          <p className="mb-2 text-xs font-semibold text-slate-500">
            {t(lang, 'languageLabel')}
          </p>
          <div className="flex gap-2">
            {(
              [
                ['en', 'English'],
                ['hi', 'हिन्दी'],
              ] as Array<[AppLanguage, string]>
            ).map(([code, label]) => (
              <button
                key={code}
                type="button"
                onClick={() => onUpdateSettings({ ...settings, language: code })}
                className={`rounded-xl px-4 py-1.5 text-xs font-semibold ${
                  settings.language === code
                    ? 'bg-emeraldBrand-700 text-white'
                    : 'bg-slate-100 text-slate-700 dark:bg-[#192621] dark:text-slate-300'
                }`}
              >
                {label}
              </button>
            ))}
          </div>
        </div>
      </section>

      {/* Privacy Disclaimer */}
      <section className="rounded-2xl bg-slate-200/60 p-4 dark:bg-[#192621]">
        <h3 className="mb-1 text-xs font-bold">{t(lang, 'privacyTitle')}</h3>
        <p className="text-xs leading-relaxed text-slate-600 dark:text-slate-300">
          {t(lang, 'privacyBody')}
        </p>
      </section>
    </div>
  );
};
