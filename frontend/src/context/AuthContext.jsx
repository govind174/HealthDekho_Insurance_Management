import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import apiClient from '../api/client';

const AuthContext = createContext(null);

function readStoredCustomer() {
  const raw = localStorage.getItem('hd_customer') || sessionStorage.getItem('hd_customer');
  if (!raw) return null;
  try {
    return JSON.parse(raw);
  } catch {
    return null;
  }
}

function readStoredToken() {
  return localStorage.getItem('hd_token') || sessionStorage.getItem('hd_token') || null;
}

export function AuthProvider({ children }) {
  const [token, setToken] = useState(readStoredToken);
  const [customer, setCustomer] = useState(readStoredCustomer);
  const [loading, setLoading] = useState(false);

  const persistSession = useCallback((authData, remember = true) => {
    localStorage.removeItem('hd_token');
    localStorage.removeItem('hd_customer');
    sessionStorage.removeItem('hd_token');
    sessionStorage.removeItem('hd_customer');

    const storage = remember ? localStorage : sessionStorage;
    storage.setItem('hd_token', authData.token);
    storage.setItem('hd_customer', JSON.stringify(authData.customer));
    setToken(authData.token);
    setCustomer(authData.customer);
  }, []);

  const logout = useCallback(() => {
    localStorage.removeItem('hd_token');
    localStorage.removeItem('hd_customer');
    sessionStorage.removeItem('hd_token');
    sessionStorage.removeItem('hd_customer');
    setToken(null);
    setCustomer(null);
  }, []);

  const refreshProfile = useCallback(async () => {
    if (!token) return;
    setLoading(true);
    try {
      const res = await apiClient.get('/auth/me');
      setCustomer(res.data);
      const storage = localStorage.getItem('hd_token') ? localStorage : sessionStorage;
      storage.setItem('hd_customer', JSON.stringify(res.data));
    } catch {
      // handled by interceptor if 401
    } finally {
      setLoading(false);
    }
  }, [token]);

  useEffect(() => {
    if (token && !customer) {
      refreshProfile();
    }
  }, [token, customer, refreshProfile]);

  return (
    <AuthContext.Provider
      value={{
        token,
        customer,
        isAuthenticated: Boolean(token),
        loading,
        persistSession,
        logout,
        refreshProfile,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return ctx;
}
