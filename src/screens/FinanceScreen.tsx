import { useMemo, useState } from 'react';
import { ArrowLeft, MessageSquareText, Pencil, Plus, Trash2, X } from 'lucide-react';
import type { FinanceTransaction, TransactionType } from '../types';
import { computeMonthlyTotals, formatCurrency, parseBankSms } from '../utils/qanLogic';

interface FinanceScreenProps {
  transactions: FinanceTransaction[];
  smsTrackingEnabled: boolean;
  initialFilter?: 'all' | 'received' | 'spent';
  onBack: () => void;
  onToggleSmsTracking: (enabled: boolean) => void;
  onAddTransaction: (tx: Omit<FinanceTransaction, 'id'>) => void;
  onUpdateTransaction: (tx: FinanceTransaction) => void;
  onDeleteTransaction: (id: string) => void;
}

const CURRENT_MONTH = '2026-12';

export function FinanceScreen({
  transactions,
  smsTrackingEnabled,
  initialFilter = 'all',
  onBack,
  onToggleSmsTracking,
  onAddTransaction,
  onUpdateTransaction,
  onDeleteTransaction,
}: FinanceScreenProps) {
  const [filter, setFilter] = useState<'all' | 'received' | 'spent'>(initialFilter);
  const [editing, setEditing] = useState<FinanceTransaction | null>(null);
  const [showForm, setShowForm] = useState(false);

  const [type, setType] = useState<TransactionType>('spent');
  const [title, setTitle] = useState('');
  const [amount, setAmount] = useState('');
  const [category, setCategory] = useState('Food');
  const [date, setDate] = useState('2026-12-28');
  const [formError, setFormError] = useState('');

  const [smsText, setSmsText] = useState('');
  const [smsFeedback, setSmsFeedback] = useState('');

  const totals = useMemo(() => computeMonthlyTotals(transactions, CURRENT_MONTH), [transactions]);

  const filtered = useMemo(() => {
    return transactions
      .filter((tx) => tx.date.startsWith(CURRENT_MONTH))
      .filter((tx) => (filter === 'all' ? true : tx.type === filter))
      .sort((a, b) => b.date.localeCompare(a.date));
  }, [transactions, filter]);

  const openNewForm = (defaultType: TransactionType = 'spent') => {
    setEditing(null);
    setType(defaultType);
    setTitle('');
    setAmount('');
    setCategory(defaultType === 'received' ? 'Income' : 'Food');
    setDate('2026-12-28');
    setFormError('');
    setShowForm(true);
  };

  const openEditForm = (tx: FinanceTransaction) => {
    setEditing(tx);
    setType(tx.type);
    setTitle(tx.title);
    setAmount(String(tx.amount));
    setCategory(tx.category);
    setDate(tx.date);
    setFormError('');
    setShowForm(true);
  };

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    const parsedAmount = Number.parseFloat(amount);
    if (!title.trim()) {
      setFormError('Enter a description.');
      return;
    }
    if (!Number.isFinite(parsedAmount) || parsedAmount <= 0) {
      setFormError('Enter an amount greater than 0.');
      return;
    }

    if (editing) {
      onUpdateTransaction({
        ...editing,
        type,
        title: title.trim(),
        amount: parsedAmount,
        category: category.trim() || 'General',
        date,
      });
    } else {
      onAddTransaction({
        type,
        title: title.trim(),
        amount: parsedAmount,
        category: category.trim() || 'General',
        date,
        source: 'manual',
      });
    }
    setShowForm(false);
    setEditing(null);
  };

  const handleParseSms = () => {
    const existingKeys = new Set(transactions.map((t) => t.dedupeKey).filter(Boolean) as string[]);
    const parsed = parseBankSms(smsText, 'BANK', '2026-12-28', existingKeys);
    if (!parsed) {
      setSmsFeedback('Ignored: OTP, promotion, duplicate, or invalid amount.');
      return;
    }
    onAddTransaction({
      type: parsed.type,
      amount: parsed.amount,
      title: parsed.title,
      category: parsed.category,
      date: parsed.date,
      source: 'sms',
      dedupeKey: parsed.dedupeKey,
    });
    setSmsText('');
    setSmsFeedback(`Added ${parsed.type === 'received' ? 'credit' : 'debit'} of ${formatCurrency(parsed.amount)}.`);
  };

  return (
    <div className="mx-auto min-h-screen w-full max-w-2xl px-5 pt-7 pb-28 sm:px-8">
      <div className="mb-6 flex items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <button
            type="button"
            onClick={onBack}
            aria-label="Back to Home"
            className="flex h-10 w-10 items-center justify-center rounded-full border border-neutral-200 bg-white text-neutral-800 hover:bg-neutral-50"
          >
            <ArrowLeft className="h-4.5 w-4.5" />
          </button>
          <div>
            <h1 className="font-display text-2xl font-bold tracking-tight text-neutral-900">
              December Ledger
            </h1>
            <p className="tabular-nums text-xs text-neutral-500">
              Net {formatCurrency(totals.net)} · {totals.count} entries
            </p>
          </div>
        </div>

        <button
          type="button"
          onClick={() => openNewForm(filter === 'received' ? 'received' : 'spent')}
          data-testid="add-tx-btn"
          className="inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl bg-neutral-900 px-3.5 py-2.5 text-xs font-medium text-white hover:bg-neutral-800"
        >
          <Plus className="h-4 w-4" />
          Add
        </button>
      </div>

      {/* Totals strip */}
      <div className="mb-5 grid grid-cols-2 gap-3">
        <div className="rounded-2xl border border-neutral-200 bg-neutral-50/90 p-4">
          <div className="text-xs text-neutral-500">Money Received</div>
          <div className="mt-1 tabular-nums font-display text-xl font-bold text-emerald-700">
            {formatCurrency(totals.received)}
          </div>
        </div>
        <div className="rounded-2xl border border-neutral-200 bg-neutral-50/90 p-4">
          <div className="text-xs text-neutral-500">Money Spent</div>
          <div className="mt-1 tabular-nums font-display text-xl font-bold text-red-600">
            {formatCurrency(totals.spent)}
          </div>
        </div>
      </div>

      {/* Optional local SMS tracking toggle */}
      <div className="mb-5 rounded-2xl border border-neutral-200 bg-white/95 p-4">
        <div className="flex items-center justify-between gap-4">
          <div className="flex items-start gap-3">
            <MessageSquareText className="mt-0.5 h-5 w-5 shrink-0 text-neutral-600" />
            <div>
              <p className="text-sm font-semibold text-neutral-900">
                Automatic SMS tracking
              </p>
              <p className="text-xs text-neutral-500">
                Parses bank and UPI SMS on-device while skipping OTPs, promos, and duplicates.
              </p>
            </div>
          </div>
          <button
            type="button"
            role="switch"
            aria-checked={smsTrackingEnabled}
            aria-label="Toggle automatic SMS tracking"
            onClick={() => onToggleSmsTracking(!smsTrackingEnabled)}
            className={`relative h-7 w-12 shrink-0 rounded-full transition-colors ${
              smsTrackingEnabled ? 'bg-neutral-900' : 'bg-neutral-200'
            }`}
          >
            <span
              className={`block h-5 w-5 rounded-full bg-white shadow transition-transform ${
                smsTrackingEnabled ? 'translate-x-6' : 'translate-x-1'
              }`}
            />
          </button>
        </div>

        {smsTrackingEnabled && (
          <div className="mt-4 border-t border-neutral-100 pt-3">
            <label htmlFor="sms-parser-input" className="block text-xs font-medium text-neutral-600">
              Test local SMS parser
            </label>
            <div className="mt-1.5 flex gap-2">
              <input
                id="sms-parser-input"
                type="text"
                value={smsText}
                onChange={(e) => setSmsText(e.target.value)}
                placeholder="e.g. Rs. 450 debited to Blue Tokai via UPI"
                className="min-w-0 flex-1 rounded-xl border border-neutral-200 bg-neutral-50 px-3 py-2 text-xs text-neutral-900 placeholder:text-neutral-400 focus:border-neutral-900 focus:outline-none"
              />
              <button
                type="button"
                onClick={handleParseSms}
                className="whitespace-nowrap shrink-0 rounded-xl bg-neutral-900 px-3.5 py-2 text-xs font-medium text-white hover:bg-neutral-800"
              >
                Parse
              </button>
            </div>
            {smsFeedback && (
              <p className="mt-2 text-xs text-neutral-600">{smsFeedback}</p>
            )}
          </div>
        )}
      </div>

      {/* Filter tabs */}
      <div className="mb-4 flex items-center gap-1 rounded-xl bg-neutral-100 p-1">
        {(['all', 'received', 'spent'] as const).map((tab) => (
          <button
            key={tab}
            type="button"
            onClick={() => setFilter(tab)}
            className={`flex-1 rounded-lg py-2 text-xs font-medium capitalize transition-colors ${
              filter === tab
                ? 'bg-white text-neutral-900 shadow-sm'
                : 'text-neutral-600 hover:text-neutral-900'
            }`}
          >
            {tab}
          </button>
        ))}
      </div>

      {/* Manual Add/Edit inline card */}
      {showForm && (
        <form
          onSubmit={handleSave}
          className="mb-5 rounded-2xl border border-neutral-300 bg-white p-4 shadow-sm"
        >
          <div className="mb-3 flex items-center justify-between">
            <h2 className="font-display text-sm font-semibold text-neutral-900">
              {editing ? 'Edit transaction' : 'New transaction'}
            </h2>
            <button
              type="button"
              onClick={() => setShowForm(false)}
              aria-label="Close form"
              className="rounded-lg p-1 text-neutral-500 hover:bg-neutral-100"
            >
              <X className="h-4 w-4" />
            </button>
          </div>

          <div className="mb-3 grid grid-cols-2 gap-2">
            <button
              type="button"
              onClick={() => setType('received')}
              className={`rounded-xl border py-2 text-xs font-medium ${
                type === 'received'
                  ? 'border-emerald-600 bg-emerald-50 text-emerald-700'
                  : 'border-neutral-200 text-neutral-600'
              }`}
            >
              Money Received
            </button>
            <button
              type="button"
              onClick={() => setType('spent')}
              className={`rounded-xl border py-2 text-xs font-medium ${
                type === 'spent'
                  ? 'border-red-500 bg-red-50 text-red-600'
                  : 'border-neutral-200 text-neutral-600'
              }`}
            >
              Money Spent
            </button>
          </div>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label htmlFor="tx-title" className="text-xs text-neutral-600">Title</label>
              <input
                id="tx-title"
                type="text"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                placeholder="Coffee, Salary..."
                className="mt-1 w-full rounded-xl border border-neutral-200 px-3 py-2 text-sm focus:border-neutral-900 focus:outline-none"
              />
            </div>
            <div>
              <label htmlFor="tx-amount" className="text-xs text-neutral-600">Amount (INR)</label>
              <input
                id="tx-amount"
                type="number"
                step="0.01"
                value={amount}
                onChange={(e) => setAmount(e.target.value)}
                placeholder="0"
                className="mt-1 w-full rounded-xl border border-neutral-200 px-3 py-2 text-sm tabular-nums focus:border-neutral-900 focus:outline-none"
              />
            </div>
            <div>
              <label htmlFor="tx-category" className="text-xs text-neutral-600">Category</label>
              <input
                id="tx-category"
                type="text"
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                className="mt-1 w-full rounded-xl border border-neutral-200 px-3 py-2 text-sm focus:border-neutral-900 focus:outline-none"
              />
            </div>
            <div>
              <label htmlFor="tx-date" className="text-xs text-neutral-600">Date</label>
              <input
                id="tx-date"
                type="date"
                value={date}
                onChange={(e) => setDate(e.target.value)}
                className="mt-1 w-full rounded-xl border border-neutral-200 px-3 py-2 text-sm tabular-nums focus:border-neutral-900 focus:outline-none"
              />
            </div>
          </div>

          {formError && <p className="mt-2 text-xs text-red-600">{formError}</p>}

          <div className="mt-4 flex justify-end gap-2">
            <button
              type="button"
              onClick={() => setShowForm(false)}
              className="rounded-xl px-4 py-2 text-xs font-medium text-neutral-600 hover:bg-neutral-100"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="rounded-xl bg-neutral-900 px-4 py-2 text-xs font-medium text-white hover:bg-neutral-800"
            >
              Save
            </button>
          </div>
        </form>
      )}

      {/* Transaction list */}
      {filtered.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-neutral-300 bg-white/80 p-8 text-center text-sm text-neutral-500">
          No matching transactions this month.
        </div>
      ) : (
        <ul className="divide-y divide-neutral-100 rounded-2xl border border-neutral-200 bg-white/95">
          {filtered.map((tx) => (
            <li key={tx.id} className="flex items-center justify-between gap-3 px-4 py-3.5">
              <div className="min-w-0">
                <div className="truncate text-sm font-medium text-neutral-900">{tx.title}</div>
                <div className="tabular-nums text-xs text-neutral-500">
                  {tx.category} · {tx.date} {tx.source === 'sms' ? '· SMS' : ''}
                </div>
              </div>

              <div className="flex items-center gap-2 shrink-0">
                <span
                  className={`tabular-nums text-sm font-semibold ${
                    tx.type === 'received' ? 'text-emerald-700' : 'text-neutral-900'
                  }`}
                >
                  {tx.type === 'received' ? '+' : '-'}
                  {formatCurrency(tx.amount)}
                </span>
                <button
                  type="button"
                  onClick={() => openEditForm(tx)}
                  aria-label={`Edit ${tx.title}`}
                  className="flex h-8 w-8 items-center justify-center rounded-lg text-neutral-500 hover:bg-neutral-100 hover:text-neutral-900"
                >
                  <Pencil className="h-3.5 w-3.5" />
                </button>
                <button
                  type="button"
                  onClick={() => onDeleteTransaction(tx.id)}
                  aria-label={`Delete ${tx.title}`}
                  className="flex h-8 w-8 items-center justify-center rounded-lg text-neutral-500 hover:bg-red-50 hover:text-red-600"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
