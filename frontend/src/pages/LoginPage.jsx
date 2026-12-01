import React, { useState } from 'react';
import { useNavigate, Navigate } from 'react-router-dom';
import {
  HeartHandshake,
  ShieldCheck,
  Sparkles,
  CreditCard,
  HeartPulse,
  Eye,
  EyeOff,
  ArrowRight,
  Lock,
  AlertCircle,
} from 'lucide-react';
import apiClient, { extractApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';

export default function LoginPage() {
  const { isAuthenticated, persistSession } = useAuth();
  const navigate = useNavigate();

  const [mode, setMode] = useState('login'); // 'login' | 'register'
  const [showPassword, setShowPassword] = useState(false);
  const [rememberMe, setRememberMe] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});

  const [loginForm, setLoginForm] = useState({ email: '', password: '' });
  const [registerForm, setRegisterForm] = useState({
    customerName: '',
    dateOfBirth: '',
    email: '',
    password: '',
    phoneNumber: '',
    address: '',
  });

  if (isAuthenticated) {
    return <Navigate to="/dashboard" replace />;
  }

  const validateLogin = () => {
    const errs = {};
    if (!loginForm.email.trim()) {
      errs.email = 'Email address is required';
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(loginForm.email.trim())) {
      errs.email = 'Please enter a valid email address';
    }
    if (!loginForm.password) {
      errs.password = 'Password is required';
    }
    setFieldErrors(errs);
    return Object.keys(errs).length === 0;
  };

  const validateRegister = () => {
    const errs = {};
    if (!registerForm.customerName.trim()) errs.customerName = 'Full name is required';
    if (!registerForm.dateOfBirth) {
      errs.dateOfBirth = 'Date of birth is required';
    } else if (new Date(registerForm.dateOfBirth) > new Date()) {
      errs.dateOfBirth = 'Date of birth cannot be in the future';
    }
    if (!registerForm.email.trim()) errs.email = 'Email address is required';
    if (!registerForm.password.trim()) {
      errs.password = 'Shared customer password is required';
    }
    if (!registerForm.phoneNumber.trim()) errs.phoneNumber = 'Phone number is required';
    setFieldErrors(errs);
    return Object.keys(errs).length === 0;
  };

  const handleLoginSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (!validateLogin()) return;

    setSubmitting(true);
    try {
      const res = await apiClient.post('/auth/login', {
        email: loginForm.email.trim(),
        password: loginForm.password,
      });
      persistSession(res.data, rememberMe);
      navigate('/dashboard');
    } catch (err) {
      const parsed = extractApiError(err, 'Invalid email or password.');
      setError(parsed.message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleRegisterSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (!validateRegister()) return;

    setSubmitting(true);
    try {
      const res = await apiClient.post('/auth/register', {
        ...registerForm,
        customerName: registerForm.customerName.trim(),
        email: registerForm.email.trim(),
        phoneNumber: registerForm.phoneNumber.trim(),
        address: registerForm.address.trim() || null,
      });
      persistSession(res.data, true);
      navigate('/dashboard');
    } catch (err) {
      const parsed = extractApiError(err, 'Registration failed. Please verify your details.');
      setError(parsed.message);
      if (parsed.fieldErrors) setFieldErrors(parsed.fieldErrors);
    } finally {
      setSubmitting(false);
    }
  };

  const fillDemoCustomer = (email) => {
    setMode('login');
    setError('');
    setFieldErrors({});
    setLoginForm({ email, password: '' });
  };

  return (
    <div className="auth-page">
      <nav className="auth-navbar">
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          <div
            style={{
              width: 36,
              height: 36,
              borderRadius: 10,
              background: 'linear-gradient(135deg, #6d28d9, #7c3aed)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <HeartHandshake size={20} color="#fff" />
          </div>
          <div>
            <div style={{ fontWeight: 800, fontSize: '1.1rem', color: '#1e1b4b' }}>HealthDekho</div>
            <div style={{ fontSize: '0.7rem', color: '#64748b' }}>Insure Today, Live Brighter Tomorrow</div>
          </div>
        </div>

        <div className="auth-nav-links">
          <span>Products</span>
          <span>Why HealthDekho</span>
          <span style={{ color: '#94a3b8' }}>Claims (Coming Soon)</span>
          <button
            type="button"
            className="btn btn-outline btn-sm"
            onClick={() => {
              setMode(mode === 'login' ? 'register' : 'login');
              setError('');
              setFieldErrors({});
            }}
          >
            {mode === 'login' ? 'New to HealthDekho? Sign Up' : 'Already have an account? Sign In'}
          </button>
        </div>
      </nav>

      <main className="auth-main">
        <section className="auth-hero">
          <h1>
            Your Health.
            <br />
            Your Tomorrow.
            <br />
            <span>Our Commitment.</span>
          </h1>
          <p style={{ marginTop: 14, color: '#475569', fontSize: '1rem', maxWidth: 520 }}>
            Simple. Secure. Smarter Insurance. Manage your policies, calculate premiums transparently,
            pay installments effortlessly, and get AI-assisted product recommendations.
          </p>

          <div className="auth-features">
            <div className="auth-feature-item">
              <ShieldCheck size={22} color="#6d28d9" style={{ flexShrink: 0, marginTop: 2 }} />
              <div>
                <div style={{ fontWeight: 700, fontSize: '0.88rem' }}>Trusted Protection</div>
                <div style={{ fontSize: '0.77rem', color: '#64748b' }}>
                  Comprehensive health, life, and motor plans tailored for your family.
                </div>
              </div>
            </div>
            <div className="auth-feature-item">
              <Sparkles size={22} color="#6d28d9" style={{ flexShrink: 0, marginTop: 2 }} />
              <div>
                <div style={{ fontWeight: 700, fontSize: '0.88rem' }}>AI Recommendations</div>
                <div style={{ fontSize: '0.77rem', color: '#64748b' }}>
                  Spring AI + AWS Bedrock suggestions grounded in eligible catalog plans.
                </div>
              </div>
            </div>
            <div className="auth-feature-item">
              <CreditCard size={22} color="#6d28d9" style={{ flexShrink: 0, marginTop: 2 }} />
              <div>
                <div style={{ fontWeight: 700, fontSize: '0.88rem' }}>Easy Premium Tracking</div>
                <div style={{ fontSize: '0.77rem', color: '#64748b' }}>
                  View installment schedules, partial payments, and instant receipts.
                </div>
              </div>
            </div>
            <div className="auth-feature-item">
              <HeartPulse size={22} color="#6d28d9" style={{ flexShrink: 0, marginTop: 2 }} />
              <div>
                <div style={{ fontWeight: 700, fontSize: '0.88rem' }}>A Healthier Tomorrow</div>
                <div style={{ fontSize: '0.77rem', color: '#64748b' }}>
                  Real-time policy search and automated maturity calculations.
                </div>
              </div>
            </div>
          </div>

          <div
            style={{
              marginTop: 20,
              padding: '12px 16px',
              background: '#fff',
              borderRadius: 12,
              border: '1px solid #e6e0f8',
              fontSize: '0.8rem',
            }}
          >
            <div style={{ fontWeight: 700, color: '#4c1d95', marginBottom: 6 }}>
              Demo Customer Accounts
            </div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              <button type="button" className="btn btn-outline btn-sm" onClick={() => fillDemoCustomer('rahul@gmail.com')}>
                Rahul Sharma (rahul@gmail.com)
              </button>
              <button type="button" className="btn btn-outline btn-sm" onClick={() => fillDemoCustomer('priya@gmail.com')}>
                Priya Verma (priya@gmail.com)
              </button>
              <button type="button" className="btn btn-outline btn-sm" onClick={() => fillDemoCustomer('neha@gmail.com')}>
                Neha Singh (0 policies)
              </button>
            </div>
          </div>
        </section>

        <section className="auth-card">
          {mode === 'login' ? (
            <>
              <h2 style={{ fontSize: '1.35rem', fontWeight: 800 }}>Welcome Back</h2>
              <p style={{ fontSize: '0.85rem', color: '#64748b', marginBottom: 18 }}>
                Sign in to your HealthDekho account
              </p>

              {error && (
                <div className="alert alert-error" role="alert">
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                    <AlertCircle size={17} />
                    <span>{error}</span>
                  </div>
                </div>
              )}

              <form onSubmit={handleLoginSubmit} noValidate>
                <div className="form-group" style={{ marginBottom: 14 }}>
                  <label className="form-label" htmlFor="login-email">
                    Email address *
                  </label>
                  <input
                    id="login-email"
                    type="email"
                    className="form-control"
                    placeholder="Enter your email address"
                    value={loginForm.email}
                    onChange={(e) => setLoginForm({ ...loginForm, email: e.target.value })}
                  />
                  {fieldErrors.email && <span className="field-error">{fieldErrors.email}</span>}
                </div>

                <div className="form-group" style={{ marginBottom: 14 }}>
                  <label className="form-label" htmlFor="login-password">
                    Password *
                  </label>
                  <div style={{ position: 'relative' }}>
                    <input
                      id="login-password"
                      type={showPassword ? 'text' : 'password'}
                      className="form-control"
                      style={{ width: '100%', paddingRight: 40 }}
                      placeholder="Enter your password"
                      value={loginForm.password}
                      onChange={(e) => setLoginForm({ ...loginForm, password: e.target.value })}
                    />
                    <button
                      type="button"
                      onClick={() => setShowPassword(!showPassword)}
                      style={{
                        position: 'absolute',
                        right: 10,
                        top: '50%',
                        transform: 'translateY(-50%)',
                        border: 'none',
                        background: 'transparent',
                        cursor: 'pointer',
                        color: '#64748b',
                      }}
                      aria-label="Toggle password visibility"
                    >
                      {showPassword ? <EyeOff size={17} /> : <Eye size={17} />}
                    </button>
                  </div>
                  {fieldErrors.password && <span className="field-error">{fieldErrors.password}</span>}
                </div>

                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 18 }}>
                  <label style={{ display: 'flex', alignItems: 'center', gap: 7, fontSize: '0.82rem', cursor: 'pointer' }}>
                    <input
                      type="checkbox"
                      checked={rememberMe}
                      onChange={(e) => setRememberMe(e.target.checked)}
                    />
                    Remember me
                  </label>
                </div>

                <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={submitting}>
                  <span>{submitting ? 'Signing In...' : 'Sign In'}</span>
                  <ArrowRight size={16} />
                </button>
              </form>

              <div style={{ textAlign: 'center', margin: '14px 0', fontSize: '0.78rem', color: '#94a3b8' }}>or</div>

              <button
                type="button"
                className="btn btn-outline"
                style={{ width: '100%' }}
                onClick={() => {
                  setMode('register');
                  setError('');
                  setFieldErrors({});
                }}
              >
                Create an Account
              </button>
            </>
          ) : (
            <>
              <h2 style={{ fontSize: '1.35rem', fontWeight: 800 }}>Create Account</h2>
              <p style={{ fontSize: '0.85rem', color: '#64748b', marginBottom: 16 }}>
                Register as a new HealthDekho customer
              </p>

              {error && (
                <div className="alert alert-error" role="alert">
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                    <AlertCircle size={17} />
                    <span>{error}</span>
                  </div>
                </div>
              )}

              <form onSubmit={handleRegisterSubmit} noValidate>
                <div className="form-group" style={{ marginBottom: 10 }}>
                  <label className="form-label">Full Name *</label>
                  <input
                    type="text"
                    className="form-control"
                    placeholder="e.g. Aarav Sharma"
                    value={registerForm.customerName}
                    onChange={(e) => setRegisterForm({ ...registerForm, customerName: e.target.value })}
                  />
                  {fieldErrors.customerName && <span className="field-error">{fieldErrors.customerName}</span>}
                </div>

                <div className="form-grid" style={{ gridTemplateColumns: '1fr 1fr', marginBottom: 10 }}>
                  <div className="form-group">
                    <label className="form-label">Date of Birth *</label>
                    <input
                      type="date"
                      className="form-control"
                      value={registerForm.dateOfBirth}
                      onChange={(e) => setRegisterForm({ ...registerForm, dateOfBirth: e.target.value })}
                    />
                    {fieldErrors.dateOfBirth && <span className="field-error">{fieldErrors.dateOfBirth}</span>}
                  </div>
                  <div className="form-group">
                    <label className="form-label">Phone Number *</label>
                    <input
                      type="text"
                      className="form-control"
                      placeholder="9876543210"
                      value={registerForm.phoneNumber}
                      onChange={(e) => setRegisterForm({ ...registerForm, phoneNumber: e.target.value })}
                    />
                    {fieldErrors.phoneNumber && <span className="field-error">{fieldErrors.phoneNumber}</span>}
                  </div>
                </div>

                <div className="form-group" style={{ marginBottom: 10 }}>
                  <label className="form-label">Email Address *</label>
                  <input
                    type="email"
                    className="form-control"
                    placeholder="name@example.com"
                    value={registerForm.email}
                    onChange={(e) => setRegisterForm({ ...registerForm, email: e.target.value })}
                  />
                  {fieldErrors.email && <span className="field-error">{fieldErrors.email}</span>}
                </div>

                <div className="form-group" style={{ marginBottom: 10 }}>
                  <label className="form-label">Shared customer password *</label>
                  <input
                    type="password"
                    className="form-control"
                    placeholder="Enter the shared customer password"
                    value={registerForm.password}
                    onChange={(e) => setRegisterForm({ ...registerForm, password: e.target.value })}
                  />
                  {fieldErrors.password && <span className="field-error">{fieldErrors.password}</span>}
                </div>

                <div className="form-group" style={{ marginBottom: 14 }}>
                  <label className="form-label">Address</label>
                  <input
                    type="text"
                    className="form-control"
                    placeholder="City / Address"
                    value={registerForm.address}
                    onChange={(e) => setRegisterForm({ ...registerForm, address: e.target.value })}
                  />
                </div>

                <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={submitting}>
                  <span>{submitting ? 'Creating Account...' : 'Create Account'}</span>
                  <ArrowRight size={16} />
                </button>
              </form>

              <button
                type="button"
                className="btn btn-outline"
                style={{ width: '100%', marginTop: 10 }}
                onClick={() => {
                  setMode('login');
                  setError('');
                  setFieldErrors({});
                }}
              >
                Back to Sign In
              </button>
            </>
          )}

          <div
            style={{
              marginTop: 16,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              gap: 6,
              fontSize: '0.75rem',
              color: '#64748b',
            }}
          >
            <Lock size={13} />
            <span>Your information is encrypted and secured with Spring Security JWT</span>
          </div>
        </section>
      </main>

      <footer className="auth-footer">
        <span>HealthDekho • Insurance Management System</span>
        <span>© 2026 HealthDekho. All rights reserved.</span>
      </footer>
    </div>
  );
}
