import React, { useEffect, useState, useCallback } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Search, RotateCcw, AlertCircle, FileSearch } from 'lucide-react';
import apiClient, { extractApiError } from '../api/client';
import { formatCurrency, formatDate } from '../utils/formatters';
import StatusBadge from '../components/StatusBadge';

export default function PolicySearchPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const navigate = useNavigate();

  const [criteria, setCriteria] = useState({
    customerName: searchParams.get('customerName') || '',
    policyNumber: searchParams.get('policyNumber') || '',
    dateOfBirth: searchParams.get('dateOfBirth') || '',
  });

  const [pageData, setPageData] = useState(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const runSearch = useCallback(async (searchVals, targetPage = 0) => {
    const cleanName = searchVals.customerName.trim();
    const cleanPolicy = searchVals.policyNumber.trim();
    const dob = searchVals.dateOfBirth;

    if (!cleanName && !cleanPolicy && !dob) {
      setError('Please enter at least one search criterion: Policy Identifier, Customer Name, or Policy Identifier with Date of Birth.');
      setPageData(null);
      return;
    }
    if (dob && !cleanPolicy) {
      setError('Date of Birth search must be combined with a Policy Identifier.');
      setPageData(null);
      return;
    }

    setLoading(true);
    setError('');
    try {
      const params = { page: targetPage, size: 10 };
      if (cleanName) params.customerName = cleanName;
      if (cleanPolicy) params.policyNumber = cleanPolicy;
      if (dob) params.dateOfBirth = dob;

      const res = await apiClient.get('/policies/search', { params });
      setPageData(res.data);
      setPage(targetPage);
    } catch (err) {
      setPageData(null);
      setError(extractApiError(err, 'Policy search failed.').message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    if (criteria.customerName || criteria.policyNumber) {
      runSearch(criteria, 0);
    }
  }, []);

  const handleSubmit = (e) => {
    e.preventDefault();
    const nextParams = {};
    if (criteria.customerName.trim()) nextParams.customerName = criteria.customerName.trim();
    if (criteria.policyNumber.trim()) nextParams.policyNumber = criteria.policyNumber.trim();
    if (criteria.dateOfBirth) nextParams.dateOfBirth = criteria.dateOfBirth;
    setSearchParams(nextParams);
    runSearch(criteria, 0);
  };

  const handleClear = () => {
    setCriteria({ customerName: '', policyNumber: '', dateOfBirth: '' });
    setSearchParams({});
    setPageData(null);
    setError('');
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <div className="breadcrumb">Home &gt; Policy Search</div>
          <h1 className="page-title">Customer Insurance Policy Search</h1>
          <p className="page-subtitle">
            Search your policies using Policy Identifier, Customer Name, or Policy Identifier + Date of Birth.
          </p>
        </div>
      </div>

      <div className="card" style={{ marginBottom: 20 }}>
        <form onSubmit={handleSubmit}>
          <div className="form-grid" style={{ marginBottom: 14 }}>
            <div className="form-group">
              <label className="form-label">Customer Name</label>
              <input
                type="text"
                className="form-control"
                placeholder="Enter customer name"
                value={criteria.customerName}
                onChange={(e) => setCriteria({ ...criteria, customerName: e.target.value })}
              />
            </div>

            <div className="form-group">
              <label className="form-label">Policy Identifier</label>
              <input
                type="text"
                className="form-control"
                placeholder="e.g. HDK-2026-1001"
                value={criteria.policyNumber}
                onChange={(e) => setCriteria({ ...criteria, policyNumber: e.target.value })}
              />
            </div>

            <div className="form-group">
              <label className="form-label">Date of Birth (with Policy Identifier)</label>
              <input
                type="date"
                className="form-control"
                value={criteria.dateOfBirth}
                onChange={(e) => setCriteria({ ...criteria, dateOfBirth: e.target.value })}
              />
            </div>
          </div>

          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
            <button type="button" className="btn btn-outline" onClick={handleClear}>
              <RotateCcw size={15} />
              Clear
            </button>
            <button type="submit" className="btn btn-primary" disabled={loading}>
              <Search size={16} />
              {loading ? 'Searching...' : 'Search Policies'}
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

      {loading && (
        <div className="loading-box card">
          <div className="spinner" />
          <p style={{ marginTop: 12 }}>Searching your insurance policies...</p>
        </div>
      )}

      {pageData && !loading && (
        <div className="card">
          <div className="card-header">
            <div>
              <h3 className="card-title">Search Results</h3>
              <p className="card-subtitle">{pageData.totalElements} matching policy record(s) found</p>
            </div>
          </div>

          {pageData.content.length === 0 ? (
            <div className="empty-state">
              <FileSearch size={36} color="#6d28d9" style={{ margin: '0 auto' }} />
              <h3>No matching insurance policies found</h3>
              <p>Verify the Policy Identifier, Customer Name, or Date of Birth and try again.</p>
            </div>
          ) : (
            <>
              <div className="table-wrapper">
                <table>
                  <thead>
                    <tr>
                      <th>Policy Identifier</th>
                      <th>Customer Name</th>
                      <th>Date of Birth</th>
                      <th>Policy Name</th>
                      <th>Policy Type</th>
                      <th>Policy Start Date</th>
                      <th>Policy Maturity Date</th>
                      <th>Total Premium Payable</th>
                      <th>Premium Payment Status</th>
                      <th>Total Premium Paid</th>
                      <th>Remaining Premium</th>
                      <th>Action</th>
                    </tr>
                  </thead>
                  <tbody>
                    {pageData.content.map((row) => (
                      <tr key={row.policyId}>
                        <td style={{ fontWeight: 700, color: '#4c1d95', whiteSpace: 'nowrap' }}>{row.policyNumber}</td>
                        <td style={{ fontWeight: 600 }}>{row.customerName}</td>
                        <td style={{ whiteSpace: 'nowrap' }}>{formatDate(row.dateOfBirth)}</td>
                        <td>{row.policyName}</td>
                        <td>
                          <span className="badge badge-purple">{row.policyType}</span>
                        </td>
                        <td style={{ whiteSpace: 'nowrap' }}>{formatDate(row.policyStartDate)}</td>
                        <td style={{ whiteSpace: 'nowrap' }}>{formatDate(row.policyMaturityDate)}</td>
                        <td style={{ fontWeight: 600 }}>{formatCurrency(row.totalPremiumPayable)}</td>
                        <td>
                          <StatusBadge status={row.premiumPaymentStatus} />
                        </td>
                        <td style={{ color: '#166534', fontWeight: 600 }}>{formatCurrency(row.totalPremiumPaid)}</td>
                        <td style={{ color: '#6d28d9', fontWeight: 700 }}>{formatCurrency(row.remainingPremium)}</td>
                        <td>
                          <button
                            type="button"
                            className="btn btn-outline btn-sm"
                            onClick={() => navigate(`/payments?policyNumber=${encodeURIComponent(row.policyNumber)}`)}
                          >
                            View / Pay
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              {pageData.totalPages > 1 && (
                <div className="pagination-bar">
                  <span>
                    Page {pageData.page + 1} of {pageData.totalPages} ({pageData.totalElements} records)
                  </span>
                  <div style={{ display: 'flex', gap: 8 }}>
                    <button
                      type="button"
                      className="btn btn-outline btn-sm"
                      disabled={pageData.first}
                      onClick={() => runSearch(criteria, page - 1)}
                    >
                      Previous
                    </button>
                    <button
                      type="button"
                      className="btn btn-outline btn-sm"
                      disabled={pageData.last}
                      onClick={() => runSearch(criteria, page + 1)}
                    >
                      Next
                    </button>
                  </div>
                </div>
              )}
            </>
          )}
        </div>
      )}
    </div>
  );
}
