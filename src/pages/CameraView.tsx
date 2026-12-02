import React, { useEffect, useRef, useState } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  Edit3,
  Flashlight,
  FlashlightOff,
  Grid,
  RefreshCw,
  ZoomIn,
} from 'lucide-react';
import { AppLanguage, AppSettings, GeoPhotoRecord, GpsStatus } from '../types';
import { t } from '../i18n/translations';
import {
  buildShortMapsDisplayUrl,
  formatAccuracy,
  formatCoordinates,
  formatIstDateTime,
  reverseGeocodeNominatim,
} from '../utils/geo';
import { burnWatermarkOnCanvas, exportCanvasToJpeg } from '../utils/watermarkCanvas';
import { WatermarkPreviewOverlay } from '../components/WatermarkPreviewOverlay';
import { GpsStatusPill } from '../components/GpsStatusBadge';

interface CameraViewProps {
  lang: AppLanguage;
  settings: AppSettings;
  gpsStatus: GpsStatus;
  onBack: () => void;
  onCaptured: (record: GeoPhotoRecord) => Promise<void>;
}

interface ImageCaptureLike {
  takePhoto(): Promise<Blob>;
}

export const CameraView: React.FC<CameraViewProps> = ({
  lang,
  settings,
  gpsStatus,
  onBack,
  onCaptured,
}) => {
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const streamRef = useRef<MediaStream | null>(null);

  const [facingMode, setFacingMode] = useState<'environment' | 'user'>('environment');
  const [torchSupported, setTorchSupported] = useState(false);
  const [torchOn, setTorchOn] = useState(false);
  const [zoomCaps, setZoomCaps] = useState<{ min: number; max: number; step: number } | null>(
    null
  );
  const [zoomValue, setZoomValue] = useState(1);
  const [showGrid, setShowGrid] = useState(settings.gridLinesEnabled);
  const [cameraError, setCameraError] = useState<string | null>(null);
  const [isCapturing, setIsCapturing] = useState(false);
  const [nowMs, setNowMs] = useState(() => Date.now());
  const [customNote, setCustomNote] = useState('');
  const [showNoteModal, setShowNoteModal] = useState(false);
  const [noteDraft, setNoteDraft] = useState('');

  useEffect(() => {
    const id = window.setInterval(() => setNowMs(Date.now()), 1000);
    return () => window.clearInterval(id);
  }, []);

  useEffect(() => {
    let cancelled = false;

    async function startCamera() {
      setCameraError(null);
      setTorchOn(false);
      if (streamRef.current) {
        streamRef.current.getTracks().forEach((tr) => tr.stop());
        streamRef.current = null;
      }

      if (!navigator.mediaDevices?.getUserMedia) {
        setCameraError(t(lang, 'cameraPermissionError'));
        return;
      }

      try {
        const stream = await navigator.mediaDevices.getUserMedia({
          video: {
            facingMode: { ideal: facingMode },
            width: { ideal: 4096 },
            height: { ideal: 2160 },
          },
          audio: false,
        });

        if (cancelled) {
          stream.getTracks().forEach((tr) => tr.stop());
          return;
        }

        streamRef.current = stream;
        if (videoRef.current) {
          videoRef.current.srcObject = stream;
        }

        const track = stream.getVideoTracks()[0];
        const caps = track?.getCapabilities?.() as
          | (MediaTrackCapabilities & {
              torch?: boolean;
              zoom?: { min: number; max: number; step: number };
            })
          | undefined;

        setTorchSupported(Boolean(caps?.torch) && facingMode === 'environment');
        if (caps?.zoom && caps.zoom.max > caps.zoom.min) {
          setZoomCaps({
            min: caps.zoom.min,
            max: Math.min(caps.zoom.max, 6),
            step: caps.zoom.step || 0.1,
          });
          setZoomValue(caps.zoom.min);
        } else {
          setZoomCaps(null);
          setZoomValue(1);
        }
      } catch {
        setCameraError(t(lang, 'cameraPermissionError'));
      }
    }

    void startCamera();

    return () => {
      cancelled = true;
      if (streamRef.current) {
        streamRef.current.getTracks().forEach((tr) => tr.stop());
        streamRef.current = null;
      }
    };
  }, [facingMode, lang]);

  const toggleTorch = async () => {
    const track = streamRef.current?.getVideoTracks()[0];
    if (!track || !torchSupported) return;
    const next = !torchOn;
    try {
      await track.applyConstraints({
        advanced: [{ torch: next } as MediaTrackConstraintSet],
      });
      setTorchOn(next);
    } catch {
      // Ignore unsupported hardware constraint errors
    }
  };

  const handleZoomChange = async (nextZoom: number) => {
    setZoomValue(nextZoom);
    const track = streamRef.current?.getVideoTracks()[0];
    if (!track || !zoomCaps) return;
    try {
      await track.applyConstraints({
        advanced: [{ zoom: nextZoom } as MediaTrackConstraintSet],
      });
    } catch {
      // Ignore
    }
  };

  const capturePhoto = async () => {
    if (isCapturing) return;
    const video = videoRef.current;
    const track = streamRef.current?.getVideoTracks()[0];
    if (!video || !track) return;

    setIsCapturing(true);
    try {
      const captureTimeMs = Date.now();

      // Freeze live GPS snapshot or attempt immediate fix
      let lat = 0;
      let lng = 0;
      let acc = 999;
      let address = '';
      let locality = '';
      let isPending = true;

      if (gpsStatus.kind === 'ready') {
        lat = gpsStatus.snapshot.latitude;
        lng = gpsStatus.snapshot.longitude;
        acc = gpsStatus.snapshot.accuracyMeters;
        address = gpsStatus.snapshot.address;
        locality = gpsStatus.snapshot.locality;
        isPending = gpsStatus.snapshot.isAddressPending;
      } else if (navigator.geolocation) {
        const freshPos = await new Promise<GeolocationPosition | null>((resolve) => {
          navigator.geolocation.getCurrentPosition(
            (p) => resolve(p),
            () => resolve(null),
            { enableHighAccuracy: true, timeout: 3000, maximumAge: 15000 }
          );
        });
        if (freshPos) {
          lat = freshPos.coords.latitude;
          lng = freshPos.coords.longitude;
          acc = freshPos.coords.accuracy;
          const geo = await reverseGeocodeNominatim(lat, lng);
          address = geo.address;
          locality = geo.locality;
          isPending = geo.isPending;
        }
      }

      // Draw full-resolution frame onto HTML5 <canvas>
      const canvas = document.createElement('canvas');
      const winWithImageCapture = window as unknown as {
        ImageCapture?: new (t: MediaStreamTrack) => ImageCaptureLike;
      };

      let drewFromImageCapture = false;
      if (winWithImageCapture.ImageCapture) {
        try {
          const ic = new winWithImageCapture.ImageCapture(track);
          const photoBlob = await ic.takePhoto();
          const bitmap = await createImageBitmap(photoBlob);
          canvas.width = bitmap.width;
          canvas.height = bitmap.height;
          const ctx = canvas.getContext('2d');
          if (ctx) {
            if (facingMode === 'user') {
              ctx.translate(canvas.width, 0);
              ctx.scale(-1, 1);
            }
            ctx.drawImage(bitmap, 0, 0);
            ctx.setTransform(1, 0, 0, 1, 0, 0);
            drewFromImageCapture = true;
          }
          bitmap.close();
        } catch {
          drewFromImageCapture = false;
        }
      }

      if (!drewFromImageCapture) {
        const vw = video.videoWidth || 1920;
        const vh = video.videoHeight || 1080;
        canvas.width = vw;
        canvas.height = vh;
        const ctx = canvas.getContext('2d');
        if (ctx) {
          if (facingMode === 'user') {
            ctx.translate(vw, 0);
            ctx.scale(-1, 1);
          }
          ctx.drawImage(video, 0, 0, vw, vh);
          ctx.setTransform(1, 0, 0, 1, 0, 0);
        }
      }

      const payload = {
        dateTimeText: formatIstDateTime(captureTimeMs),
        addressText:
          isPending || !address ? t(lang, 'offlinePendingAddress') : address,
        coordinatesText: formatCoordinates(lat, lng),
        accuracyText: formatAccuracy(acc),
        mapsUrlText: buildShortMapsDisplayUrl(lat, lng),
        customNote: customNote.trim(),
      };

      burnWatermarkOnCanvas(canvas, payload, settings.watermark);

      const { dataUrl, byteSize } = await exportCanvasToJpeg(canvas);

      const record: GeoPhotoRecord = {
        id: `${captureTimeMs}_${Math.random().toString(36).slice(2, 8)}`,
        imageDataUrl: dataUrl,
        fileName: `GEOCAM_${captureTimeMs}.jpg`,
        latitude: lat,
        longitude: lng,
        accuracyMeters: acc,
        address,
        locality,
        customNote: customNote.trim(),
        captureTimeMs,
        isAddressPending: isPending || !address,
        widthPx: canvas.width,
        heightPx: canvas.height,
        fileSizeBytes: byteSize,
        templateUsed: settings.watermark.template,
      };

      setCustomNote('');
      await onCaptured(record);
    } finally {
      setIsCapturing(false);
    }
  };

  const livePayload = {
    dateTimeText: formatIstDateTime(nowMs),
    addressText:
      gpsStatus.kind === 'ready'
        ? gpsStatus.snapshot.isAddressPending || !gpsStatus.snapshot.address
          ? t(lang, 'offlinePendingAddress')
          : gpsStatus.snapshot.address
        : t(lang, 'searchingGpsBanner'),
    coordinatesText:
      gpsStatus.kind === 'ready'
        ? formatCoordinates(gpsStatus.snapshot.latitude, gpsStatus.snapshot.longitude)
        : '--.------° N, --.------° E',
    accuracyText:
      gpsStatus.kind === 'ready'
        ? formatAccuracy(gpsStatus.snapshot.accuracyMeters)
        : '±--m',
    mapsUrlText:
      gpsStatus.kind === 'ready'
        ? buildShortMapsDisplayUrl(
            gpsStatus.snapshot.latitude,
            gpsStatus.snapshot.longitude
          )
        : 'maps.google.com/?q=...',
    customNote,
  };

  const showWeakWarning =
    gpsStatus.kind === 'searching' ||
    gpsStatus.kind === 'denied' ||
    gpsStatus.kind === 'error' ||
    (gpsStatus.kind === 'ready' &&
      settings.weakGpsThresholdMeters > 0 &&
      gpsStatus.snapshot.accuracyMeters > settings.weakGpsThresholdMeters);

  return (
    <div className="relative flex h-full w-full flex-col overflow-hidden bg-black text-white">
      {/* Live Camera Feed */}
      {cameraError ? (
        <div className="flex flex-1 flex-col items-center justify-center gap-4 p-6 text-center">
          <AlertTriangle className="h-12 w-12 text-amber-400" />
          <p className="max-w-sm text-sm text-slate-200">{cameraError}</p>
          <button
            type="button"
            onClick={onBack}
            className="rounded-xl bg-white/15 px-5 py-2.5 text-sm font-semibold"
          >
            {t(lang, 'navHome')}
          </button>
        </div>
      ) : (
        <video
          ref={videoRef}
          autoPlay
          playsInline
          muted
          className={`h-full w-full object-cover ${
            facingMode === 'user' ? '-scale-x-100' : ''
          }`}
        />
      )}

      {/* 3x3 Rule-of-Thirds Grid */}
      {showGrid && !cameraError && (
        <div className="pointer-events-none absolute inset-0 grid grid-cols-3 grid-rows-3">
          {Array.from({ length: 9 }).map((_, idx) => (
            <div key={idx} className="border border-white/25" />
          ))}
        </div>
      )}

      {/* Top HUD */}
      <div className="safe-pt absolute inset-x-0 top-0 z-10 flex flex-col gap-2 px-3">
        <div className="flex items-center justify-between gap-2">
          <button
            type="button"
            onClick={onBack}
            aria-label="Back"
            className="flex h-11 w-11 items-center justify-center rounded-full bg-black/55 text-white backdrop-blur-md"
          >
            <ArrowLeft className="h-5 w-5" />
          </button>

          <div className="flex items-center gap-2 rounded-full bg-black/60 px-2.5 py-1 backdrop-blur-md">
            <GpsStatusPill status={gpsStatus} lang={lang} />
            {gpsStatus.kind === 'ready' && (
              <span className="pr-1 font-mono text-xs font-bold">
                {formatAccuracy(gpsStatus.snapshot.accuracyMeters)}
              </span>
            )}
          </div>

          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => setShowGrid((g) => !g)}
              aria-label={t(lang, 'toggleGrid')}
              className={`flex h-11 w-11 items-center justify-center rounded-full backdrop-blur-md ${
                showGrid ? 'bg-emerald-600/80' : 'bg-black/55'
              }`}
            >
              <Grid className="h-5 w-5" />
            </button>
            {torchSupported && (
              <button
                type="button"
                onClick={() => void toggleTorch()}
                aria-label={t(lang, 'toggleFlash')}
                className={`flex h-11 w-11 items-center justify-center rounded-full backdrop-blur-md ${
                  torchOn ? 'bg-amber-500 text-black' : 'bg-black/55 text-white'
                }`}
              >
                {torchOn ? (
                  <Flashlight className="h-5 w-5" />
                ) : (
                  <FlashlightOff className="h-5 w-5" />
                )}
              </button>
            )}
          </div>
        </div>

        {/* Non-blocking GPS Warning */}
        {showWeakWarning && (
          <div className="flex items-center gap-2 rounded-xl bg-amber-600/90 px-3 py-2 text-xs font-medium text-white backdrop-blur-md">
            <AlertTriangle className="h-4 w-4 shrink-0" />
            <span>
              {gpsStatus.kind === 'searching'
                ? t(lang, 'searchingGpsBanner')
                : gpsStatus.kind === 'denied' || gpsStatus.kind === 'error'
                ? t(lang, 'gpsDeniedBanner')
                : `${t(lang, 'weakGpsBanner')} (${formatAccuracy(
                    gpsStatus.snapshot.accuracyMeters
                  )})`}
            </span>
          </div>
        )}

        {settings.watermark.position === 'top' && (
          <WatermarkPreviewOverlay payload={livePayload} config={settings.watermark} />
        )}
      </div>

      {/* Bottom HUD */}
      <div className="safe-pb absolute inset-x-0 bottom-0 z-10 flex flex-col gap-3 bg-gradient-to-t from-black/80 via-black/40 to-transparent px-4 pt-6">
        {settings.watermark.position === 'bottom' && (
          <WatermarkPreviewOverlay payload={livePayload} config={settings.watermark} />
        )}

        {/* Note & Zoom Row */}
        <div className="flex items-center justify-between gap-3">
          <button
            type="button"
            onClick={() => {
              setNoteDraft(customNote);
              setShowNoteModal(true);
            }}
            className="inline-flex min-h-[40px] items-center gap-1.5 rounded-full bg-black/65 px-3.5 text-xs font-medium text-white backdrop-blur-md"
          >
            <Edit3 className="h-3.5 w-3.5 text-[#5ee2b3]" />
            <span className="max-w-[180px] truncate">
              {customNote.trim() ? customNote : t(lang, 'addNote')}
            </span>
          </button>

          {zoomCaps && (
            <div className="flex items-center gap-2 rounded-full bg-black/65 px-3 py-1.5 backdrop-blur-md">
              <ZoomIn className="h-3.5 w-3.5 text-[#5ee2b3]" />
              <input
                type="range"
                min={zoomCaps.min}
                max={zoomCaps.max}
                step={zoomCaps.step}
                value={zoomValue}
                onChange={(e) => void handleZoomChange(Number(e.target.value))}
                className="w-24 accent-emerald-400"
              />
              <span className="font-mono text-xs">{zoomValue.toFixed(1)}x</span>
            </div>
          )}
        </div>

        {/* Shutter Row */}
        <div className="flex items-center justify-around py-1">
          <div className="w-12" />
          <button
            type="button"
            disabled={isCapturing || Boolean(cameraError)}
            onClick={() => void capturePhoto()}
            aria-label={t(lang, 'captureGeoPhoto')}
            className="flex h-20 w-20 items-center justify-center rounded-full border-4 border-white p-1.5 transition active:scale-95 disabled:opacity-50"
          >
            <div className="h-full w-full rounded-full bg-white" />
          </button>
          <button
            type="button"
            onClick={() =>
              setFacingMode((m) => (m === 'environment' ? 'user' : 'environment'))
            }
            aria-label={t(lang, 'switchCamera')}
            className="flex h-12 w-12 items-center justify-center rounded-full bg-black/60 text-white backdrop-blur-md"
          >
            <RefreshCw className="h-5 w-5" />
          </button>
        </div>
      </div>

      {/* Add Note Modal */}
      {showNoteModal && (
        <div className="fixed inset-0 z-30 flex items-center justify-center bg-black/70 p-4">
          <div className="w-full max-w-sm rounded-2xl bg-white p-5 text-slate-900 shadow-xl dark:bg-[#121c18] dark:text-slate-100">
            <h3 className="mb-3 font-display text-base font-bold">
              {t(lang, 'addNote')}
            </h3>
            <input
              type="text"
              maxLength={120}
              value={noteDraft}
              onChange={(e) => setNoteDraft(e.target.value)}
              placeholder={t(lang, 'notePlaceholder')}
              className="mb-4 w-full rounded-xl border border-slate-300 bg-transparent px-3 py-2.5 text-sm outline-none focus:border-emerald-600 dark:border-slate-700"
            />
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowNoteModal(false)}
                className="min-h-[44px] rounded-xl px-4 text-sm font-medium text-slate-600 dark:text-slate-300"
              >
                {t(lang, 'cancel')}
              </button>
              <button
                type="button"
                onClick={() => {
                  setCustomNote(noteDraft);
                  setShowNoteModal(false);
                }}
                className="min-h-[44px] rounded-xl bg-emeraldBrand-700 px-5 text-sm font-semibold text-white"
              >
                {t(lang, 'saveNote')}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
