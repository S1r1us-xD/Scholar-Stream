import '@ant-design/v5-patch-for-react-19';
import React from 'react';
import ReactDOM from 'react-dom/client';
import './index.css';
import App from './App';
import axios from 'axios';

// Apply the saved day/night theme before the first paint to avoid a flash
const savedTheme = localStorage.getItem('ssTheme') || 'light';
document.documentElement.setAttribute('data-theme', savedTheme);

// Attach the JWT token to EVERY api request so the user stays logged in
// across all pages and refreshes. Without this the backend rejects every
// protected call with 401 and the user gets logged out.
axios.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) {
    config.headers = config.headers || {};
    config.headers.Authorization = 'Bearer ' + token;
  }
  return config;
});

const root = ReactDOM.createRoot(document.getElementById('root'));
root.render(
  <React.StrictMode>
    <App />
  </React.StrictMode>
);
