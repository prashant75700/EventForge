export function formatEventDate(isoDate) {
  if (!isoDate) return 'TBA';
  const date = new Date(isoDate);
  if (Number.isNaN(date.getTime())) return isoDate;
  return date.toLocaleString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function formatCurrency(amount) {
  const num = Number(amount ?? 0);
  if (Number.isNaN(num)) return '₹0';
  return `₹${num.toLocaleString('en-IN', {
    minimumFractionDigits: num % 1 === 0 ? 0 : 2,
    maximumFractionDigits: 2,
  })}`;
}

export function isSellingFast(availableSeats, totalSeats) {
  if (!totalSeats || totalSeats <= 0) return false;
  if (availableSeats <= 0) return false;
  return availableSeats / totalSeats < 0.25;
}
