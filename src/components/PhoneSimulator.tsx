import { useEffect, useMemo, useState } from 'react';
import {
  Battery,
  BookOpen,
  Camera,
  ChevronDown,
  ChevronRight,
  Fingerprint,
  Lock,
  Phone,
  Pin,
  Search,
  Wifi,
  X,
} from 'lucide-react';
import type { AppCategory, LauncherApp, LauncherConfig } from '../types/launcher';
import { ALL_CATEGORIES } from '../utils/categorizer';
import { AppIconGlyph } from './AppIconGlyph';

interface PhoneSimulatorProps {
  apps: LauncherApp[];
  config: LauncherConfig;
  isLocked: boolean;
  onToggleLock: () => void;
  onQuickToggleEReader: () => void;
  onLaunchApp: (app: LauncherApp) => void;
  onSelectAppForEdit?: (app: LauncherApp) => void;
}

export function PhoneSimulator({
  apps,
  config,
  isLocked,
  onToggleLock,
  onQuickToggleEReader,
  onLaunchApp,
  onSelectAppForEdit,
}: PhoneSimulatorProps) {
  const [now, setNow] = useState(() => new Date());
  const [query, setQuery] = useState('');
  const [drawerMode, setDrawerMode] = useState<'categories' | 'az'>('categories');
  const [expandedCategory, setExpandedCategory] = useState<AppCategory | null>('Comunicación');
  const [launchedToast, setLaunchedToast] = useState<LauncherApp | null>(null);
  const [lockNoticeToast, setLockNoticeToast] = useState<string | null>(null);

  useEffect(() => {
    const timer = window.setInterval(() => setNow(new Date()), 15000);
    return () => window.clearInterval(timer);
  }, []);

  useEffect(() => {
    if (!launchedToast) return;
    const t = window.setTimeout(() => setLaunchedToast(null), 1900);
    return () => window.clearTimeout(t);
  }, [launchedToast]);

  useEffect(() => {
    if (!lockNoticeToast) return;
    const t = window.setTimeout(() => setLockNoticeToast(null), 1800);
    return () => window.clearTimeout(t);
  }, [lockNoticeToast]);

  const timeString = useMemo(() => {
    return now.toLocaleTimeString('es-ES', {
      hour: '2-digit',
      minute: '2-digit',
      hour12: !config.clock24h,
    });
  }, [now, config.clock24h]);

  const dateString = useMemo(() => {
    const raw = now.toLocaleDateString('es-ES', {
      weekday: 'long',
      day: 'numeric',
      month: 'long',
    });
    return raw.charAt(0).toUpperCase() + raw.slice(1);
  }, [now]);

  const visibleApps = useMemo(() => {
    const q = query.trim().toLowerCase();
    return apps
      .filter((app) => {
        if (app.hidden) return false;
        if (config.focusMode && (app.category === 'Social' || app.category === 'Juegos')) {
          return false;
        }
        if (!q) return true;
        return (
          app.name.toLowerCase().includes(q) ||
          app.category.toLowerCase().includes(q) ||
          app.packageName.toLowerCase().includes(q)
        );
      })
      .sort((a, b) => {
        if (config.autoSortByUsage && b.launchCount !== a.launchCount) {
          return b.launchCount - a.launchCount;
        }
        return a.name.localeCompare(b.name, 'es');
      });
  }, [apps, query, config.focusMode, config.autoSortByUsage]);

  const pinnedApps = useMemo(
    () => visibleApps.filter((a) => a.pinned),
    [visibleApps]
  );

  const groupedByCategory = useMemo(() => {
    const map = new Map<AppCategory, LauncherApp[]>();
    for (const cat of ALL_CATEGORIES) {
      const list = visibleApps.filter((a) => a.category === cat);
      if (list.length > 0) {
        map.set(cat, list);
      }
    }
    return Array.from(map.entries());
  }, [visibleApps]);

  const isEReader = config.theme === 'ereader';

  const themeClasses = useMemo(() => {
    if (config.theme === 'ereader') {
      return {
        shell: 'bg-[#F0EEE6] text-[#1D1C18] eink-paper font-serif',
        surface: 'bg-[#EAE6D9] border-[#C9C3B2]',
        muted: 'text-[#5C584C]',
        subtleBorder: 'border-[#CFC9B8]',
        hoverRow: 'hover:bg-[#E2DDD0]',
        gridTile: 'bg-[#ECE8DC] border-[#CCC6B5] hover:border-[#1D1C18]',
        toast: 'bg-[#1D1C18] text-[#F0EEE6] border-[#1D1C18]',
      };
    }
    if (config.theme === 'amoled') {
      return {
        shell: 'bg-black text-zinc-100',
        surface: 'bg-[#111113] border-zinc-800/80',
        muted: 'text-zinc-500',
        subtleBorder: 'border-zinc-800/80',
        hoverRow: 'hover:bg-zinc-900/80',
        gridTile: 'bg-[#0F0F12] border-zinc-800/70 hover:border-zinc-600',
        toast: 'bg-zinc-900 text-zinc-100 border-zinc-700',
      };
    }
    if (config.theme === 'paper') {
      return {
        shell: 'bg-[#F7F7F3] text-zinc-900',
        surface: 'bg-white border-zinc-200',
        muted: 'text-zinc-500',
        subtleBorder: 'border-zinc-200/90',
        hoverRow: 'hover:bg-zinc-200/60',
        gridTile: 'bg-white border-zinc-200 hover:border-zinc-400',
        toast: 'bg-zinc-900 text-white border-zinc-800',
      };
    }
    return {
      shell: 'bg-[#12151B] text-zinc-100',
      surface: 'bg-[#1B1F28] border-slate-700/60',
      muted: 'text-slate-400',
      subtleBorder: 'border-slate-800',
      hoverRow: 'hover:bg-slate-800/70',
      gridTile: 'bg-[#1A1E26] border-slate-800 hover:border-slate-600',
      toast: 'bg-slate-800 text-zinc-100 border-slate-700',
    };
  }, [config.theme]);

  const handleOpenApp = (app: LauncherApp) => {
    setLaunchedToast(app);
    onLaunchApp(app);
  };

  const renderAppItem = (app: LauncherApp, showCategorySubtitle = false) => {
    if (config.displayMode === 'compact-grid' && !showCategorySubtitle) {
      return (
        <button
          key={app.id}
          type="button"
          onClick={() => handleOpenApp(app)}
          className={`flex flex-col items-center justify-center gap-1.5 p-2.5 rounded-xl border min-h-[68px] ${
            isEReader ? 'transition-none' : 'transition-colors'
          } ${themeClasses.gridTile}`}
        >
          <AppIconGlyph iconKey={app.iconKey} className="w-4 h-4 opacity-90" />
          <span className="text-[11px] font-medium truncate w-full text-center">
            {app.name}
          </span>
        </button>
      );
    }

    return (
      <div
        key={app.id}
        className={`group flex items-center justify-between rounded-lg px-2.5 py-2 ${
          isEReader ? 'transition-none' : 'transition-colors'
        } ${themeClasses.hoverRow}`}
      >
        <button
          type="button"
          onClick={() => handleOpenApp(app)}
          className="flex items-center gap-3 flex-1 text-left min-h-[28px]"
        >
          {config.displayMode !== 'text-only' && (
            <span className="flex items-center justify-center w-6 h-6 rounded-md opacity-80 shrink-0">
              <AppIconGlyph iconKey={app.iconKey} className="w-4 h-4" />
            </span>
          )}
          <span className="text-[15px] font-normal tracking-[-0.01em] truncate">
            {app.name}
          </span>
        </button>

        <div className="flex items-center gap-2 shrink-0">
          {showCategorySubtitle && (
            <span className={`text-[11px] ${themeClasses.muted}`}>
              {app.category}
            </span>
          )}
          {onSelectAppForEdit && (
            <button
              type="button"
              onClick={() => onSelectAppForEdit(app)}
              title="Editar categoría"
              className={`opacity-0 group-hover:opacity-100 focus:opacity-100 text-[11px] px-1.5 py-0.5 rounded ${
                isEReader ? 'transition-none' : 'transition-opacity'
              } ${themeClasses.muted}`}
            >
              Editar
            </button>
          )}
        </div>
      </div>
    );
  };

  const warmthOpacity = isEReader ? (config.readingWarmth / 100) * 0.24 : 0;

  return (
    <div className="flex flex-col items-center gap-3 select-none">
      {/* Realistic minimalist Android chassis */}
      <div className="relative w-[344px] sm:w-[364px] h-[712px] rounded-[44px] p-[11px] bg-zinc-900 shadow-2xl border border-zinc-800">
        {/* Interactive Hardware Power Button (locks / wakes phone) */}
        <button
          type="button"
          onClick={onToggleLock}
          title={isLocked ? 'Despertar / Desbloquear' : 'Botón de encendido (Bloquear)'}
          aria-label={isLocked ? 'Desbloquear pantalla' : 'Bloquear pantalla'}
          className="absolute -right-[4px] top-28 w-[4px] h-14 bg-zinc-600 hover:bg-zinc-400 rounded-r cursor-pointer transition-colors"
        />
        <div className="absolute -right-[3px] top-48 w-[3px] h-10 bg-zinc-700 rounded-r" />

        {/* Screen viewport */}
        <div
          className={`relative w-full h-full rounded-[34px] overflow-hidden flex flex-col ${
            isEReader ? 'transition-none' : 'transition-colors duration-200'
          } ${themeClasses.shell}`}
        >
          {/* Warm amber candlelight filter for E-Reader eye care */}
          {isEReader && warmthOpacity > 0 && (
            <div
              aria-hidden="true"
              className="absolute inset-0 z-30 pointer-events-none"
              style={{ backgroundColor: `rgba(217, 155, 58, ${warmthOpacity})` }}
            />
          )}

          {/* Android Status Bar */}
          <div className="relative z-10 flex items-center justify-between px-6 pt-3.5 pb-2 text-[11px] font-medium tabular-nums shrink-0">
            <span>
              {isLocked
                ? (config.launcherName.trim().split(/\s+/)[0] || 'Senda')
                : timeString}
            </span>
            {/* Camera punch-hole */}
            <div className="w-3 h-3 rounded-full bg-zinc-950 border border-zinc-800/70" />
            <div className="flex items-center gap-2 opacity-80">
              <Wifi className="w-3.5 h-3.5" />
              <div className="flex items-center gap-1">
                <span>94%</span>
                <Battery className="w-3.5 h-3.5" />
              </div>
            </div>
          </div>

          {isLocked ? (
            /* Interactive Minimalist Lock Screen */
            <div className="relative z-10 flex-1 flex flex-col justify-between px-7 pt-10 pb-6">
              <div
                className={
                  config.lockClockStyle === 'compact'
                    ? 'text-left space-y-2'
                    : 'text-center space-y-2'
                }
              >
                <div className={`inline-flex items-center gap-1.5 text-[11px] ${themeClasses.muted}`}>
                  <Lock className="w-3 h-3" />
                  <span>Bloqueado</span>
                </div>

                <div
                  className={`tabular-nums leading-none ${
                    config.lockClockStyle === 'editorial'
                      ? 'font-serif text-[58px] font-normal tracking-tight'
                      : config.lockClockStyle === 'compact'
                      ? 'text-[38px] font-semibold tracking-tight'
                      : 'text-[64px] font-light tracking-tight'
                  }`}
                >
                  {timeString}
                </div>

                <div className={`text-xs ${themeClasses.muted}`}>
                  {dateString}
                  {isEReader ? ' · Modo lectura' : ''}
                </div>

                {config.lockMessage.trim() && (
                  <p
                    className={`pt-4 text-xs leading-relaxed ${
                      config.lockClockStyle === 'compact' ? 'max-w-[240px]' : 'mx-auto max-w-[230px]'
                    } ${themeClasses.muted}`}
                  >
                    {config.lockMessage}
                  </p>
                )}
              </div>

              {/* Quiet distraction-free notification summary */}
              {config.lockShowNotifications && (
                <div
                  className={`mx-auto w-full rounded-xl border px-4 py-3 text-center space-y-1 ${themeClasses.surface}`}
                >
                  <div className="text-xs font-medium">Resumen discreto</div>
                  <div className={`text-[11px] leading-relaxed ${themeClasses.muted}`}>
                    2 mensajes en Comunicación · Calendario a las 16:00
                  </div>
                </div>
              )}

              {/* Lock screen toast for quick actions */}
              {lockNoticeToast && (
                <div className="mx-auto text-center">
                  <span
                    className={`inline-block px-3 py-1.5 rounded-lg border text-[11px] ${themeClasses.toast}`}
                  >
                    {lockNoticeToast}
                  </span>
                </div>
              )}

              {/* Bottom Lock Controls (Quick actions + Fingerprint unlock) */}
              <div className="space-y-4">
                <div className="flex items-center justify-between gap-3">
                  {config.lockShowQuickActions ? (
                    <button
                      type="button"
                      onClick={() => setLockNoticeToast('Acceso rápido: Teléfono')}
                      aria-label="Abrir teléfono desde pantalla de bloqueo"
                      className={`w-11 h-11 rounded-full border flex items-center justify-center transition-colors ${themeClasses.surface}`}
                    >
                      <Phone className="w-4 h-4" />
                    </button>
                  ) : (
                    <div className="w-11" />
                  )}

                  <button
                    type="button"
                    onClick={onToggleLock}
                    aria-label="Desbloquear dispositivo"
                    className={`flex flex-col items-center gap-1.5 px-4 py-2 rounded-2xl border transition-colors ${themeClasses.surface}`}
                  >
                    <Fingerprint className="w-5 h-5" />
                    <span className="text-[11px] font-medium">Desbloquear</span>
                  </button>

                  {config.lockShowQuickActions ? (
                    <button
                      type="button"
                      onClick={() => setLockNoticeToast('Acceso rápido: Cámara')}
                      aria-label="Abrir cámara desde pantalla de bloqueo"
                      className={`w-11 h-11 rounded-full border flex items-center justify-center transition-colors ${themeClasses.surface}`}
                    >
                      <Camera className="w-4 h-4" />
                    </button>
                  ) : (
                    <div className="w-11" />
                  )}
                </div>
              </div>
            </div>
          ) : (
            <>
              {/* Clock & Minimalist Header */}
              <div className="px-6 pt-4 pb-3 shrink-0">
                <div className="text-[42px] leading-none font-light tracking-tight tabular-nums">
                  {timeString}
                </div>
                <div className={`mt-1.5 flex items-center gap-2 text-xs ${themeClasses.muted}`}>
                  <span>{dateString}</span>
                  {config.focusMode && (
                    <>
                      <span aria-hidden="true">·</span>
                      <span>Modo enfoque</span>
                    </>
                  )}
                  {isEReader && (
                    <>
                      <span aria-hidden="true">·</span>
                      <span>E-Reader</span>
                    </>
                  )}
                </div>
              </div>

          {/* Mode Toggle inside launcher (Categorías / A-Z) */}
          <div className="px-6 pb-2 flex items-center justify-between shrink-0">
            <div className={`flex items-center gap-4 text-xs border-b ${themeClasses.subtleBorder} w-full pb-2`}>
              <button
                type="button"
                onClick={() => setDrawerMode('categories')}
                className={`font-medium transition-opacity whitespace-nowrap ${
                  drawerMode === 'categories' ? 'opacity-100 underline underline-offset-8' : 'opacity-50 hover:opacity-80'
                }`}
              >
                Por categorías
              </button>
              <button
                type="button"
                onClick={() => setDrawerMode('az')}
                className={`font-medium transition-opacity whitespace-nowrap ${
                  drawerMode === 'az' ? 'opacity-100 underline underline-offset-8' : 'opacity-50 hover:opacity-80'
                }`}
              >
                Todas (A–Z)
              </button>
              <span className={`ml-auto text-[11px] tabular-nums ${themeClasses.muted}`}>
                {visibleApps.length} apps
              </span>
            </div>
          </div>

          {/* Scrollable Launcher Body */}
          <div className="flex-1 overflow-y-auto kanso-scroll px-4 py-2 space-y-4">
            {query.trim().length > 0 ? (
              <div className="space-y-1">
                {visibleApps.length === 0 ? (
                  <p className={`px-2.5 py-6 text-xs text-center ${themeClasses.muted}`}>
                    Sin coincidencias para "{query}"
                  </p>
                ) : (
                  visibleApps.map((app) => renderAppItem(app, true))
                )}
              </div>
            ) : drawerMode === 'az' ? (
              <div
                className={
                  config.displayMode === 'compact-grid'
                    ? 'grid grid-cols-3 gap-2 px-1'
                    : 'space-y-0.5'
                }
              >
                {visibleApps.map((app) =>
                  renderAppItem(app, config.displayMode !== 'compact-grid')
                )}
              </div>
            ) : (
              <>
                {/* Pinned Essentials */}
                {pinnedApps.length > 0 && (
                  <div>
                    <div className={`px-2.5 pb-1.5 flex items-center gap-1.5 text-[11px] font-medium ${themeClasses.muted}`}>
                      <Pin className="w-3 h-3" />
                      <span>Fijadas</span>
                    </div>
                    <div
                      className={
                        config.displayMode === 'compact-grid'
                          ? 'grid grid-cols-3 gap-2 px-1'
                          : 'space-y-0.5'
                      }
                    >
                      {pinnedApps.map((app) => renderAppItem(app, false))}
                    </div>
                    <div className={`mx-2.5 mt-3 border-b ${themeClasses.subtleBorder}`} />
                  </div>
                )}

                {/* Auto-Organized Categories */}
                <div className="space-y-1 pb-4">
                  {groupedByCategory.map(([category, catApps]) => {
                    const isOpen = expandedCategory === category;
                    return (
                      <div key={category}>
                        <button
                          type="button"
                          onClick={() =>
                            setExpandedCategory(isOpen ? null : category)
                          }
                          className={`w-full flex items-center justify-between px-2.5 py-2.5 rounded-lg transition-colors ${themeClasses.hoverRow}`}
                        >
                          <div className="flex items-center gap-2">
                            {isOpen ? (
                              <ChevronDown className="w-3.5 h-3.5 opacity-60" />
                            ) : (
                              <ChevronRight className="w-3.5 h-3.5 opacity-60" />
                            )}
                            <span
                              className={`text-[15px] ${
                                isOpen ? 'font-semibold' : 'font-normal'
                              }`}
                            >
                              {category}
                            </span>
                          </div>
                          {config.showCategoryCounts && (
                            <span className={`text-xs tabular-nums ${themeClasses.muted}`}>
                              {catApps.length}
                            </span>
                          )}
                        </button>

                        {isOpen && (
                          <div
                            className={
                              config.displayMode === 'compact-grid'
                                ? 'grid grid-cols-3 gap-2 px-2 py-2'
                                : 'pl-5 pr-1 py-1 space-y-0.5'
                            }
                          >
                            {catApps.map((app) => renderAppItem(app, false))}
                          </div>
                        )}
                      </div>
                    );
                  })}
                </div>
              </>
            )}
          </div>

              {/* Launch Simulation Toast */}
              {launchedToast && (
                <div className="absolute left-5 right-5 bottom-20 z-20 pointer-events-none">
                  <div
                    className={`px-3.5 py-2.5 rounded-xl border shadow-lg flex items-center justify-between text-xs ${themeClasses.toast}`}
                  >
                    <span className="font-medium truncate">
                      Abriendo {launchedToast.name}
                    </span>
                    <span className="opacity-70 shrink-0 ml-2">
                      {launchedToast.category}
                    </span>
                  </div>
                </div>
              )}

              {/* Thumb-Zone Bottom Search */}
              {config.thumbSearchEnabled && (
                <div className="px-4 pt-2 pb-3 shrink-0">
                  <div
                    className={`flex items-center gap-2.5 px-3.5 py-2.5 rounded-2xl border ${themeClasses.surface}`}
                  >
                    <Search className={`w-4 h-4 shrink-0 ${themeClasses.muted}`} />
                    <input
                      type="text"
                      value={query}
                      onChange={(e) => setQuery(e.target.value)}
                      placeholder="Buscar aplicación..."
                      aria-label="Buscar aplicación en el simulador"
                      className="w-full bg-transparent text-sm outline-none placeholder:opacity-50"
                    />
                    {query && (
                      <button
                        type="button"
                        onClick={() => setQuery('')}
                        aria-label="Limpiar búsqueda"
                        className={`p-0.5 rounded ${themeClasses.muted}`}
                      >
                        <X className="w-3.5 h-3.5" />
                      </button>
                    )}
                  </div>
                </div>
              )}
            </>
          )}

          {/* Android Gesture Navigation Pill */}
          <div className="relative z-10 pb-2.5 pt-0.5 flex justify-center shrink-0">
            <div className="w-24 h-1 rounded-full bg-current opacity-20" />
          </div>
        </div>
      </div>

      {/* Quick simulator controls below device */}
      <div className="flex items-center gap-2 pt-1">
        <button
          type="button"
          onClick={onQuickToggleEReader}
          className={`inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium rounded-lg border transition-colors ${
            isEReader
              ? 'bg-zinc-900 text-white border-zinc-900'
              : 'bg-white text-zinc-700 border-zinc-200 hover:border-zinc-300'
          }`}
        >
          <BookOpen className="w-3.5 h-3.5" />
          <span>{isEReader ? 'Modo E-Reader activo' : 'Activar E-Reader'}</span>
        </button>

        {config.lockScreenEnabled && (
          <button
            type="button"
            onClick={onToggleLock}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium rounded-lg bg-white text-zinc-700 border border-zinc-200 hover:border-zinc-300 transition-colors"
          >
            <Lock className="w-3.5 h-3.5" />
            <span>{isLocked ? 'Desbloquear' : 'Bloquear pantalla'}</span>
          </button>
        )}
      </div>
    </div>
  );
}
