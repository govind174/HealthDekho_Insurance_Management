import React, { useEffect, useState, useMemo, useCallback } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  Search,
  CreditCard,
  CheckCircle2,
  AlertCircle,
  Receipt,
  Info,
} from 'lucide-react';
import apiClient, { extractApiError } from '../api/client';
import { formatCurrency, formatDate, formatFrequency } from '../utils/formatters';
import StatusBadge from '../components/StatusBadge';

export default function PremiumPaymentsPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const initialPolicy = searchParams.get('policyNumber') || '';

  const [myPolicies, setMyPolicies] = useState([]);
  const [policyInput, setPolicyInput] = useState(initialPolicy);
  const [policyDetails, setPolicyDetails] = useState(null);
  const [loading, setLoading] = useState(false);
  const [paying, setPaying] = useState(false);
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');

  const [selectedIds, setSelectedIds] = useState([]);
  const [paymentAmount, setPaymentAmount] = useState('');
  const [paymentMethod, setPaymentMethod] = useState('UPI');
  const [txRef, setTxRef] = useState('');

  const fetchPolicyDetails = useCallback(async (policyNo) => {
    if (!policyNo || !policyNo.trim()) return;
    setLoading(true);
    setError('');
    setSuccessMsg('');
    try {
      const res = await apiClient.get(`/payments/policy/${encodeURIComponent(policyNo.trim())}`);
      setPolicyDetails(res.data);
      setSelectedIds([]);
      setPaymentAmount('');
      setTxRef('');
    } catch (err) {
      setPolicyDetails(null);
      setError(extractApiError(err, 'Policy not found or inaccessible.').message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    (async () => {
      try {
        const res = await apiClient.get('/dashboard');
        const list = res.data?.policies || [];
        setMyPolicies(list);
        if (initialPolicy) {
          fetchPolicyDetails(initialPolicy);
        } else if (list.length > 0) {
          const first = list[0].policyNumber;
          setPolicyInput(first);
          fetchPolicyDetails(first);
        }
      } catch {
        // ignore
      }
    })();
  }, []);

  const handleSearchSubmit = (e) => {
    e.preventDefault();
    if (!policyInput.trim()) {
      setError('Please enter a Policy Identifier to search.');
      return;
    }
    setSearchParams({ policyNumber: policyInput.trim() });
    fetchPolicyDetails(policyInput.trim());
  };

  const selectedInstallments = useMemo(() => {
    if (!policyDetails) return [];
    return policyDetails.installments.filter((i) => selectedIds.includes(i.installmentId));
  }, [policyDetails, selectedIds]);

  const selectedOutstandingTotal = useMemo(() => {
    return selectedInstallments.reduce((sum, i) => sum + Number(i.outstandingAmount || 0), 0);
  }, [selectedInstallments]);

  useEffect(() => {
    if (selectedInstallments.length > 0) {
      setPaymentAmount(selectedOutstandingTotal.toFixed(2));
    } else {
      setPaymentAmount('');
    }
  }, [selectedOutstandingTotal, selectedInstallments.length]);

  const toggleInstallment = (inst) => {
    if (!inst.eligibleForPayment) return;
    setError('');
    setSuccessMsg('');
    setSelectedIds((prev) =>
      prev.includes(inst.installmentId)
        ? prev.filter((id) => id !== inst.installmentId)
        : [...prev, inst.installmentId]
    );
  };

  const handlePayNow = async (e) => {
    e.preventDefault();
    if (!policyDetails || selectedIds.length === 0) return;

    const numericAmount = Number(paymentAmount);
    if (!numericAmount || numericAmount <= 0) {
      setError('Payment amount must be greater than zero.');
      return;
    }
    if (numericAmount > selectedOutstandingTotal + 0.001) {
      setError(
        `Payment amount (${formatCurrency(numericAmount)}) cannot exceed outstanding balance (${formatCurrency(selectedOutstandingTotal)}).`
      );
      return;
    }

    setPaying(true);
    setError('');
    setSuccessMsg('');
    try {
      const res = await apiClient.post('/payments/pay', {
        policyNumber: policyDetails.policyNumber,
        installmentIds: selectedIds,
        amount: numericAmount,
        paymentMethod,
        transactionReference: txRef.trim() || null,
      });
      setSuccessMsg(res.data.message);
      await fetchPolicyDetails(policyDetails.policyNumber);
      setSuccessMsg(res.data.message);
    } catch (err) {
      setError(extractApiError(err, 'Failed to process premium payment.').message);
    } finally {
      setPaying(false);
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <div className="breadcrumb">Home &gt; Premium Payments</div>
          <h1 className="page-title">Premium Payment Management</h1>
          <p className="page-subtitle">
            Search your policy by identifier, view installment schedules, and make full or partial payments.
          </p>
        </div>
      </div>

      <div className="card" style={{ marginBottom: 20 }}>
        <form onSubmit={handleSearchSubmit} className="form-grid" style={{ alignItems: 'end' }}>
          <div className="form-group">
            <label className="form-label">Policy Identifier *</label>
            <input
              type="text"
              className="form-control"
              placeholder="e.g. HDK-2026-1001"
              value={policyInput}
              onChange={(e) => setPolicyInput(e.target.value)}
            />
          </div>

          {myPolicies.length > 0 && (
            <div className="form-group">
              <label className="form-label">Quick Select Your Policy</label>
              <select
                className="form-control"
                value={policyInput}
                onChange={(e) => {
                  setPolicyInput(e.target.value);
                  if (e.target.value) {
                    setSearchParams({ policyNumber: e.target.value });
                    fetchPolicyDetails(e.target.value);
                  }
                }}
              >
                <option value="">-- Choose a policy --</option>
                {myPolicies.map((p) => (
                  <option key={p.policyNumber} value={p.policyNumber}>
                    {p.policyNumber} — {p.policyName}
                  </option>
                ))}
              </select>
            </div>
          )}

          <div>
            <button type="submit" className="btn btn-primary" disabled={loading}>
              <Search size={16} />
              {loading ? 'Searching...' : 'Load Policy Schedule'}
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

      {successMsg && (
        <div className="alert alert-success">
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <CheckCircle2 size={18} />
            <span>{successMsg}</span>
          </div>
        </div>
      )}

      {loading && (
        <div className="loading-box card">
          <div className="spinner" />
          <p style={{ marginTop: 12 }}>Loading policy payment schedule...</p>
        </div>
      )}

      {policyDetails && !loading && (
        <>
          <div className="card" style={{ marginBottom: 20 }}>
            <div className="card-header">
              <div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                  <h3 className="card-title">{policyDetails.policyNumber}</h3>
                  <StatusBadge status={policyDetails.policyStatus} />
                  {policyDetails.fullyPaid && <span className="badge badge-success">FULLY PAID</span>}
                </div>
                <p className="card-subtitle">
                  {policyDetails.policyName} ({policyDetails.policyType}) • Customer: {policyDetails.customerName}
                </p>
              </div>
            </div>

            <div className="product-meta-grid" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))' }}>
              <div>
                <span className="label">Policy Term</span>
                <strong>{policyDetails.policyTermYears} Years ({formatFrequency(policyDetails.premiumFrequency)})</strong>
              </div>
              <div>
                <span className="label">Policy Start Date</span>
                <strong>{formatDate(policyDetails.policyStartDate)}</strong>
              </div>
              <div>
                <span className="label">Policy Maturity Date</span>
                <strong>{formatDate(policyDetails.policyMaturityDate)}</strong>
              </div>
              <div>
                <span className="label">Total Premium Payable</span>
                <strong>{formatCurrency(policyDetails.totalPremiumPayable)}</strong>
              </div>
              <div>
                <span className="label">Total Premium Paid</span>
                <strong style={{ color: '#166534' }}>{formatCurrency(policyDetails.totalPremiumPaid)}</strong>
              </div>
              <div>
                <span className="label">Total Remaining Amount</span>
                <strong style={{ color: '#6d28d9' }}>{formatCurrency(policyDetails.totalRemainingAmount)}</strong>
              </div>
            </div>
          </div>

          <div className="card" style={{ marginBottom: 20 }}>
            <div className="card-header">
              <div>
                <h3 className="card-title">Installment Schedule ({policyDetails.installments.length} installments)</h3>
                <p className="card-subtitle">
                  Select one or more eligible installments to make a full or partial payment.
                </p>
              </div>
            </div>

            <div className="alert alert-info">
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <Info size={17} />
                <span>
                  A 10% late penalty automatically applies on the outstanding scheduled balance if paid after the
                  one-month grace period end date.
                </span>
              </div>
            </div>

            <div className="table-wrapper" style={{ maxHeight: 420, overflowY: 'auto' }}>
              <table>
                <thead>
                  <tr>
                    <th>Select</th>
                    <th>Inst. No</th>
                    <th>Period</th>
                    <th>Due Date</th>
                    <th>Grace Period End</th>
                    <th>Premium Amount</th>
                    <th>Paid Amount</th>
                    <th>Penalty (10%)</th>
                    <th>Outstanding</th>
                    <th>Payment Status</th>
                  </tr>
                </thead>
                <tbody>
                  {policyDetails.installments.map((inst) => (
                    <tr key={inst.installmentId}>
                      <td>
                        <input
                          type="checkbox"
                          disabled={!inst.eligibleForPayment}
                          checked={selectedIds.includes(inst.installmentId)}
                          onChange={() => toggleInstallment(inst)}
                        />
                      </td>
                      <td style={{ fontWeight: 700 }}>#{inst.installmentNumber}</td>
                      <td>{inst.billingPeriod}</td>
                      <td style={{ whiteSpace: 'nowrap' }}>{formatDate(inst.dueDate)}</td>
                      <td style={{ whiteSpace: 'nowrap' }}>{formatDate(inst.gracePeriodEndDate)}</td>
                      <td>{formatCurrency(inst.premiumAmount)}</td>
                      <td style={{ color: '#166534', fontWeight: 600 }}>{formatCurrency(inst.amountPaid)}</td>
                      <td style={{ color: Number(inst.applicablePenalty) > 0 ? '#991b1b' : '#64748b' }}>
                        {formatCurrency(inst.applicablePenalty)}
                      </td>
                      <td style={{ fontWeight: 700 }}>{formatCurrency(inst.outstandingAmount)}</td>
                      <td>
                        <StatusBadge status={inst.paymentStatus} />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {selectedInstallments.length > 0 && (
              <form
                onSubmit={handlePayNow}
                style={{
                  marginTop: 18,
                  padding: 16,
                  borderRadius: 12,
                  background: '#faf8ff',
                  border: '1px solid #d8ccf8',
                }}
              >
                <div className="form-grid" style={{ alignItems: 'end' }}>
                  <div>
                    <div style={{ fontSize: '0.78rem', color: '#64748b' }}>
                      Selected Installments: <strong>{selectedInstallments.length}</strong>
                    </div>
                    <div style={{ fontSize: '1.2rem', fontWeight: 800, color: '#4c1d95', marginTop: 2 }}>
                      Total Payable: {formatCurrency(selectedOutstandingTotal)}
                    </div>
                  </div>

                  <div className="form-group">
                    <label className="form-label">Payment Method *</label>
                    <select
                      className="form-control"
                      value={paymentMethod}
                      onChange={(e) => setPaymentMethod(e.target.value)}
                    >
                      <option value="UPI">UPI</option>
                      <option value="CARD">Credit / Debit Card</option>
                      <option value="NET_BANKING">Net Banking</option>
                    </select>
                  </div>

                  <div className="form-group">
                    <label className="form-label">Amount to Pay (₹) *</label>
                    <input
                      type="number"
                      step="0.01"
                      min="0.01"
                      max={selectedOutstandingTotal.toFixed(2)}
                      className="form-control"
                      value={paymentAmount}
                      onChange={(e) => setPaymentAmount(e.target.value)}
                      required
                    />
                  </div>

                  <div className="form-group">
                    <label className="form-label">Transaction Reference (Optional)</label>
                    <input
                      type="text"
                      className="form-control"
                      placeholder="Auto-generated if blank"
                      value={txRef}
                      onChange={(e) => setTxRef(e.target.value)}
                    />
                  </div>

                  <div>
                    <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={paying}>
                      <CreditCard size={16} />
                      {paying ? 'Processing...' : 'Pay Selected'}
                    </button>
                  </div>
                </div>
              </form>
            )}
          </div>

          <div className="card">
            <div className="card-header">
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <Receipt size={19} color="#6d28d9" />
                <h3 className="card-title">Premium Payment History</h3>
              </div>
              <span className="badge badge-purple">{policyDetails.paymentHistory.length} Transaction(s)</span>
            </div>

            {policyDetails.paymentHistory.length === 0 ? (
              <p style={{ fontSize: '0.85rem', color: '#64748b' }}>No payments recorded for this policy yet.</p>
            ) : (
              <div className="table-wrapper">
                <table>
                  <thead>
                    <tr>
                      <th>Receipt No.</th>
                      <th>Transaction Ref</th>
                      <th>Inst. No</th>
                      <th>Payment Date</th>
                      <th>Premium Paid</th>
                      <th>Penalty Paid</th>
                      <th>Total Paid</th>
                      <th>Method</th>
                    </tr>
                  </thead>
                  <tbody>
                    {policyDetails.paymentHistory.map((pay) => (
                      <tr key={pay.paymentId}>
                        <td style={{ fontWeight: 700 }}>{pay.receiptNumber}</td>
                        <td>{pay.transactionReference}</td>
                        <td>#{pay.installmentNumber}</td>
                        <td style={{ whiteSpace: 'nowrap' }}>{formatDate(pay.paymentDate)}</td>
                        <td>{formatCurrency(pay.premiumPaid)}</td>
                        <td>{formatCurrency(pay.penaltyPaid)}</td>
                        <td style={{ fontWeight: 700, color: '#166534' }}>{formatCurrency(pay.totalPaid)}</td>
                        <td>{pay.paymentMethod}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      )}
    </div>
  );
}
