import React, { useEffect, useState, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { ShieldCheck, LayoutGrid, Table as TableIcon, ArrowRight, RotateCcw, AlertCircle } from 'lucide-react';
import apiClient, { extractApiError } from '../api/client';
import { formatCurrency, formatFrequency } from '../utils/formatters';

export default function AvailableProductsPage() {
  const navigate = useNavigate();
  const [products, setProducts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [viewMode, setViewMode] = useState('table'); // 'table' | 'cards'

  const [filters, setFilters] = useState({
    policyType: '',
    frequency: '',
    termYears: '',
  });

  const loadProducts = useCallback(async (activeFilters) => {
    setLoading(true);
    setError('');
    try {
      const params = {};
      if (activeFilters.policyType) params.policyType = activeFilters.policyType;
      if (activeFilters.frequency) params.frequency = activeFilters.frequency;
      if (activeFilters.termYears) params.termYears = Number(activeFilters.termYears);

      const res = await apiClient.get('/products/available', { params });
      setProducts(res.data || []);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load available insurance products.').message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadProducts(filters);
  }, []); // initial load

  const handleApplyFilters = (e) => {
    e.preventDefault();
    loadProducts(filters);
  };

  const handleClear = () => {
    const empty = { policyType: '', frequency: '', termYears: '' };
    setFilters(empty);
    loadProducts(empty);
  };

  const goToRegister = (productCode) => {
    navigate(`/policies/register?productCode=${encodeURIComponent(productCode)}`);
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <div className="breadcrumb">Home &gt; Available Products</div>
          <h1 className="page-title">Available Insurance Products</h1>
          <p className="page-subtitle">
            Active insurance plans from HealthDekho that you have not registered for yet.
          </p>
        </div>

        <div style={{ display: 'flex', gap: 8 }}>
          <button
            type="button"
            className={`btn btn-sm ${viewMode === 'table' ? 'btn-primary' : 'btn-outline'}`}
            onClick={() => setViewMode('table')}
          >
            <TableIcon size={15} />
            Table
          </button>
          <button
            type="button"
            className={`btn btn-sm ${viewMode === 'cards' ? 'btn-primary' : 'btn-outline'}`}
            onClick={() => setViewMode('cards')}
          >
            <LayoutGrid size={15} />
            Cards
          </button>
        </div>
      </div>

      <div className="card" style={{ marginBottom: 20 }}>
        <form onSubmit={handleApplyFilters} className="form-grid" style={{ alignItems: 'end' }}>
          <div className="form-group">
            <label className="form-label">Policy Type</label>
            <select
              className="form-control"
              value={filters.policyType}
              onChange={(e) => setFilters({ ...filters, policyType: e.target.value })}
            >
              <option value="">All Types</option>
              <option value="HEALTH">Health</option>
              <option value="LIFE">Life</option>
              <option value="MOTOR">Motor</option>
              <option value="TERM">Term</option>
              <option value="SAVINGS">Savings</option>
            </select>
          </div>

          <div className="form-group">
            <label className="form-label">Premium Frequency</label>
            <select
              className="form-control"
              value={filters.frequency}
              onChange={(e) => setFilters({ ...filters, frequency: e.target.value })}
            >
              <option value="">All Frequencies</option>
              <option value="MONTHLY">Monthly</option>
              <option value="QUARTERLY">Quarterly</option>
              <option value="HALF_YEARLY">Half-Yearly</option>
              <option value="YEARLY">Yearly</option>
            </select>
          </div>

          <div className="form-group">
            <label className="form-label">Policy Term (Years)</label>
            <input
              type="number"
              min="1"
              className="form-control"
              placeholder="e.g. 5 or 10"
              value={filters.termYears}
              onChange={(e) => setFilters({ ...filters, termYears: e.target.value })}
            />
          </div>

          <div style={{ display: 'flex', gap: 10 }}>
            <button type="button" className="btn btn-outline" onClick={handleClear}>
              <RotateCcw size={15} />
              Clear All
            </button>
            <button type="submit" className="btn btn-primary">
              Apply Filters
            </button>
          </div>
        </form>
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
          <p style={{ marginTop: 12 }}>Loading available products...</p>
        </div>
      ) : products.length === 0 ? (
        <div className="empty-state card">
          <ShieldCheck size={38} color="#6d28d9" style={{ margin: '0 auto' }} />
          <h3>No unregistered active products match your filters</h3>
          <p>Try clearing your filters or check your registered policies on the dashboard.</p>
          <button type="button" className="btn btn-outline" onClick={handleClear}>
            Reset Filters
          </button>
        </div>
      ) : viewMode === 'table' ? (
        <div className="card">
          <div className="card-header">
            <div>
              <h3 className="card-title">{products.length} Insurance Product(s) Available</h3>
              <p className="card-subtitle">Select Register to pre-populate the policy registration form</p>
            </div>
          </div>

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
                  <th>Entry Age</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {products.map((prod) => (
                  <tr key={prod.productId}>
                    <td style={{ fontWeight: 700, color: '#4c1d95' }}>{prod.productCode}</td>
                    <td style={{ fontWeight: 600 }}>{prod.policyName}</td>
                    <td>
                      <span className="badge badge-purple">{prod.policyType}</span>
                    </td>
                    <td>{prod.policyTermYears} {prod.policyTermYears === 1 ? 'Year' : 'Years'}</td>
                    <td style={{ fontWeight: 600 }}>{formatCurrency(prod.sumInsured)}</td>
                    <td>{formatFrequency(prod.premiumFrequency)}</td>
                    <td style={{ fontWeight: 600 }}>{formatCurrency(prod.premiumAmount)}</td>
                    <td>
                      {prod.minEntryAge} - {prod.maxEntryAge} yrs{' '}
                      {!prod.ageEligible && <span className="badge badge-warning">Age Restricted</span>}
                    </td>
                    <td>
                      <button
                        type="button"
                        className="btn btn-primary btn-sm"
                        onClick={() => goToRegister(prod.productCode)}
                      >
                        Register <ArrowRight size={14} />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      ) : (
        <div className="products-grid">
          {products.map((prod) => (
            <div key={prod.productId} className="product-card">
              <div>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
                  <span className="badge badge-purple">{prod.policyType}</span>
                  <span style={{ fontSize: '0.76rem', fontWeight: 700, color: '#64748b' }}>{prod.productCode}</span>
                </div>
                <h3 style={{ fontSize: '1.08rem', fontWeight: 800, marginBottom: 4 }}>{prod.policyName}</h3>
                <p style={{ fontSize: '0.8rem', color: '#64748b' }}>
                  {prod.description || `Entry age: ${prod.minEntryAge} - ${prod.maxEntryAge} years`}
                </p>
              </div>

              <div className="product-meta-grid">
                <div>
                  <span className="label">Sum Insured</span>
                  <strong>{formatCurrency(prod.sumInsured)}</strong>
                </div>
                <div>
                  <span className="label">Premium ({formatFrequency(prod.premiumFrequency)})</span>
                  <strong>{formatCurrency(prod.premiumAmount)}</strong>
                </div>
                <div>
                  <span className="label">Policy Term</span>
                  <strong>{prod.policyTermYears} Years</strong>
                </div>
                <div>
                  <span className="label">Entry Age</span>
                  <strong>{prod.minEntryAge} - {prod.maxEntryAge} yrs</strong>
                </div>
              </div>

              <button type="button" className="btn btn-primary" onClick={() => goToRegister(prod.productCode)}>
                Register Now <ArrowRight size={15} />
              </button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
