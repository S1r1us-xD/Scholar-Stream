import { createSlice } from '@reduxjs/toolkit';

const authSlice = createSlice({
  name: 'auth',
  initialState: {
    user: null,
    token: localStorage.getItem('token') || null,
    role: localStorage.getItem('role') || null,
  },
  reducers: {
    setCredentials: (state, action) => {
      const { token, role, user } = action.payload;
      state.token = token;
      state.role = role;
      state.user = user;
      if (token) {
        localStorage.setItem('token', token);
      }
      if (role) {
        localStorage.setItem('role', role);
      }
    },
    login: (state, action) => {
      const { token, role, user } = action.payload;
      state.token = token;
      state.role = role;
      state.user = user;
      if (token) {
        localStorage.setItem('token', token);
      }
      if (role) {
        localStorage.setItem('role', role);
      }
    },
    logout: (state) => {
      state.user = null;
      state.token = null;
      state.role = null;
      localStorage.removeItem('token');
      localStorage.removeItem('role');
    },
  },
});

export const { setCredentials, login, logout } = authSlice.actions;
export default authSlice.reducer;
