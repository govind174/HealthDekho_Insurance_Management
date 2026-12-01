import React, { useEffect, useState, useMemo } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Sparkles,
  Bot,
  ShieldCheck,
  History,
  ArrowRight,
  AlertTriangle,
  RotateCcw,
} from 'lucide-react';
import apiClient, { extractApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { formatCurrency, formatDate, formatFrequency } from '../utils/formatters';

export default function RecommendationsPage() {
  const { customer } = useAuth();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    dateOfBirth: customer?.dateOfBirth || '',
    insuranceGoal: '',
    preferredTermYears: '',
    preferredPolicyType: '',
    additionalPreferences: '',
  });

  const [loading, setLoading] = useState(false);
  const [aiError, setAiError] = useState(null);
  const [validationError, setValidationError] = useState('');
  const [result, setResult] = useState(null);
  const [history, setHistory] = useState([]);

  useEffect(() => {
    if (customer?.dateOfBirth && !form.dateOfBirth) {
      setForm((prev) => ({ ...prev, dateOfBirth: customer.dateOfBirth }));
    }
  }, [customer]);

  const loadHistory = async () => {
    try {
      const res = await apiClient.get('/recommendations/history');
      setHistory(res.data || []);
    } catch {
      // ignore non-blocking history load failure
    }
  };

  useEffect(() => {
    loadHistory();
  }, []);

  const calculatedAge = useMemo(() => {
    if (!form.dateOfBirth) return customer?.age ?? null;
    const dob = new Date(form.dateOfBirth);
    const today = new Date();
    if (Number.isNaN(dob.getTime()) || dob > today) return null;
    let age = today.getFullYear() - dob.getFullYear();
    const m = today.getMonth() - dob.getMonth();
    if (m < 0 || (m === 0 && today.getDate() < dob.getDate())) {
      age--;
    }
    return age;
  }, [form.dateOfBirth, customer]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setValidationError('');
    setAiError(null);

    if (!form.insuranceGoal.trim()) {
      setValidationError('Please describe your insurance goals and preferences.');
      return;
    }
    if (form.dateOfBirth && new Date(form.dateOfBirth) > new Date()) {
      setValidationError('Date of birth cannot be in the future.');
      return;
    }

    setLoading(true);
    try {
      const payload = {
        dateOfBirth: form.dateOfBirth || null,
        insuranceGoal: form.insuranceGoal.trim(),
        preferredTermYears: form.preferredTermYears ? Number(form.preferredTermYears) : null,
        preferredPolicyType: form.preferredPolicyType || null,
        additionalPreferences: form.additionalPreferences.trim() || null,
      };
      const res = await apiClient.post('/recommendations/generate', payload);
      setResult(res.data);
      loadHistory();
    } catch (err) {
      const parsed = extractApiError(err, 'Unable to fetch AI recommendations right now.');
      if (parsed.status === 503 || parsed.code === 'AI_SERVICE_UNAVAILABLE') {
        setResult(null);
        setAiError(parsed.message);
      } else {
        setValidationError(parsed.message);
      }
    } finally {
      setLoading(false);
    }
  };

  const handleReset = () => {
    setForm({
      dateOfBirth: customer?.dateOfBirth || '',
      insuranceGoal: '',
      preferredTermYears: '',
      preferredPolicyType: '',
      additionalPreferences: '',
    });
    setValidationError('');
    setAiError(null);
    setResult(null);
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <div className="breadcrumb">Home &gt; AI Recommendations</div>
          <h1 className="page-title">AI Insurance Recommendations</h1>
          <p className="page-subtitle">
            Get personalized, explainable policy recommendations powered by Spring AI &amp; AWS Bedrock.
          </p>
        </div>
      </div>

      <div className="split-layout">
        <div>
          <div className="card" style={{ marginBottom: 20 }}>
            <div className="card-header">
              <div>
                <h3 className="card-title">Tell us about your needs</h3>
                <p className="card-subtitle">
                  Only active insurance products from HealthDekho that you have not already registered are recommended.
                </p>
              </div>
              {calculatedAge !== null && (
                <span className="badge badge-purple">Calculated Age: {calculatedAge} years</span>
              )}
            </div>

            {validationError && <div className="alert alert-error">{validationError}</div>}

            <form onSubmit={handleSubmit}>
              <div className="form-grid" style={{ marginBottom: 14 }}>
                <div className="form-group">
                  <label className="form-label">Date of Birth</label>
                  <input
                    type="date"
                    className="form-control"
                    value={form.dateOfBirth}
                    onChange={(e) => setForm({ ...form, dateOfBirth: e.target.value })}
                  />
                </div>

                <div className="form-group">
                  <label className="form-label">Insurance Goals &amp; Preferences *</label>
                  <input
                    type="text"
                    className="form-control"
                    placeholder="e.g. Looking for long-term family financial protection"
                    value={form.insuranceGoal}
                    onChange={(e) => setForm({ ...form, insuranceGoal: e.target.value })}
                  />
                </div>

                <div className="form-group">
                  <label className="form-label">Preferred Policy Term (Years)</label>
                  <input
                    type="number"
                    min="1"
                    max="50"
                    className="form-control"
                    placeholder="Optional (e.g. 5 or 10)"
                    value={form.preferredTermYears}
                    onChange={(e) => setForm({ ...form, preferredTermYears: e.target.value })}
                  />
                </div>

                <div className="form-group">
                  <label className="form-label">Preferred Policy Type</label>
                  <select
                    className="form-control"
                    value={form.preferredPolicyType}
                    onChange={(e) => setForm({ ...form, preferredPolicyType: e.target.value })}
                  >
                    <option value="">Any Type</option>
                    <option value="HEALTH">Health</option>
                    <option value="LIFE">Life</option>
                    <option value="MOTOR">Motor</option>
                    <option value="TERM">Term</option>
                    <option value="SAVINGS">Savings</option>
                  </select>
                </div>
              </div>

              <div className="form-group" style={{ marginBottom: 16 }}>
                <label className="form-label">Additional Preferences (Optional)</label>
                <textarea
                  rows="2"
                  className="form-control"
                  placeholder="e.g. Prefer affordable monthly premiums and family hospitalization coverage"
                  value={form.additionalPreferences}
                  onChange={(e) => setForm({ ...form, additionalPreferences: e.target.value })}
                />
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button type="button" className="btn btn-outline" onClick={handleReset} disabled={loading}>
                  <RotateCcw size={15} />
                  Reset
                </button>
                <button type="submit" className="btn btn-primary" disabled={loading}>
                  <Sparkles size={16} />
                  {loading ? 'Analyzing Catalog with AI...' : 'Get AI Recommendations'}
                </button>
              </div>
            </form>
          </div>

          {loading && (
            <div className="loading-box card" style={{ marginBottom: 20 }}>
              <div className="spinner" />
              <p style={{ marginTop: 12 }}>Evaluating eligible catalog products with Spring AI...</p>
            </div>
          )}

          {aiError && !loading && (
            <div className="card" style={{ marginBottom: 20 }}>
              <div className="alert alert-warning" style={{ marginBottom: 0 }}>
                <div style={{ display: 'flex', gap: 10 }}>
                  <AlertTriangle size={20} style={{ flexShrink: 0, marginTop: 2 }} />
                  <div>
                    <strong>AI Service Temporarily Unavailable</strong>
                    <div style={{ marginTop: 4 }}>{aiError}</div>
                  </div>
                </div>
                <div style={{ display: 'flex', gap: 8, flexShrink: 0 }}>
                  <button type="button" className="btn btn-outline btn-sm" onClick={handleSubmit}>
                    Retry
                  </button>
                  <Link to="/products" className="btn btn-primary btn-sm">
                    View Available Products
                  </Link>
                </div>
              </div>
            </div>
          )}

          {result && !loading && (
            <div className="card">
              <div className="card-header">
                <div>
                  <h3 className="card-title">Top Recommended Policies for You</h3>
                  <p className="card-subtitle">
                    Age {result.calculatedAge} • Model: {result.aiModel}
                  </p>
                </div>
                <span className="badge badge-success">{result.recommendations.length} Match(es)</span>
              </div>

              {result.recommendations.length === 0 ? (
                <div className="empty-state">
                  <h3>No new eligible products available</h3>
                  <p>You may already be registered for all eligible active products in the catalog.</p>
                  <Link to="/products" className="btn btn-outline">
                    Browse Available Products
                  </Link>
                </div>
              ) : (
                <div className="table-wrapper">
                  <table>
                    <thead>
                      <tr>
                        <th>Product Code</th>
                        <th>Policy Name</th>
                        <th>Policy Type</th>
                        <th>Policy Term</th>
                        <th>Sum Insured</th>
                        <th>Premium Frequency</th>
                        <th>Premium Amount</th>
                        <th>Recommendation Reason</th>
                        <th>Suitability</th>
                        <th>Action</th>
                      </tr>
                    </thead>
                    <tbody>
                      {result.recommendations.map((rec) => (
                        <tr key={rec.recommendationId || rec.productCode}>
                          <td style={{ fontWeight: 700, color: '#4c1d95' }}>{rec.productCode}</td>
                          <td style={{ fontWeight: 600 }}>{rec.policyName}</td>
                          <td>
                            <span className="badge badge-purple">{rec.policyType}</span>
                          </td>
                          <td>{rec.policyTermYears} {rec.policyTermYears === 1 ? 'Year' : 'Years'}</td>
                          <td style={{ fontWeight: 600 }}>{formatCurrency(rec.sumInsured)}</td>
                          <td>{formatFrequency(rec.premiumFrequency)}</td>
                          <td style={{ fontWeight: 600 }}>{formatCurrency(rec.premiumAmount)}</td>
                          <td style={{ minWidth: 220 }}>{rec.recommendationReason}</td>
                          <td style={{ minWidth: 160 }}>
                            <span className="badge badge-success">{rec.suitabilityDescription}</span>
                          </td>
                          <td>
                            <button
                              type="button"
                              className="btn btn-primary btn-sm"
                              onClick={() => navigate(`/policies/register?productCode=${encodeURIComponent(rec.productCode)}`)}
                            >
                              Register <ArrowRight size={14} />
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          )}
        </div>

        <aside style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          <div className="card">
            <div style={{ display: 'flex', alignItems: 'center', gap: 9, marginBottom: 10 }}>
              <Bot size={20} color="#6d28d9" />
              <h3 className="card-title">AI-Powered Recommendations</h3>
            </div>
            <ul style={{ paddingLeft: 18, fontSize: '0.82rem', color: '#475569', display: 'grid', gap: 6 }}>
              <li>Automatically computes your age via Java Time API</li>
              <li>Supplies only active, unregistered products from PostgreSQL</li>
              <li>Validates returned product codes before saving or displaying</li>
              <li>Never fabricates recommendations if the AI service fails</li>
            </ul>
          </div>

          <div className="card">
            <div style={{ display: 'flex', alignItems: 'center', gap: 9, marginBottom: 8 }}>
              <ShieldCheck size={20} color="#6d28d9" />
              <h3 className="card-title">Your Data is Safe</h3>
            </div>
            <p style={{ fontSize: '0.82rem', color: '#64748b' }}>
              Recommendations are saved securely against your customer profile for transparent auditability.
            </p>
          </div>

          <div className="card">
            <div style={{ display: 'flex', alignItems: 'center', gap: 9, marginBottom: 10 }}>
              <History size={19} color="#6d28d9" />
              <h3 className="card-title">Saved Recommendations</h3>
            </div>
            {history.length === 0 ? (
              <p style={{ fontSize: '0.8rem', color: '#64748b' }}>No saved recommendations yet.</p>
            ) : (
              <div style={{ display: 'grid', gap: 10 }}>
                {history.slice(0, 5).map((item) => (
                  <div
                    key={item.recommendationId}
                    style={{
                      padding: 10,
                      borderRadius: 10,
                      background: '#faf8ff',
                      border: '1px solid #e6e0f8',
                      fontSize: '0.8rem',
                    }}
                  >
                    <div style={{ display: 'flex', justifyContent: 'space-between', fontWeight: 700 }}>
                      <span>{item.policyName}</span>
                      <span style={{ color: '#6d28d9' }}>{item.productCode}</span>
                    </div>
                    <div style={{ color: '#64748b', marginTop: 3 }}>{item.recommendationReason}</div>
                    <div style={{ color: '#94a3b8', fontSize: '0.72rem', marginTop: 4 }}>
                      {formatDate(item.createdAt)} • {item.aiModel}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </aside>
      </div>
    </div>
  );
}
