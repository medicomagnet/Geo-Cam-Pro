import { GeoPhotoRecord, GpsAccuracyTier } from '../types';

export function formatIstDate(epochMs: number): string {
  const parts = new Intl.DateTimeFormat('en-GB', {
    timeZone: 'Asia/Kolkata',
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  }).formatToParts(new Date(epochMs));

  const day = parts.find((p) => p.type === 'day')?.value ?? '01';
  const month = parts.find((p) => p.type === 'month')?.value ?? '01';
  const year = parts.find((p) => p.type === 'year')?.value ?? '2026';
  return `${day}-${month}-${year}`;
}

export function formatIstTime(epochMs: number): string {
  const str = new Intl.DateTimeFormat('en-US', {
    timeZone: 'Asia/Kolkata',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: true,
  }).format(new Date(epochMs));
  return `${str.toUpperCase()} IST`;
}

export function formatIstDateTime(epochMs: number): string {
  return `${formatIstDate(epochMs)} ${formatIstTime(epochMs)}`;
}

export function getIstDateKey(epochMs: number): string {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Kolkata',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(new Date(epochMs));
  const y = parts.find((p) => p.type === 'year')?.value ?? '2026';
  const m = parts.find((p) => p.type === 'month')?.value ?? '01';
  const d = parts.find((p) => p.type === 'day')?.value ?? '01';
  return `${y}-${m}-${d}`;
}

export function formatCoordinates(lat: number, lng: number): string {
  const latDir = lat >= 0 ? 'N' : 'S';
  const lngDir = lng >= 0 ? 'E' : 'W';
  return `${Math.abs(lat).toFixed(6)}° ${latDir}, ${Math.abs(lng).toFixed(6)}° ${lngDir}`;
}

export function formatAccuracy(accuracyMeters: number): string {
  return `±${Math.max(1, Math.round(accuracyMeters))}m`;
}

export function getAccuracyTier(accuracyMeters?: number | null): GpsAccuracyTier {
  if (accuracyMeters == null || accuracyMeters <= 0) return 'unavailable';
  if (accuracyMeters < 15) return 'high';
  if (accuracyMeters <= 40) return 'moderate';
  return 'low';
}

export function buildGoogleMapsUrl(lat: number, lng: number): string {
  return `https://maps.google.com/?q=${lat.toFixed(6)},${lng.toFixed(6)}`;
}

export function buildShortMapsDisplayUrl(lat: number, lng: number): string {
  return `maps.google.com/?q=${lat.toFixed(6)},${lng.toFixed(6)}`;
}

export function formatFileSize(bytes: number): string {
  if (bytes <= 0) return '0 KB';
  const mb = bytes / (1024 * 1024);
  if (mb >= 1) return `${mb.toFixed(2)} MB`;
  return `${Math.round(bytes / 1024)} KB`;
}

export function buildWhatsAppCaption(photo: GeoPhotoRecord): string {
  const lines = [
    '📍 GeoCam Pro Capture',
    `🕒 ${formatIstDateTime(photo.captureTimeMs)}`,
    `📌 ${photo.isAddressPending || !photo.address ? 'Address pending (Offline)' : photo.address}`,
    `🌐 ${formatCoordinates(photo.latitude, photo.longitude)}`,
    `🎯 Accuracy: ${formatAccuracy(photo.accuracyMeters)}`,
  ];
  if (photo.customNote.trim()) {
    lines.push(`📝 Note: ${photo.customNote.trim()}`);
  }
  lines.push(`🗺️ Map: ${buildGoogleMapsUrl(photo.latitude, photo.longitude)}`);
  return lines.join('\n');
}

export interface NominatimResult {
  address: string;
  locality: string;
  isPending: boolean;
}

export async function reverseGeocodeNominatim(
  lat: number,
  lng: number
): Promise<NominatimResult> {
  if (typeof navigator !== 'undefined' && !navigator.onLine) {
    return { address: '', locality: '', isPending: true };
  }

  const controller = new AbortController();
  const timer = window.setTimeout(() => controller.abort(), 5000);

  try {
    const url = `https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${encodeURIComponent(
      lat
    )}&lon=${encodeURIComponent(lng)}&zoom=18&addressdetails=1`;

    const res = await fetch(url, {
      signal: controller.signal,
      headers: {
        Accept: 'application/json',
      },
    });

    if (!res.ok) {
      return { address: '', locality: '', isPending: true };
    }

    const data = (await res.json()) as {
      display_name?: string;
      address?: {
        suburb?: string;
        neighbourhood?: string;
        village?: string;
        town?: string;
        city?: string;
        county?: string;
        state_district?: string;
        state?: string;
        postcode?: string;
      };
    };

    const addrObj = data.address;
    const locality =
      addrObj?.village ||
      addrObj?.town ||
      addrObj?.city ||
      addrObj?.suburb ||
      addrObj?.state_district ||
      addrObj?.state ||
      '';

    const displayName = data.display_name?.trim() ?? '';
    return {
      address: displayName,
      locality,
      isPending: !displayName,
    };
  } catch {
    return { address: '', locality: '', isPending: true };
  } finally {
    window.clearTimeout(timer);
  }
}
