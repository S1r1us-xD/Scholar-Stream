import React, { useState } from 'react';
import { Card, Form, Input, Button, message } from 'antd';
import { MailOutlined, LockOutlined } from '@ant-design/icons';
import { Link } from 'react-router-dom';
import axios from 'axios';
import { useDispatch } from 'react-redux';
import { setCredentials } from '../store/authSlice';

const Login = () => {
  const [loading, setLoading] = useState(false);
  const [feedback, setFeedback] = useState(null);
  const dispatch = useDispatch();

  const handleLogin = async (values) => {
    setLoading(true);
    setFeedback(null);
    const identifier = (values.username || '').trim();
    try {
      const response = await axios.post('/auth/login', {
        username: identifier,
        email: identifier,
        password: values.password,
      });
      const data = (response && response.data) || {};
      const token = data.token;
      // The backend returns the account's REAL role and username — no guessing.
      const role = data.role || 'ROLE_USER';
      const accountUsername = data.username || identifier;
      localStorage.setItem('token', token);
      localStorage.setItem('role', role);
      localStorage.setItem('username', accountUsername);
      axios.defaults.headers.common['Authorization'] = 'Bearer ' + token;
      dispatch(setCredentials({ token: token, role: role, user: { username: accountUsername } }));
      setFeedback({ type: 'success', text: 'Login successful! Redirecting you now...' });
      message.success('Login successful');
      setTimeout(() => {
        window.location.href = role === 'ROLE_ADMIN' ? '/admin' : '/papers';
      }, 800);
    } catch (error) {
      // Wrong email/username or password (and any other rejection) — say so
      // honestly instead of blaming a "server error".
      setFeedback({ type: 'error', text: 'Login failed. Please check your credentials.' });
      message.error('Login failed. Please check your credentials.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className='ss-auth-shell'>
      <div className='ss-auth-brand'>
        <div className='ss-auth-brand-inner'>
          <img src='/logo.png' alt='' className='ss-auth-brand-logo' />
          <div className='ss-auth-brand-name'><span className='ss-name-gold'>Scholar</span><span className='ss-name-tint'>Stream</span></div>
          <p className='ss-auth-brand-tagline'>Upload, discover, and review academic papers</p>
        </div>
      </div>
      <div className='ss-auth-panel'>
      <Card className='ss-card ss-auth-card'>
        <h1 className='ss-auth-title'>Login</h1>
        <p className='ss-auth-note'>Use your email or username together with your password.</p>
        {feedback ? (
          <div className={'ss-inline-msg ' + (feedback.type === 'success' ? 'ss-msg-success' : 'ss-msg-error')}>
            {feedback.text}
          </div>
        ) : null}
        <Form layout='vertical' onFinish={handleLogin}>
          <Form.Item
            name='username'
            label='Email or Username'
            rules={[{ required: true, message: 'Please input your email or username!' }]}
          >
            <Input
              prefix={<MailOutlined />}
              placeholder='username'
              data-testid='username-input'
            />
          </Form.Item>
          <Form.Item
            name='password'
            label='Password'
            rules={[{ required: true, message: 'Please input your password!' }]}
          >
            <Input.Password
              prefix={<LockOutlined />}
              placeholder='password'
              data-testid='password-input'
            />
          </Form.Item>
          <Form.Item>
            <Button type='primary' htmlType='submit' loading={loading} block>
              Login
            </Button>
          </Form.Item>
        </Form>
        <p className='ss-alt-action'>
          New user? <Link to='/register'>Create an account</Link>
        </p>
      </Card>
      </div>
    </div>
  );
};

export default Login;
