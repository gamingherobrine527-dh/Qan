import { useMemo, useState } from 'react';
import { AlarmClock, ChevronDown, ChevronUp, GripVertical, Plus, Trash2 } from 'lucide-react';
import type { AlarmItem, CalendarEvent, RingtoneItem } from '../types';
import { synthEngine } from '../utils/audioEngine';

interface CalendarScreenProps {
  events: CalendarEvent[];
  alarms: AlarmItem[];
  ringtones: RingtoneItem[];
  accentColor: string;
  onAddEvent: (ev: Omit<CalendarEvent, 'id'>) => void;
  onDeleteEvent: (id: string) => void;
  onReorderEvents: (events: CalendarEvent[]) => void;
  onRescheduleEvent: (id: string, newDate: string) => void;
  onAddAlarm: (alarm: Omit<AlarmItem, 'id'>) => void;
  onToggleAlarm: (id: string) => void;
  onUpdateAlarmRingtone: (id: string, ringtoneId: string) => void;
  onDeleteAlarm: (id: string) => void;
}

const WEEKDAYS = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];

export function CalendarScreen({
  events,
  alarms,
  ringtones,
  accentColor,
  onAddEvent,
  onDeleteEvent,
  onReorderEvents,
  onRescheduleEvent,
  onAddAlarm,
  onToggleAlarm,
  onUpdateAlarmRingtone,
  onDeleteAlarm,
}: CalendarScreenProps) {
  // December 2026 starts on Tuesday (index 2), 31 days
  const yearMonth = '2026-12';
  const firstDayOffset = 2;
  const daysInMonth = 31;

  const [selectedDay, setSelectedDay] = useState(28);
  const [newEventTitle, setNewEventTitle] = useState('');
  const [newEventTime, setNewEventTime] = useState('15:00');
  const [dragEventId, setDragEventId] = useState<string | null>(null);

  const [alarmTime, setAlarmTime] = useState('08:00');
  const [alarmLabel, setAlarmLabel] = useState('');
  const [alarmRingtoneId, setAlarmRingtoneId] = useState(ringtones[0]?.id ?? 'rt-1');

  const selectedDateKey = `${yearMonth}-${String(selectedDay).padStart(2, '0')}`;

  const eventsByDate = useMemo(() => {
    const map = new Map<string, CalendarEvent[]>();
    for (const ev of events) {
      const list = map.get(ev.date) ?? [];
      list.push(ev);
      map.set(ev.date, list);
    }
    return map;
  }, [events]);

  const handleAddEvent = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newEventTitle.trim()) return;
    onAddEvent({
      title: newEventTitle.trim(),
      date: selectedDateKey,
      time: newEventTime,
      color: accentColor,
    });
    setNewEventTitle('');
  };

  const handleAddAlarm = (e: React.FormEvent) => {
    e.preventDefault();
    onAddAlarm({
      time: alarmTime,
      label: alarmLabel.trim() || 'Alarm',
      enabled: true,
      ringtoneId: alarmRingtoneId || ringtones[0]?.id || 'rt-1',
      repeatDays: ['Daily'],
    });
    setAlarmLabel('');
  };

  const moveEventOrder = (index: number, direction: -1 | 1) => {
    const target = index + direction;
    if (target < 0 || target >= events.length) return;
    const copy = [...events];
    const [item] = copy.splice(index, 1);
    copy.splice(target, 0, item);
    onReorderEvents(copy);
  };

  const handleDropOnEvent = (targetId: string) => {
    if (!dragEventId || dragEventId === targetId) return;
    const fromIdx = events.findIndex((e) => e.id === dragEventId);
    const toIdx = events.findIndex((e) => e.id === targetId);
    if (fromIdx === -1 || toIdx === -1) return;
    const copy = [...events];
    const [moved] = copy.splice(fromIdx, 1);
    copy.splice(toIdx, 0, moved);
    onReorderEvents(copy);
    setDragEventId(null);
  };

  return (
    <div className="mx-auto min-h-screen w-full max-w-2xl px-5 pt-7 pb-28 sm:px-8">
      <div className="mb-6">
        <h1 className="font-display text-2xl font-bold tracking-tight text-neutral-900">
          December 2026
        </h1>
        <p className="mt-0.5 text-xs text-neutral-500">
          Tap a day to add events, or drag an event to reschedule it.
        </p>
      </div>

      {/* Monthly calendar grid */}
      <section aria-label="Monthly calendar" className="mb-6 rounded-2xl border border-neutral-200 bg-white/95 p-4">
        <div className="mb-2 grid grid-cols-7 text-center text-[11px] font-medium text-neutral-500">
          {WEEKDAYS.map((d) => (
            <div key={d} className="py-1">{d}</div>
          ))}
        </div>

        <div className="grid grid-cols-7 gap-1">
          {Array.from({ length: firstDayOffset }).map((_, i) => (
            <div key={`pad-${i}`} className="aspect-square" />
          ))}

          {Array.from({ length: daysInMonth }).map((_, idx) => {
            const dayNum = idx + 1;
            const key = `${yearMonth}-${String(dayNum).padStart(2, '0')}`;
            const dayEvents = eventsByDate.get(key) ?? [];
            const isSelected = selectedDay === dayNum;

            return (
              <button
                key={key}
                type="button"
                onClick={() => setSelectedDay(dayNum)}
                onDragOver={(e) => e.preventDefault()}
                onDrop={() => {
                  if (dragEventId) {
                    onRescheduleEvent(dragEventId, key);
                    setSelectedDay(dayNum);
                    setDragEventId(null);
                  }
                }}
                aria-label={`Dec ${dayNum}, ${dayEvents.length} events`}
                className={`relative flex aspect-square flex-col items-center justify-center rounded-xl text-sm tabular-nums transition-colors ${
                  isSelected
                    ? 'bg-neutral-900 font-semibold text-white'
                    : 'text-neutral-800 hover:bg-neutral-100'
                }`}
              >
                <span>{dayNum}</span>
                {dayEvents.length > 0 && (
                  <span
                    className="mt-0.5 h-1.5 w-1.5 rounded-full"
                    style={{ backgroundColor: isSelected ? '#FFFFFF' : dayEvents[0].color }}
                    aria-hidden="true"
                  />
                )}
              </button>
            );
          })}
        </div>

        {/* Add event row for selected date */}
        <form onSubmit={handleAddEvent} className="mt-4 flex flex-col gap-2 border-t border-neutral-100 pt-3 sm:flex-row">
          <input
            type="text"
            value={newEventTitle}
            onChange={(e) => setNewEventTitle(e.target.value)}
            placeholder={`Add event on Dec ${selectedDay}`}
            aria-label="New event title"
            className="min-w-0 flex-1 rounded-xl border border-neutral-200 bg-neutral-50 px-3 py-2 text-sm focus:border-neutral-900 focus:outline-none"
          />
          <input
            type="time"
            value={newEventTime}
            onChange={(e) => setNewEventTime(e.target.value)}
            aria-label="New event time"
            className="rounded-xl border border-neutral-200 bg-neutral-50 px-3 py-2 text-sm tabular-nums focus:border-neutral-900 focus:outline-none"
          />
          <button
            type="submit"
            className="inline-flex items-center justify-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl bg-neutral-900 px-4 py-2 text-xs font-medium text-white hover:bg-neutral-800"
          >
            <Plus className="h-4 w-4" />
            Add
          </button>
        </form>
      </section>

      {/* Drag-to-reschedule events list */}
      <section aria-label="Upcoming events" className="mb-8">
        <h2 className="mb-3 font-display text-sm font-semibold text-neutral-900">
          Events (drag to reorder or drop on a date)
        </h2>

        <ul className="space-y-2">
          {events.map((ev, index) => (
            <li
              key={ev.id}
              draggable
              onDragStart={() => setDragEventId(ev.id)}
              onDragOver={(e) => e.preventDefault()}
              onDrop={() => handleDropOnEvent(ev.id)}
              onDragEnd={() => setDragEventId(null)}
              className={`flex items-center justify-between gap-3 rounded-2xl border bg-white/95 px-3.5 py-3 transition-shadow ${
                dragEventId === ev.id ? 'border-neutral-900 shadow-lg opacity-80' : 'border-neutral-200'
              }`}
            >
              <div className="flex items-center gap-2.5 min-w-0">
                <GripVertical className="h-4 w-4 shrink-0 cursor-grab text-neutral-400" aria-hidden="true" />
                <span
                  className="h-2.5 w-2.5 shrink-0 rounded-full"
                  style={{ backgroundColor: ev.color }}
                  aria-hidden="true"
                />
                <div className="min-w-0">
                  <div className="truncate text-sm font-medium text-neutral-900">{ev.title}</div>
                  <div className="tabular-nums text-xs text-neutral-500">
                    {ev.date} · {ev.time}
                  </div>
                </div>
              </div>

              <div className="flex items-center gap-1 shrink-0">
                <button
                  type="button"
                  onClick={() => moveEventOrder(index, -1)}
                  disabled={index === 0}
                  aria-label={`Move ${ev.title} up`}
                  className="flex h-8 w-8 items-center justify-center rounded-lg text-neutral-500 hover:bg-neutral-100 disabled:opacity-30"
                >
                  <ChevronUp className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  onClick={() => moveEventOrder(index, 1)}
                  disabled={index === events.length - 1}
                  aria-label={`Move ${ev.title} down`}
                  className="flex h-8 w-8 items-center justify-center rounded-lg text-neutral-500 hover:bg-neutral-100 disabled:opacity-30"
                >
                  <ChevronDown className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  onClick={() => onDeleteEvent(ev.id)}
                  aria-label={`Delete ${ev.title}`}
                  className="flex h-8 w-8 items-center justify-center rounded-lg text-neutral-500 hover:bg-red-50 hover:text-red-600"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            </li>
          ))}
        </ul>
      </section>

      {/* Alarms section */}
      <section aria-label="Alarms">
        <div className="mb-3 flex items-center gap-2">
          <AlarmClock className="h-4.5 w-4.5 text-neutral-800" />
          <h2 className="font-display text-sm font-semibold text-neutral-900">
            Alarms
          </h2>
        </div>

        <form onSubmit={handleAddAlarm} className="mb-3 grid grid-cols-1 gap-2 rounded-2xl border border-neutral-200 bg-white/95 p-3.5 sm:grid-cols-4">
          <input
            type="time"
            value={alarmTime}
            onChange={(e) => setAlarmTime(e.target.value)}
            aria-label="Alarm time"
            className="rounded-xl border border-neutral-200 bg-neutral-50 px-3 py-2 text-sm tabular-nums focus:border-neutral-900 focus:outline-none"
          />
          <input
            type="text"
            value={alarmLabel}
            onChange={(e) => setAlarmLabel(e.target.value)}
            placeholder="Label"
            aria-label="Alarm label"
            className="rounded-xl border border-neutral-200 bg-neutral-50 px-3 py-2 text-sm focus:border-neutral-900 focus:outline-none"
          />
          <select
            value={alarmRingtoneId}
            onChange={(e) => setAlarmRingtoneId(e.target.value)}
            aria-label="Alarm ringtone"
            className="rounded-xl border border-neutral-200 bg-neutral-50 px-3 py-2 text-sm focus:border-neutral-900 focus:outline-none"
          >
            {ringtones.map((rt) => (
              <option key={rt.id} value={rt.id}>{rt.name}</option>
            ))}
          </select>
          <button
            type="submit"
            className="rounded-xl bg-neutral-900 px-4 py-2 text-xs font-medium text-white hover:bg-neutral-800"
          >
            Set alarm
          </button>
        </form>

        <ul className="divide-y divide-neutral-100 rounded-2xl border border-neutral-200 bg-white/95">
          {alarms.map((alarm) => (
            <li key={alarm.id} className="flex flex-wrap items-center justify-between gap-3 px-4 py-3.5">
              <div>
                <div className="tabular-nums font-display text-xl font-bold text-neutral-900">
                  {alarm.time}
                </div>
                <div className="text-xs text-neutral-500">
                  {alarm.label} · {alarm.repeatDays.join(', ')}
                </div>
              </div>

              <div className="flex items-center gap-2">
                <select
                  value={alarm.ringtoneId}
                  onChange={(e) => {
                    onUpdateAlarmRingtone(alarm.id, e.target.value);
                    synthEngine.playPreviewChime();
                  }}
                  aria-label={`Ringtone for ${alarm.label}`}
                  className="rounded-lg border border-neutral-200 bg-neutral-50 px-2.5 py-1.5 text-xs text-neutral-700"
                >
                  {ringtones.map((rt) => (
                    <option key={rt.id} value={rt.id}>{rt.name}</option>
                  ))}
                </select>

                <button
                  type="button"
                  role="switch"
                  aria-checked={alarm.enabled}
                  aria-label={`Toggle alarm ${alarm.label}`}
                  onClick={() => onToggleAlarm(alarm.id)}
                  className={`relative h-7 w-12 rounded-full transition-colors ${
                    alarm.enabled ? 'bg-neutral-900' : 'bg-neutral-200'
                  }`}
                >
                  <span
                    className={`block h-5 w-5 rounded-full bg-white shadow transition-transform ${
                      alarm.enabled ? 'translate-x-6' : 'translate-x-1'
                    }`}
                  />
                </button>

                <button
                  type="button"
                  onClick={() => onDeleteAlarm(alarm.id)}
                  aria-label={`Delete alarm ${alarm.label}`}
                  className="flex h-8 w-8 items-center justify-center rounded-lg text-neutral-400 hover:bg-red-50 hover:text-red-600"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            </li>
          ))}
        </ul>
      </section>
    </div>
  );
}
