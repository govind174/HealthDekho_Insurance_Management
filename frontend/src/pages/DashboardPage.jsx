import React, { useEffect, useState, useCallback } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  FileCheck2,
  Shield,
  CalendarClock,
  Wallet,
  ArrowRight,
  Sparkles,
  CreditCard,
  ShieldCheck,
  AlertCircle,
} from 'lucide-react';
import apiClient, { extractApiError } from '../api/client';
import { formatCurrency, formatDate, formatFrequency } from '../utils/formatters';
import StatusBadge from '../components/StatusBadge';

export default function DashboardPage() {
  const navigate = useNavigate();
  const [dashboard, setDashboard] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadDashboard = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await apiClient.get('/dashboard');
      setDashboard(res.data);
    } catch (err) {
      setError(extractApiError(err, 'Unable to load your dashboard right now.').message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadDashboard();
  }, [loadDashboard]);

  if (loading) {
    return (
      <div className="loading-box card">
        <div className="spinner" />
        <p style={{ marginTop: 12 }}>Loading your insurance dashboard...</p>
      </div>
    );
  }

  if (error) {
    return (
      <div className="card">
        <div className="alert alert-error">
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <AlertCircle size={18} />
            <span>{error}</span>
          </div>
          <button type="button" className="btn btn-outline btn-sm" onClick={loadDashboard}>
            Retry
          </button>
        </div>
      </div>
    );
  }

  const policies = dashboard?.policies || [];

  return (
    <div>
      <div className="welcome-banner">
        <div>
          <span style={{ fontSize: '0.82rem', opacity: 0.9 }}>Welcome back,</span>
          <h2>{dashboard?.customer?.customerName || 'Customer'}</h2>
          <p>Manage your insurance policies, track premium payments, and discover plans tailored for your life.</p>
        </div>
        <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
          <Link to="/products" className="btn" style={{ background: '#ffffff', color: '#4c1d95' }}>
            Explore Plans
            <ArrowRight size={15} />
          </Link>
        </div>
      </div>

      <div className="kpi-grid">
        <div className="kpi-card">
          <div className="kpi-icon">
            <FileCheck2 size={22} />
          </div>
          <div>
            <div className="kpi-label">Total Policies</div>
            <div className="kpi-value">{dashboard?.totalPolicies ?? 0}</div>
            <div className="kpi-sub">Registered plans</div>
          </div>
        </div>

        <div className="kpi-card">
          <div className="kpi-icon">
            <Shield size={22} />
          </div>
          <div>
            <div className="kpi-label">Total Coverage</div>
            <div className="kpi-value">{formatCurrency(dashboard?.totalCoverage)}</div>
            <div className="kpi-sub">Across active policies</div>
          </div>
        </div>

        <div className="kpi-card">
          <div className="kpi-icon">
            <CalendarClock size={22} />
          </div>
          <div>
            <div className="kpi-label">Next Premium Due</div>
            <div className="kpi-value" style={{ fontSize: '1.08rem' }}>
              {dashboard?.nextPremiumDueDate ? formatDate(dashboard.nextPremiumDueDate) : 'All Paid'}
            </div>
            <div className="kpi-sub">{dashboard?.nextPremiumDuePolicyName || 'No pending dues'}</div>
          </div>
        </div>

        <div className="kpi-card">
          <div className="kpi-icon">
            <Wallet size={22} />
          </div>
          <div>
            <div className="kpi-label">Total Premium Paid</div>
            <div className="kpi-value">{formatCurrency(dashboard?.totalPremiumPaid)}</div>
            <div className="kpi-sub">Till date</div>
          </div>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h3 className="card-title">My Registered Policies</h3>
            <p className="card-subtitle">View and manage all insurance policies registered under your account</p>
          </div>
          <Link to="/search" className="btn btn-outline btn-sm">
            Search Policies <ArrowRight size={14} />
          </Link>
        </div>

        {policies.length === 0 ? (
          <div className="empty-state">
            <ShieldCheck size={36} color="#6d28d9" style={{ margin: '0 auto' }} />
            <h3>No registered insurance policies found</h3>
            <p>You have not registered any insurance policy yet. Explore available plans or get AI recommendations.</p>
            <div style={{ display: 'flex', gap: 10, justifyContent: 'center', flexWrap: 'wrap' }}>
              <Link to="/products" className="btn btn-primary">
                Explore Available Products <ArrowRight size={15} />
              </Link>
              <Link to="/recommendations" className="btn btn-outline">
                Get AI Recommendations
              </Link>
            </div>
          </div>
        ) : (
          <div className="table-wrapper">
            <table>
              <thead>
                <tr>
                  <th>Policy Identifier</th>
                  <th>Policy Name</th>
                  <th>Policy Type</th>
                  <th>Policy Term</th>
                  <th>Policy Start Date</th>
                  <th>Policy Maturity Date</th>
                  <th>Premium Frequency</th>
                  <th>Premium Amount</th>
                  <th>Sum Insured</th>
                  <th>Policy Status</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {policies.map((p) => (
                  <tr key={p.policyId}>
                    <td style={{ fontWeight: 700, color: '#4c1d95', whiteSpace: 'nowrap' }}>{p.policyNumber}</td>
                    <td style={{ fontWeight: 600 }}>{p.policyName}</td>
                    <td>
                      <span className="badge badge-purple">{p.policyType}</span>
                    </td>
                    <td>{p.policyTermYears} {p.policyTermYears === 1 ? 'Year' : 'Years'}</td>
                    <td style={{ whiteSpace: 'nowrap' }}>{formatDate(p.policyStartDate)}</td>
                    <td style={{ whiteSpace: 'nowrap' }}>{formatDate(p.policyMaturityDate)}</td>
                    <td>{formatFrequency(p.premiumFrequency)}</td>
                    <td style={{ fontWeight: 600 }}>{formatCurrency(p.premiumAmount)}</td>
                    <td style={{ fontWeight: 600 }}>{formatCurrency(p.sumInsured)}</td>
                    <td>
                      <StatusBadge status={p.policyStatus} />
                    </td>
                    <td>
                      <button
                        type="button"
                        className="btn btn-outline btn-sm"
                        onClick={() => navigate(`/payments?policyNumber=${encodeURIComponent(p.policyNumber)}`)}
                      >
                        Manage / Pay
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <div className="quick-actions-grid">
        <div className="quick-action-card">
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: '#6d28d9', fontWeight: 700 }}>
              <ShieldCheck size={19} />
              <span>Explore Available Insurance Products</span>
            </div>
            <p style={{ fontSize: '0.82rem', color: '#64748b', marginTop: 6 }}>
              Browse active plans you have not registered for yet and start coverage in minutes.
            </p>
          </div>
          <Link to="/products" className="btn btn-outline btn-sm" style={{ alignSelf: 'flex-start' }}>
            View Products <ArrowRight size={14} />
          </Link>
        </div>

        <div className="quick-action-card">
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: '#6d28d9', fontWeight: 700 }}>
              <Sparkles size={19} />
              <span>Get AI Recommendations</span>
            </div>
            <p style={{ fontSize: '0.82rem', color: '#64748b', marginTop: 6 }}>
              Receive personalized, explainable insurance plan recommendations powered by Spring AI & AWS Bedrock.
            </p>
          </div>
          <Link to="/recommendations" className="btn btn-outline btn-sm" style={{ alignSelf: 'flex-start' }}>
            Get Recommendations <ArrowRight size={14} />
          </Link>
        </div>

        <div className="quick-action-card">
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: '#6d28d9', fontWeight: 700 }}>
              <CreditCard size={19} />
              <span>Make a Premium Payment</span>
            </div>
            <p style={{ fontSize: '0.82rem', color: '#64748b', marginTop: 6 }}>
              Pay pending or overdue installments, support partial payments, and view transaction receipts.
            </p>
          </div>
          <Link to="/payments" className="btn btn-outline btn-sm" style={{ alignSelf: 'flex-start' }}>
            Pay Now <ArrowRight size={14} />
          </Link>
        </div>
      </div>
    </div>
  );
}
