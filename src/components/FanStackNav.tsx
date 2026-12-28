import { useState } from 'react';
import { CalendarDays, Clock, Home, Music, Plus, Settings } from 'lucide-react';
import type { NavRoute } from '../types';

interface FanStackNavProps {
  activeRoute: NavRoute;
  accentColor: string;
  onNavigate: (route: NavRoute) => void;
}

export function FanStackNav({ activeRoute, accentColor, onNavigate }: FanStackNavProps) {
  const [expanded, setExpanded] = useState(false);

  const mainItems: { route: NavRoute; label: string; icon: typeof Home }[] = [
    { route: 'home', label: 'Home', icon: Home },
    { route: 'screentime', label: 'Screen Time', icon: Clock },
    { route: 'calendar', label: 'Calendar', icon: CalendarDays },
  ];

  const handleSelect = (route: NavRoute) => {
    setExpanded(false);
    onNavigate(route);
  };

  return (
    <nav
      aria-label="Primary navigation"
      className="pointer-events-none fixed inset-x-0 bottom-5 z-40 flex items-end justify-center px-4"
    >
      {/* Completely transparent floating Fan Stack (NO solid white bar background) */}
      <div className="pointer-events-auto relative flex items-center gap-3.5">
        {mainItems.map((item) => {
          const Icon = item.icon;
          const isActive = activeRoute === item.route || (item.route === 'home' && activeRoute === 'finance');
          return (
            <button
              key={item.route}
              type="button"
              onClick={() => handleSelect(item.route)}
              aria-label={item.label}
              aria-current={isActive ? 'page' : undefined}
              className="flex h-12 w-12 items-center justify-center rounded-full border transition-all duration-200 hover:-translate-y-0.5 active:scale-95 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-neutral-900 shadow-[0_8px_24px_rgba(0,0,0,0.09)] backdrop-blur-md"
              style={{
                backgroundColor: isActive ? '#171717' : 'rgba(255, 255, 255, 0.82)',
                borderColor: isActive ? '#171717' : 'rgba(23, 23, 23, 0.08)',
                color: isActive ? '#FFFFFF' : '#262626',
              }}
            >
              <Icon className="h-5 w-5" strokeWidth={1.9} />
            </button>
          );
        })}

        {/* Fan Stack trigger (+ rotates into ×) */}
        <div className="relative flex items-center justify-center">
          {/* Music button fanned up-left */}
          <button
            type="button"
            onClick={() => handleSelect('music')}
            aria-label="Music"
            tabIndex={expanded ? 0 : -1}
            data-testid="fan-music-btn"
            className="absolute flex h-11 w-11 items-center justify-center rounded-full border shadow-[0_10px_24px_rgba(0,0,0,0.12)] backdrop-blur-md transition-all duration-200 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-neutral-900"
            style={{
              backgroundColor: activeRoute === 'music' ? accentColor : 'rgba(255, 255, 255, 0.92)',
              borderColor: activeRoute === 'music' ? accentColor : 'rgba(23, 23, 23, 0.08)',
              color: activeRoute === 'music' ? '#FFFFFF' : '#171717',
              transform: expanded ? 'translate(-44px, -62px) scale(1)' : 'translate(0px, 0px) scale(0.4)',
              opacity: expanded ? 1 : 0,
              pointerEvents: expanded ? 'auto' : 'none',
            }}
          >
            <Music className="h-4.5 w-4.5" strokeWidth={2} />
          </button>

          {/* Settings button fanned up-right */}
          <button
            type="button"
            onClick={() => handleSelect('settings')}
            aria-label="Settings"
            tabIndex={expanded ? 0 : -1}
            data-testid="fan-settings-btn"
            className="absolute flex h-11 w-11 items-center justify-center rounded-full border shadow-[0_10px_24px_rgba(0,0,0,0.12)] backdrop-blur-md transition-all duration-200 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-neutral-900"
            style={{
              backgroundColor: activeRoute === 'settings' ? accentColor : 'rgba(255, 255, 255, 0.92)',
              borderColor: activeRoute === 'settings' ? accentColor : 'rgba(23, 23, 23, 0.08)',
              color: activeRoute === 'settings' ? '#FFFFFF' : '#171717',
              transform: expanded ? 'translate(22px, -74px) scale(1)' : 'translate(0px, 0px) scale(0.4)',
              opacity: expanded ? 1 : 0,
              pointerEvents: expanded ? 'auto' : 'none',
            }}
          >
            <Settings className="h-4.5 w-4.5" strokeWidth={2} />
          </button>

          <button
            type="button"
            onClick={() => setExpanded((prev) => !prev)}
            aria-label={expanded ? 'Close menu' : 'More navigation'}
            aria-expanded={expanded}
            data-testid="fan-toggle-btn"
            className="relative z-10 flex h-12 w-12 items-center justify-center rounded-full text-white shadow-[0_10px_26px_rgba(0,0,0,0.18)] transition-all duration-200 hover:-translate-y-0.5 active:scale-95 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-offset-2"
            style={{
              backgroundColor: expanded ? '#171717' : accentColor,
            }}
          >
            <Plus
              className="h-5 w-5 transition-transform duration-200"
              strokeWidth={2.3}
              style={{ transform: expanded ? 'rotate(45deg)' : 'rotate(0deg)' }}
            />
          </button>
        </div>
      </div>
    </nav>
  );
}
