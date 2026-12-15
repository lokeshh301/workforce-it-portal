import axios from 'axios';

const axiosClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api/v1',
  headers: {
    'Content-Type': 'application/json'
  }
});

axiosClient.interceptors.request.use(
  (config) => {
    const authData = localStorage.getItem('portal_auth');
    if (authData) {
      const parsed = JSON.parse(authData);
      if (parsed?.accessToken) {
        config.headers.Authorization = `Bearer ${parsed.accessToken}`;
      }
      if (parsed?.tenantId) {
        config.headers['X-Tenant-ID'] = parsed.tenantId;
      }
    }
    return config;
  },
  (error) => Promise.reject(error)
);

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('portal_auth');
      window.location.href = '/login';
    }
    return Promise.reject(error);
  }
);

export default axiosClient;