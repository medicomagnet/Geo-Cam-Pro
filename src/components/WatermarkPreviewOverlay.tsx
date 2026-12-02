import React from 'react';
import { MapPin } from 'lucide-react';
import { WatermarkConfig, WatermarkPayload } from '../types';

interface WatermarkPreviewOverlayProps {
  payload: WatermarkPayload;
  config: WatermarkConfig;
}

export const WatermarkPreviewOverlay: React.FC<WatermarkPreviewOverlayProps> = ({
  payload,
  config,
}) => {
  const isLight = config.cardStyle === 'light';
  const isTransparent = config.cardStyle === 'transparent';

  const bgAlpha =
    config.template === 'clean_text_overlay'
      ? 0
      : isTransparent
      ? config.opacity * 0.35
      : config.opacity;

  const bgColor = isLight
    ? `rgba(248, 251, 249, ${bgAlpha})`
    : `rgba(11, 18, 16, ${bgAlpha})`;

  const primaryText =
    isLight && config.template !== 'clean_text_overlay' ? 'text-[#121c18]' : 'text-white';
  const secondaryText =
    isLight && config.template !== 'clean_text_overlay'
      ? 'text-[#3f4944]'
      : 'text-[#e0ece7]/90';
  const accentText =
    isLight && config.template !== 'clean_text_overlay' ? 'text-[#0b6e4f]' : 'text-[#5ee2b3]';
  const accentBg =
    isLight && config.template !== 'clean_text_overlay' ? 'bg-[#0b6e4f]' : 'bg-[#5ee2b3]';

  const scaleClass =
    config.fontSize === 'small'
      ? 'text-[10px]'
      : config.fontSize === 'large'
      ? 'text-[13px]'
      : 'text-[11.5px]';

  const metaLine = [
    config.showDateTime ? payload.dateTimeText : '',
    config.showCoordinates ? payload.coordinatesText : '',
    config.showAccuracy ? payload.accuracyText : '',
  ]
    .filter(Boolean)
    .join(' • ');

  if (config.template === 'clean_text_overlay') {
    return (
      <div
        className={`w-full space-y-0.5 px-1 py-0.5 text-white drop-shadow-[0_1.5px_3px_rgba(0,0,0,0.95)] ${scaleClass}`}
      >
        {config.showAddress && (
          <p className="font-semibold leading-snug line-clamp-2">{payload.addressText}</p>
        )}
        {metaLine && <p className="font-mono text-[0.85em]">{metaLine}</p>}
        {config.showMapsUrl && (
          <p className="font-mono text-[0.82em] text-[#a0ffd7]">{payload.mapsUrlText}</p>
        )}
        {config.showCustomNote && payload.customNote.trim() && (
          <p className="font-semibold">Note: {payload.customNote.trim()}</p>
        )}
      </div>
    );
  }

  if (config.template === 'modern_glass_banner') {
    return (
      <div
        style={{ backgroundColor: bgColor }}
        className={`flex w-full items-center gap-2.5 px-3 py-2.5 backdrop-blur-sm ${scaleClass}`}
      >
        <div className="min-w-0 flex-1 space-y-0.5">
          {config.showAddress && (
            <p className={`font-bold leading-snug line-clamp-2 ${primaryText}`}>
              {payload.addressText}
            </p>
          )}
          {config.showCustomNote && payload.customNote.trim() && (
            <p className={`truncate font-semibold text-[0.9em] ${accentText}`}>
              Note: {payload.customNote.trim()}
            </p>
          )}
        </div>
        <div className={`h-9 w-px shrink-0 opacity-40 ${accentBg}`} />
        <div className="min-w-0 flex-1 space-y-0.5 text-right font-mono">
          {config.showDateTime && (
            <p className={`font-bold text-[0.88em] ${accentText}`}>{payload.dateTimeText}</p>
          )}
          {(config.showCoordinates || config.showAccuracy) && (
            <p className={`truncate text-[0.82em] ${secondaryText}`}>
              {[
                config.showCoordinates ? payload.coordinatesText : '',
                config.showAccuracy ? payload.accuracyText : '',
              ]
                .filter(Boolean)
                .join(' • ')}
            </p>
          )}
          {config.showMapsUrl && (
            <p className={`truncate text-[0.8em] ${secondaryText}`}>{payload.mapsUrlText}</p>
          )}
        </div>
      </div>
    );
  }

  if (config.template === 'compact_corner') {
    return (
      <div className="flex w-full justify-start">
        <div
          style={{ backgroundColor: bgColor }}
          className={`max-w-[78%] space-y-0.5 rounded-xl px-2.5 py-2 backdrop-blur-sm ${scaleClass}`}
        >
          {config.showAddress && (
            <p className={`truncate font-semibold ${primaryText}`}>{payload.addressText}</p>
          )}
          {metaLine && (
            <p className={`font-mono text-[0.82em] ${secondaryText}`}>{metaLine}</p>
          )}
          {config.showMapsUrl && (
            <p className={`truncate font-mono text-[0.8em] ${accentText}`}>
              {payload.mapsUrlText}
            </p>
          )}
          {config.showCustomNote && payload.customNote.trim() && (
            <p className={`truncate font-medium text-[0.88em] ${primaryText}`}>
              {payload.customNote.trim()}
            </p>
          )}
        </div>
      </div>
    );
  }

  if (config.template === 'classic_location_card') {
    return (
      <div
        style={{ backgroundColor: bgColor }}
        className={`flex w-full items-stretch gap-2.5 rounded-xl p-2.5 backdrop-blur-sm ${scaleClass}`}
      >
        <div className={`w-1 shrink-0 rounded-full ${accentBg}`} />
        <div className="min-w-0 flex-1 space-y-0.5">
          {(config.showDateTime || config.showAccuracy) && (
            <p className={`font-display font-bold text-[0.88em] ${accentText}`}>
              {[
                config.showDateTime ? payload.dateTimeText : '',
                config.showAccuracy ? payload.accuracyText : '',
              ]
                .filter(Boolean)
                .join(' • ')}
            </p>
          )}
          {config.showAddress && (
            <p className={`font-bold leading-snug line-clamp-2 ${primaryText}`}>
              {payload.addressText}
            </p>
          )}
          {config.showCoordinates && (
            <p className={`font-mono text-[0.85em] ${secondaryText}`}>
              {payload.coordinatesText}
            </p>
          )}
          {config.showMapsUrl && (
            <p className={`truncate font-mono text-[0.82em] ${secondaryText}`}>
              {payload.mapsUrlText}
            </p>
          )}
          {config.showCustomNote && payload.customNote.trim() && (
            <p className={`text-[0.88em] ${primaryText}`}>
              Note: {payload.customNote.trim()}
            </p>
          )}
        </div>
      </div>
    );
  }

  // Minimal Professional (Default)
  return (
    <div
      style={{ backgroundColor: bgColor }}
      className={`flex w-full items-start gap-2 rounded-xl border border-emerald-400/35 px-3 py-2.5 backdrop-blur-sm ${scaleClass}`}
    >
      <MapPin className={`mt-0.5 h-4 w-4 shrink-0 ${accentText}`} />
      <div className="min-w-0 flex-1 space-y-0.5">
        {config.showAddress && (
          <p className={`font-bold leading-snug line-clamp-2 ${primaryText}`}>
            {payload.addressText}
          </p>
        )}
        {metaLine && (
          <p className={`font-mono text-[0.85em] ${secondaryText}`}>{metaLine}</p>
        )}
        {config.showMapsUrl && (
          <p className={`truncate font-mono text-[0.82em] ${accentText}`}>
            {payload.mapsUrlText}
          </p>
        )}
        {config.showCustomNote && payload.customNote.trim() && (
          <p className={`font-semibold text-[0.88em] ${accentText}`}>
            Note: {payload.customNote.trim()}
          </p>
        )}
      </div>
    </div>
  );
};
