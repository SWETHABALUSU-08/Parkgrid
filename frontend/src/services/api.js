import axios from 'axios';
// The Nginx container proxies /api requests to the deployed API Gateway.
const api = axios.create({ baseURL: '/' });
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('parkgrid_token');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});
export default api;
