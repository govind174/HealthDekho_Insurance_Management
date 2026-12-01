import React from 'react';
import { User } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { formatDate } from '../utils/formatters';
import StatusBadge from '../components/StatusBadge';

export default function ProfilePage() {
  const { customer } = useAuth();

  if (!customer) return null;

  return (
    <div>
      <div className="page-header">
        <div>
          <div className="breadcrumb">Home &gt; My Profile</div>
          <h1 className="page-title">Customer Profile</h1>
          <p className="page-subtitle">Authenticated account information stored in HealthDekho.</p>
        </div>
      </div>

      <div className="card" style={{ maxWidth: 680 }}>
        <div className="card-header">
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <User size={20} color="#6d28d9" />
            <h3 className="card-title">{customer.customerName}</h3>
          </div>
          <StatusBadge status={customer.status} />
        </div>

        <div className="product-meta-grid">
          <div>
            <span className="label">Customer ID</span>
            <strong>#{customer.customerId}</strong>
          </div>
          <div>
            <span className="label">Email Address</span>
            <strong>{customer.email}</strong>
          </div>
          <div>
            <span className="label">Date of Birth</span>
            <strong>{formatDate(customer.dateOfBirth)} ({customer.age} years)</strong>
          </div>
          <div>
            <span className="label">Phone Number</span>
            <strong>{customer.phoneNumber}</strong>
          </div>
          <div style={{ gridColumn: '1 / -1' }}>
            <span className="label">Address</span>
            <strong>{customer.address || '—'}</strong>
          </div>
        </div>
      </div>
    </div>
  );
}
