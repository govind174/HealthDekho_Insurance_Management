import React, { useEffect, useState, useCallback } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import {
  CheckCircle2,
  AlertCircle,
  ShieldCheck,
  Calculator,
  ArrowRight,
  FileCheck2,
} from 'lucide-react';
import apiClient, { extractApiError } from '../api/client';
import { formatCurrency, formatDate, formatFrequency } from '../utils/formatters';

export default function PolicyRegistrationPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const navigate = useNavigate();
  const selectedCode = searchParams.get('productCode') || '';

  const [availableProducts, setAvailableProducts] = useState([]);
  const [startDate, setStartDate] = useState(() => new Date().toISOString().split('T')[0]);
  const [preview, setPreview] = useState(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [confirmedPolicy, setConfirmedPolicy] = useState(null);

  const loadAvailableProducts = useCallback(async () => {
    try {
      const res = await apiClient.get('/products/available');
      setAvailableProducts(res.data || []);
      return res.data || [];
    } catch {
      return [];
    }
  }, []);

  const loadPreview = useCallback(async (code, dateVal) => {
    if (!code) {
      setPreview(null);
      setLoading(false);
      return;
    }
    setLoading(true);
    setError('');
    try {
      const res = await apiClient.get('/policies/registration-preview', {
        params: { productCode: code, startDate: dateVal || undefined },
      });
      setPreview(res.data);
    } catch (err) {
      setPreview(null);
      setError(extractApiError(err, 'Unable to load product registration details.').message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let mounted = true;
    (async () => {
      const prods = await loadAvailableProducts();
      if (!mounted) return;
      if (selectedCode) {
        await loadPreview(selectedCode, startDate);
      } else if (prods.length > 0) {
        const firstCode = prods[0].productCode;
        setSearchParams({ productCode: firstCode }, { replace: true });
      } else {
        setLoading(false);
      }
    })();
    return () => {
      mounted = false;
    };
  }, [selectedCode]);

  const handleStartDateChange = (newDate) => {
    setStartDate(newDate);
    if (selectedCode && newDate) {
      loadPreview(selectedCode, newDate);
    }
  };

  const handleProductSwitch = (code) => {
    setConfirmedPolicy(null);
    setSearchParams({ productCode: code });
  };

  const handleRegister = async (e) => {
    e.preventDefault();
    if (!preview || !preview.eligible) return;

    setSubmitting(true);
    setError('');
    try {
      const res = await apiClient.post('/policies/register', {
        productCode: preview.product.productCode,
        policyStartDate: startDate,
      });
      setConfirmedPolicy(res.data);
      await loadAvailableProducts();
    } catch (err) {
      setError(extractApiError(err, 'Policy registration failed.').message);
    } finally {
      setSubmitting(false);
    }
  };

  if (confirmedPolicy) {
    return (
      <div className="card" style={{ maxWidth: 740, margin: '0 auto' }}>
        <div className="alert alert-success">
          <div style={{ display: 'flex', gap: 10 }}>
            <CheckCircle2 size={22} />
            <div>
              <strong>Policy Registered Successfully!</strong>
              <div style={{ marginTop: 4 }}>
                Your policy identifier is <strong>{confirmedPolicy.policyNumber}</strong>. Your full installment
                schedule has been generated and saved.
              </div>
            </div>
          </div>
        </div>

        <div className="product-meta-grid" style={{ marginBottom: 20 }}>
          <div>
            <span className="label">Policy Identifier</span>
            <strong>{confirmedPolicy.policyNumber}</strong>
          </div>
          <div>
            <span className="label">Policy Name</span>
            <strong>{confirmedPolicy.policyName}</strong>
          </div>
          <div>
            <span className="label">Start Date</span>
            <strong>{formatDate(confirmedPolicy.policyStartDate)}</strong>
          </div>
          <div>
            <span className="label">Maturity Date</span>
            <strong>{formatDate(confirmedPolicy.policyMaturityDate)}</strong>
          </div>
          <div>
            <span className="label">Sum Insured</span>
            <strong>{formatCurrency(confirmedPolicy.sumInsured)}</strong>
          </div>
          <div>
            <span className="label">Total Premium Payable</span>
            <strong>{formatCurrency(confirmedPolicy.totalPremiumPayable)}</strong>
          </div>
        </div>

        <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
          <Link to="/dashboard" className="btn btn-primary">
            <FileCheck2 size={16} />
            Go to Dashboard
          </Link>
          <button
            type="button"
            className="btn btn-outline"
            onClick={() => navigate(`/payments?policyNumber=${encodeURIComponent(confirmedPolicy.policyNumber)}`)}
          >
            Pay First Installment <ArrowRight size={15} />
          </button>
        </div>
      </div>
    );
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <div className="breadcrumb">Home &gt; Available Products &gt; Register Policy</div>
          <h1 className="page-title">Register Insurance Policy</h1>
          <p className="page-subtitle">
            Review your pre-populated profile, verify eligibility, and confirm your policy registration.
          </p>
        </div>
      </div>

      {error && (
        <div className="alert alert-error">
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <AlertCircle size={18} />
            <span>{error}</span>
          </div>
        </div>
      )}

      {loading ? (
        <div className="loading-box card">
          <div className="spinner" />
          <p style={{ marginTop: 12 }}>Loading policy registration details...</p>
        </div>
      ) : !preview ? (
        <div className="empty-state card">
          <ShieldCheck size={38} color="#6d28d9" style={{ margin: '0 auto' }} />
          <h3>No unregistered insurance products available</h3>
          <p>Select an active unregistered product from the catalog or check your existing policies.</p>
          <Link to="/products" className="btn btn-primary">
            Browse Available Products
          </Link>
        </div>
      ) : (
        <div className="split-layout">
          <form onSubmit={handleRegister} style={{ display: 'grid', gap: 18 }}>
            <div className="card">
              <div className="card-header">
                <h3 className="card-title">1. Customer Details (Pre-populated)</h3>
                <span className="badge badge-purple">Authenticated Profile</span>
              </div>
              <div className="form-grid">
                <div className="form-group">
                  <label className="form-label">Customer Name</label>
                  <input type="text" className="form-control" value={preview.customer.customerName} readOnly />
                </div>
                <div className="form-group">
                  <label className="form-label">Date of Birth</label>
                  <input
                    type="text"
                    className="form-control"
                    value={`${formatDate(preview.customer.dateOfBirth)} (${preview.customer.age} years)`}
                    readOnly
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Email Address</label>
                  <input type="text" className="form-control" value={preview.customer.email} readOnly />
                </div>
                <div className="form-group">
                  <label className="form-label">Phone Number</label>
                  <input type="text" className="form-control" value={preview.customer.phoneNumber} readOnly />
                </div>
                <div className="form-group">
                  <label className="form-label">Address</label>
                  <input type="text" className="form-control" value={preview.customer.address || '—'} readOnly />
                </div>
              </div>
            </div>

            <div className="card">
              <div className="card-header">
                <h3 className="card-title">2. Insurance Product Details</h3>
                {availableProducts.length > 1 && (
                  <select
                    className="form-control"
                    style={{ width: 'auto', minWidth: 210 }}
                    value={preview.product.productCode}
                    onChange={(e) => handleProductSwitch(e.target.value)}
                  >
                    {availableProducts.map((p) => (
                      <option key={p.productCode} value={p.productCode}>
                        {p.productCode} — {p.policyName}
                      </option>
                    ))}
                  </select>
                )}
              </div>

              <div className="form-grid">
                <div className="form-group">
                  <label className="form-label">Product Code</label>
                  <input type="text" className="form-control" value={preview.product.productCode} readOnly />
                </div>
                <div className="form-group">
                  <label className="form-label">Policy Name</label>
                  <input type="text" className="form-control" value={preview.product.policyName} readOnly />
                </div>
                <div className="form-group">
                  <label className="form-label">Policy Type</label>
                  <input type="text" className="form-control" value={preview.product.policyType} readOnly />
                </div>
                <div className="form-group">
                  <label className="form-label">Policy Term</label>
                  <input
                    type="text"
                    className="form-control"
                    value={`${preview.product.policyTermYears} Years`}
                    readOnly
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Sum Insured</label>
                  <input type="text" className="form-control" value={formatCurrency(preview.product.sumInsured)} readOnly />
                </div>
                <div className="form-group">
                  <label className="form-label">Premium Payment Frequency</label>
                  <input
                    type="text"
                    className="form-control"
                    value={formatFrequency(preview.product.premiumFrequency)}
                    readOnly
                  />
                </div>
              </div>
            </div>

            <div className="card">
              <div className="card-header">
                <h3 className="card-title">3. Policy Registration Details</h3>
              </div>

              <div className="form-grid">
                <div className="form-group">
                  <label className="form-label" htmlFor="reg-start-date">
                    Policy Start Date *
                  </label>
                  <input
                    id="reg-start-date"
                    type="date"
                    className="form-control"
                    value={startDate}
                    onChange={(e) => handleStartDateChange(e.target.value)}
                    required
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Policy Maturity Date (Auto-calculated)</label>
                  <input type="text" className="form-control" value={formatDate(preview.calculatedMaturityDate)} readOnly />
                </div>
                <div className="form-group">
                  <label className="form-label">Premium Amount (Per Installment)</label>
                  <input type="text" className="form-control" value={formatCurrency(preview.product.premiumAmount)} readOnly />
                </div>
                <div className="form-group">
                  <label className="form-label">Total Premium Payable</label>
                  <input type="text" className="form-control" value={formatCurrency(preview.totalPremiumPayable)} readOnly />
                </div>
              </div>

              <div
                className={`alert ${preview.eligible ? 'alert-success' : 'alert-error'}`}
                style={{ marginTop: 16, marginBottom: 16 }}
              >
                <span>{preview.eligibilityMessage}</span>
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <Link to="/products" className="btn btn-outline">
                  Cancel
                </Link>
                <button type="submit" className="btn btn-primary" disabled={!preview.eligible || submitting}>
                  <span>{submitting ? 'Registering Policy...' : 'Confirm & Register Policy'}</span>
                  <ArrowRight size={16} />
                </button>
              </div>
            </div>
          </form>

          <aside style={{ display: 'grid', gap: 16 }}>
            <div className="card">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
                <h3 className="card-title">Eligibility Check</h3>
                <span className={`badge ${preview.eligible ? 'badge-success' : 'badge-danger'}`}>
                  {preview.eligible ? 'Eligible' : 'Ineligible'}
                </span>
              </div>
              <div style={{ display: 'grid', gap: 8, fontSize: '0.82rem' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Entry Age ({preview.product.minEntryAge}–{preview.product.maxEntryAge} yrs)</span>
                  <strong style={{ color: preview.ageEligible ? '#166534' : '#991b1b' }}>
                    {preview.ageEligible ? `Met (${preview.customer.age})` : `Not Met (${preview.customer.age})`}
                  </strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Duplicate Policy Check</span>
                  <strong style={{ color: !preview.alreadyRegistered ? '#166534' : '#991b1b' }}>
                    {!preview.alreadyRegistered ? 'Not Registered' : 'Already Owned'}
                  </strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Product Status</span>
                  <strong style={{ color: '#166534' }}>Active</strong>
                </div>
              </div>
            </div>

            <div className="card">
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 12 }}>
                <Calculator size={18} color="#6d28d9" />
                <h3 className="card-title">Premium Summary</h3>
              </div>
              <div style={{ display: 'grid', gap: 8, fontSize: '0.83rem' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Premium / Installment</span>
                  <strong>{formatCurrency(preview.product.premiumAmount)}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Installment Count</span>
                  <strong>{preview.installmentCount}</strong>
                </div>
                <div
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    borderTop: '1px solid #e6e0f8',
                    paddingTop: 8,
                    fontSize: '0.92rem',
                  }}
                >
                  <strong>Total Premium Payable</strong>
                  <strong style={{ color: '#6d28d9' }}>{formatCurrency(preview.totalPremiumPayable)}</strong>
                </div>
              </div>
            </div>
          </aside>
        </div>
      )}
    </div>
  );
}
