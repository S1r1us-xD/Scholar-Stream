import React from 'react';
import './App.css';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { Provider } from 'react-redux';
import store from './store';
import MainLayout from './layout/MainLayout';
import Login from './pages/Login';
import PaperList from './pages/PaperList';
import PaperForm from './pages/UploadPaper';
import Home from './pages/Home';
import Register from './pages/Register';
import PaperDetails from './pages/PaperDetails';
import Profile from './pages/Profile';
import PublicProfile from './pages/PublicProfile';
import AdminDashboard from './pages/AdminDashboard';
import ReviewDashboard from './pages/ReviewDashboard';

const ProtectedRoute = ({ children }) => {
  const token = localStorage.getItem('token');
  if (!token) {
    return <Navigate to='/register' replace />;
  }
  return children;
};

const PublicRoute = ({ children }) => {
  const token = localStorage.getItem('token');
  if (token) {
    return <Navigate to='/papers' replace />;
  }
  return children;
};

function App() {
  return (
    <Provider store={store}>
      <Router>
        <MainLayout>
          <Routes>
            <Route path='/' element={<Navigate to='/register' replace />} />
            <Route path='/login' element={<PublicRoute><Login /></PublicRoute>} />
            <Route path='/register' element={<PublicRoute><Register /></PublicRoute>} />
            <Route path='/home' element={<ProtectedRoute><Home /></ProtectedRoute>} />
            <Route path='/papers' element={<ProtectedRoute><PaperList /></ProtectedRoute>} />
            <Route path='/papers/:id' element={<ProtectedRoute><PaperDetails /></ProtectedRoute>} />
            <Route path='/upload' element={<ProtectedRoute><PaperForm /></ProtectedRoute>} />
            <Route path='/profile' element={<ProtectedRoute><Profile /></ProtectedRoute>} />
            <Route path='/profile/:userId' element={<ProtectedRoute><PublicProfile /></ProtectedRoute>} />
            <Route path='/admin' element={<ProtectedRoute><AdminDashboard /></ProtectedRoute>} />
            <Route path='/review' element={<ProtectedRoute><ReviewDashboard /></ProtectedRoute>} />
            <Route path='*' element={<Navigate to='/register' replace />} />
          </Routes>
        </MainLayout>
      </Router>
    </Provider>
  );
}

export default App;
