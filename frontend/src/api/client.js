import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 35000,
});

apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('hd_token') || sessionStorage.getItem('hd_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status;
    const isAuthRequest = error.config?.url?.includes('/auth/login') || error.config?.url?.includes('/auth/register');
    if (status === 401 && !isAuthRequest) {
      localStorage.removeItem('hd_token');
      localStorage.removeItem('hd_customer');
      sessionStorage.removeItem('hd_token');
      sessionStorage.removeItem('hd_customer');
      if (window.location.pathname !== '/login') {
        window.location.href = '/login';
      }
    }
    return Promise.reject(error);
  }
);

export function extractApiError(err, fallback = 'An unexpected error occurred.') {
  if (err?.response?.data) {
    const data = err.response.data;
    if (data.fieldErrors && Object.keys(data.fieldErrors).length > 0) {
      const firstMsg = Object.values(data.fieldErrors)[0];
      return {
        message: firstMsg || data.message || fallback,
        code: data.code || 'VALIDATION_ERROR',
        fieldErrors: data.fieldErrors,
        status: err.response.status,
      };
    }
    return {
      message: data.message || fallback,
      code: data.code || 'API_ERROR',
      fieldErrors: {},
      status: err.response.status,
    };
  }
  return {
    message: err?.message || fallback,
    code: 'NETWORK_ERROR',
    fieldErrors: {},
    status: 0,
  };
}

export default apiClient;
