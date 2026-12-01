import React from 'react';

const STATUS_STYLE = {
  ACTIVE: 'badge-success',
  PAID: 'badge-success',
  PARTIALLY_PAID: 'badge-info',
  PENDING: 'badge-warning',
  OVERDUE: 'badge-danger',
  LAPSED: 'badge-danger',
  MATURED: 'badge-purple',
};

export default function StatusBadge({ status }) {
  const normalized = status || 'PENDING';
  const cls = STATUS_STYLE[normalized] || 'badge-purple';
  const label = normalized.replace(/_/g, ' ');
  return <span className={`badge ${cls}`}>{label}</span>;
}
