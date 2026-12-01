import React, { useState } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  ShieldCheck,
  Sparkles,
  FilePlus2,
  CreditCard,
  Search,
  User,
  LogOut,
  Umbrella,
  HeartHandshake,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { getInitials } from '../utils/formatters';

export default function AppLayout({ children }) {
  const { customer, logout } = useAuth();
  const navigate = useNavigate();
  const [quickQuery, setQuickQuery] = useState('');

  const handleQuickSearch = (e) => {
    e.preventDefault();
    const trimmed = quickQuery.trim();
    if (!trimmed) return;
    if (trimmed.toUpperCase().startsWith('HDK-') || trimmed.toUpperCase().startsWith('HDP-')) {
      navigate(`/search?policyNumber=${encodeURIComponent(trimmed)}`);
    } else {
      navigate(`/search?customerName=${encodeURIComponent(trimmed)}`);
    }
    setQuickQuery('');
  };

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div>
          <div className="sidebar-brand">
            <div
              style={{
                width: 38,
                height: 38,
                borderRadius: 11,
                background: 'rgba(255,255,255,0.16)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                flexShrink: 0,
              }}
            >
              <HeartHandshake size={22} color="#fff" />
            </div>
            <div>
              <div className="brand-title">HealthDekho</div>
              <span className="brand-sub">Secure Today, Healthier Tomorrow</span>
            </div>
          </div>

          <nav className="sidebar-nav">
            <NavLink to="/dashboard" className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}>
              <LayoutDashboard size={18} />
              <span>Dashboard</span>
            </NavLink>
            <NavLink to="/products" className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}>
              <ShieldCheck size={18} />
              <span>Available Products</span>
            </NavLink>
            <NavLink to="/recommendations" className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}>
              <Sparkles size={18} />
              <span>AI Recommendations</span>
            </NavLink>
            <NavLink to="/policies/register" className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}>
              <FilePlus2 size={18} />
              <span>Register Policy</span>
            </NavLink>
            <NavLink to="/payments" className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}>
              <CreditCard size={18} />
              <span>Premium Payments</span>
            </NavLink>
            <NavLink to="/search" className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}>
              <Search size={18} />
              <span>Policy Search</span>
            </NavLink>
            <NavLink to="/profile" className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}>
              <User size={18} />
              <span>My Profile</span>
            </NavLink>
          </nav>
        </div>

        <div>
          <div className="sidebar-promo">
            <Umbrella size={24} color="#ddd6fe" style={{ margin: '0 auto' }} />
            <h4>Protect What Matters</h4>
            <p>Simple. Secure. Smarter coverage with HealthDekho.</p>
          </div>
          <button
            type="button"
            onClick={handleLogout}
            className="nav-item"
            style={{ marginTop: 12, color: '#fecaca' }}
          >
            <LogOut size={18} />
            <span>Sign Out</span>
          </button>
        </div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <form className="topbar-search" onSubmit={handleQuickSearch}>
            <Search size={16} color="#64748b" />
            <input
              type="text"
              placeholder="Search policy identifier (e.g. HDK-2026-1001) or name..."
              value={quickQuery}
              onChange={(e) => setQuickQuery(e.target.value)}
            />
          </form>

          <div className="topbar-user">
            <div className="avatar-circle">{getInitials(customer?.customerName)}</div>
            <div className="user-meta">
              <span className="user-name">{customer?.customerName || 'Customer'}</span>
              <span className="user-role">
                Customer {customer?.customerId ? `• #${customer.customerId}` : ''}
              </span>
            </div>
          </div>
        </header>

        <main className="page-content">{children}</main>
      </div>
    </div>
  );
}
