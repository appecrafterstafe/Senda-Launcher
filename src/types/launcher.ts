export type AppCategory =
  | 'Comunicación'
  | 'Productividad'
  | 'Finanzas'
  | 'Multimedia'
  | 'Utilidades'
  | 'Social'
  | 'Salud'
  | 'Viajes'
  | 'Compras'
  | 'Juegos'
  | 'Sistema';

export type AndroidCategoryFlag =
  | 'CATEGORY_SOCIAL'
  | 'CATEGORY_PRODUCTIVITY'
  | 'CATEGORY_AUDIO'
  | 'CATEGORY_VIDEO'
  | 'CATEGORY_IMAGE'
  | 'CATEGORY_MAPS'
  | 'CATEGORY_NEWS'
  | 'CATEGORY_GAME'
  | 'CATEGORY_UNDEFINED';

export type LauncherTheme = 'amoled' | 'paper' | 'slate' | 'ereader';

export type DisplayMode = 'text-only' | 'monochrome-icon' | 'compact-grid';

export type LockClockStyle = 'minimal' | 'editorial' | 'compact';

export interface LauncherApp {
  id: string;
  name: string;
  packageName: string;
  iconKey: string;
  category: AppCategory;
  autoCategory: AppCategory;
  matchReason: string;
  androidFlag: AndroidCategoryFlag;
  pinned: boolean;
  hidden: boolean;
  launchCount: number;
  lastLaunchedAt?: number;
}

export interface CategoryRule {
  category: AppCategory;
  packagePrefixes: string[];
  keywords: string[];
  androidFlags: AndroidCategoryFlag[];
  description: string;
}

export interface LauncherConfig {
  launcherName: string;
  theme: LauncherTheme;
  displayMode: DisplayMode;
  showCategoryCounts: boolean;
  focusMode: boolean;
  autoSortByUsage: boolean;
  thumbSearchEnabled: boolean;
  showGreeting: boolean;
  clock24h: boolean;
  readingWarmth: number;
  lockScreenEnabled: boolean;
  lockClockStyle: LockClockStyle;
  lockShowNotifications: boolean;
  lockShowQuickActions: boolean;
  lockMessage: string;
}
