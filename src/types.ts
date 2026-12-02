export type WatermarkTemplate =
  | 'minimal_professional'
  | 'classic_location_card'
  | 'compact_corner'
  | 'modern_glass_banner'
  | 'clean_text_overlay';

export type WatermarkPosition = 'bottom' | 'top';
export type WatermarkCardStyle = 'dark' | 'light' | 'transparent';
export type WatermarkFontSize = 'small' | 'medium' | 'large';
export type ThemeMode = 'system' | 'light' | 'dark';
export type AppLanguage = 'en' | 'hi';
export type AppTab = 'home' | 'camera' | 'preview' | 'history' | 'settings';
export type HistoryFilter = 'all' | 'today' | 'yesterday' | 'week' | 'month';
export type GpsAccuracyTier = 'high' | 'moderate' | 'low' | 'unavailable';

export interface WatermarkConfig {
  template: WatermarkTemplate;
  position: WatermarkPosition;
  cardStyle: WatermarkCardStyle;
  fontSize: WatermarkFontSize;
  opacity: number; // 0.40 - 1.00
  showDateTime: boolean;
  showAddress: boolean;
  showCoordinates: boolean;
  showAccuracy: boolean;
  showMapsUrl: boolean;
  showCustomNote: boolean;
}

export interface AppSettings {
  watermark: WatermarkConfig;
  gridLinesEnabled: boolean;
  weakGpsThresholdMeters: number; // 25 | 40 | 60 | 0 (Off)
  themeMode: ThemeMode;
  language: AppLanguage;
}

export interface GpsSnapshot {
  latitude: number;
  longitude: number;
  accuracyMeters: number;
  timestampMs: number;
  address: string;
  locality: string;
  isAddressPending: boolean;
}

export type GpsStatus =
  | { kind: 'searching' }
  | { kind: 'denied'; message: string }
  | { kind: 'error'; message: string }
  | { kind: 'ready'; snapshot: GpsSnapshot };

export interface GeoPhotoRecord {
  id: string;
  imageDataUrl: string;
  fileName: string;
  latitude: number;
  longitude: number;
  accuracyMeters: number;
  address: string;
  locality: string;
  customNote: string;
  captureTimeMs: number;
  isAddressPending: boolean;
  widthPx: number;
  heightPx: number;
  fileSizeBytes: number;
  templateUsed: WatermarkTemplate;
}

export interface WatermarkPayload {
  dateTimeText: string;
  addressText: string;
  coordinatesText: string;
  accuracyText: string;
  mapsUrlText: string;
  customNote: string;
}
