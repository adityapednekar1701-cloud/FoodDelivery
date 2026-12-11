export const money = (n) => `₹${Number(n).toFixed(2)}`;
// Backend sends LocalDateTime like 2026-12-05T10:15:30.123456 (no zone, 6 fraction digits): trim to ms for all browsers
export const dateTime = (d) => {
  if (!d) return "";
  const dt = new Date(String(d).replace(/(\.\d{3})\d+/, "$1"));
  return Number.isNaN(dt.getTime()) ? String(d) : dt.toLocaleString();
};
export const label = (s) => String(s ?? "").replaceAll("_", " ").toLowerCase();
export const newKey = () => crypto.randomUUID();
