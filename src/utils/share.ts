import { GeoPhotoRecord } from '../types';
import { buildGoogleMapsUrl, buildWhatsAppCaption } from './geo';

function dataUrlToFile(dataUrl: string, fileName: string): File {
  const [header, base64] = dataUrl.split(',');
  const mime = header.match(/:(.*?);/)?.[1] || 'image/jpeg';
  const binary = atob(base64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return new File([bytes], fileName, { type: mime });
}

export function downloadPhoto(photo: GeoPhotoRecord): void {
  const a = document.createElement('a');
  a.href = photo.imageDataUrl;
  a.download = photo.fileName;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
}

export async function shareToWhatsApp(photo: GeoPhotoRecord): Promise<void> {
  const caption = buildWhatsAppCaption(photo);
  const file = dataUrlToFile(photo.imageDataUrl, photo.fileName);

  if (
    typeof navigator !== 'undefined' &&
    typeof navigator.share === 'function' &&
    typeof navigator.canShare === 'function' &&
    navigator.canShare({ files: [file] })
  ) {
    try {
      await navigator.share({
        title: 'GeoCam Pro Photo',
        text: caption,
        files: [file],
      });
      return;
    } catch (err) {
      if ((err as DOMException)?.name === 'AbortError') return;
    }
  }

  // Fallback for desktop browsers: download JPEG & open WhatsApp Web/App with formatted caption
  downloadPhoto(photo);
  const waUrl = `https://wa.me/?text=${encodeURIComponent(caption)}`;
  window.open(waUrl, '_blank', 'noopener,noreferrer');
}

export async function shareMore(photo: GeoPhotoRecord): Promise<void> {
  const caption = buildWhatsAppCaption(photo);
  const file = dataUrlToFile(photo.imageDataUrl, photo.fileName);

  if (typeof navigator !== 'undefined' && typeof navigator.share === 'function') {
    try {
      if (navigator.canShare && navigator.canShare({ files: [file] })) {
        await navigator.share({
          title: 'GeoCam Pro Photo',
          text: caption,
          files: [file],
        });
      } else {
        await navigator.share({
          title: 'GeoCam Pro Photo',
          text: caption,
          url: buildGoogleMapsUrl(photo.latitude, photo.longitude),
        });
      }
      return;
    } catch {
      // Fallback to download
    }
  }

  downloadPhoto(photo);
}

export function openInGoogleMaps(lat: number, lng: number): void {
  window.open(buildGoogleMapsUrl(lat, lng), '_blank', 'noopener,noreferrer');
}

export async function copyToClipboard(text: string): Promise<boolean> {
  try {
    await navigator.clipboard.writeText(text);
    return true;
  } catch {
    return false;
  }
}
