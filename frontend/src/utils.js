export function formatPay(job) {
  if (!job?.payAmount) return '—';
  const amount = Number(job.payAmount);
  const value = amount % 1 === 0 ? amount.toLocaleString('en-IN') : amount.toFixed(2);
  const suffix = {
    HOURLY: '/hr',
    DAILY: '/day',
    WEEKLY: '/week',
    MONTHLY: '/mo',
    FIXED: ' total',
  }[job.payType] || '';
  return `₹${value}${suffix}`;
}

export function formatShift(shift) {
  return {
    MORNING: 'Morning',
    AFTERNOON: 'Afternoon',
    EVENING: 'Evening',
    NIGHT: 'Night',
    FLEXIBLE: 'Flexible',
  }[shift] || shift || 'Flexible';
}

export function timeAgo(iso) {
  if (!iso) return '';
  const then = new Date(iso).getTime();
  const diff = Math.max(0, Date.now() - then);
  const mins = Math.floor(diff / 60000);
  if (mins < 1) return 'just now';
  if (mins < 60) return `${mins} min ago`;
  const hours = Math.floor(mins / 60);
  if (hours < 24) return `${hours} hr ago`;
  const days = Math.floor(hours / 24);
  if (days < 30) return `${days} day${days > 1 ? 's' : ''} ago`;
  const months = Math.floor(days / 30);
  return `${months} mo ago`;
}

export function formatBytes(bytes) {
  const value = Number(bytes);
  if (!Number.isFinite(value) || value < 0) return '';
  if (value < 1024) return `${value} B`;
  if (value < 1024 * 1024) return `${Math.round(value / 1024)} KB`;
  return `${(value / (1024 * 1024)).toFixed(1)} MB`;
}

/** Save a Blob returned by an authenticated API call as a file download. */
export function saveBlob(blob, filename) {
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename || 'download';
  document.body.appendChild(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export function initials(name) {
  if (!name) return '?';
  return name
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((w) => w[0].toUpperCase())
    .join('');
}

export const CATEGORY_ICONS = {
  Delivery: '🛵',
  Tutoring: '📚',
  Retail: '🛍️',
  'Food & Beverage': '☕',
  'Office & Admin': '🗂️',
  Events: '🎪',
  Warehouse: '📦',
  'Tech & Freelance': '💻',
  Hospitality: '🏨',
  Cleaning: '🧹',
};

export function categoryIcon(category) {
  return CATEGORY_ICONS[category] || '💼';
}
