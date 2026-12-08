import { configureStore } from '@reduxjs/toolkit';
import authReducer from './authSlice';
import paperReducer from './paperSlice';

const store = configureStore({
  reducer: {
    auth: authReducer,
    paper: paperReducer,
  },
});

export default store;
