import React, { useState } from 'react';
import { Card, Form, Input, Button, Typography, message, Select, Upload } from 'antd';
import { UserOutlined, MailOutlined, LockOutlined } from '@ant-design/icons';
import { useNavigate } from 'react-router-dom';
import axios from 'axios';

const { Title, Text } = Typography;

const Register = () => {
  const navigate = useNavigate();
  const [submitting, setSubmitting] = useState(false);
  const [applyReviewer, setApplyReviewer] = useState(false);
  const [proofFile, setProofFile] = useState(null);
  const [feedback, setFeedback] = useState(null);

  const onFinish = async (values) => {
    const username = (values.username || '').trim();
    const email = (values.email || '').trim();

    if (username.toLowerCase() === 'admin@gmail.com' || email.toLowerCase() === 'admin@gmail.com') {
      setFeedback({ type: 'error', text: 'Registration failed. admin@gmail.com is reserved for the Administrator.' });
      message.error('admin@gmail.com is reserved for the Administrator and cannot be registered.');
      return;
    }

    setSubmitting(true);
    setFeedback(null);
    try {
      // Multipart submission: carries the account fields, the optional role
      // selection and (when applying) the reviewer application details plus
      // the optional proof document for the Admin to evaluate.
      const formData = new FormData();
      formData.append('fullName', values.fullName);
      formData.append('username', username);
      formData.append('email', email);
      formData.append('password', values.password);
      formData.append('role', values.role || 'USER');
      if (applyReviewer) {
        formData.append('applyReviewer', 'true');
        formData.append('reviewerExpertise', values.reviewerExpertise || '');
        formData.append('reviewerMotivation', values.reviewerMotivation || '');
        formData.append('reviewerExperience', values.reviewerExperience || '');
        if (proofFile) {
          formData.append('proofFile', proofFile);
        }
      }
      await axios.post('/auth/register', formData);

      try {
        const profiles = JSON.parse(localStorage.getItem('userProfiles') || '{}');
        profiles[username.toLowerCase()] = { fullName: values.fullName, email: email };
        profiles[email.toLowerCase()] = { fullName: values.fullName, email: email };
        localStorage.setItem('userProfiles', JSON.stringify(profiles));

        if (applyReviewer) {
          const requests = JSON.parse(localStorage.getItem('reviewerRequests') || '[]');
          requests.push({
            username: username,
            email: email,
            fullName: values.fullName,
            status: 'PENDING',
            appliedAt: new Date().toISOString(),
          });
          localStorage.setItem('reviewerRequests', JSON.stringify(requests));
        }
      } catch (storageError) {
        /* ignore storage issues */
      }

      const chosenRole = values.role === 'AUTHOR' ? 'Author' : 'User';
      setProofFile(null);
      setFeedback({
        type: 'success',
        text: applyReviewer
          ? 'Registered successfully as ' + chosenRole + '! Your reviewer application (motivation, experience and proof) was sent for Admin approval. Proceeding to login...'
          : 'Registered successfully as ' + chosenRole + '! Proceeding to login...',
      });
      message.success('Registration successful! Please login.');
      setTimeout(() => {
        navigate('/login');
      }, 900);
    } catch (err) {
      const status = err && err.response && err.response.status;
      const apiMessage = err && err.response && err.response.data && err.response.data.message;
      if (status === 409) {
        setFeedback({ type: 'error', text: 'Registration failed. ' + (apiMessage || 'Username or email is already taken, please choose another.') });
        message.error(apiMessage || 'Username or email is already taken. Please choose another.');
      } else if (status === 400) {
        setFeedback({ type: 'error', text: 'Registration failed. ' + (apiMessage || 'Please check your details and try again.') });
        message.error(apiMessage || 'Invalid details. Username: 3-20 letters/numbers/underscore. Password: min 6 characters.');
      } else if (status === 500) {
        setFeedback({ type: 'error', text: 'Registration failed. Server error, please try again later.' });
        message.error('Registration service error. Please try again later.');
      } else {
        setFeedback({ type: 'error', text: 'Registration failed. Please check your details and try again.' });
        message.error('Registration failed. Please check your details and try again.');
      }
    } finally {
      setSubmitting(false);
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
        <Title level={3} className='ss-auth-title'>Create your account</Title>
        <Text className='ss-auth-note'>
          Join as a <b>User</b> (read-only) or an <b>Author</b> (can upload and manage your own
          papers). If you skip the role field you get a User account. Want to review papers? Choose
          the reviewer option below — you will fill in a short professional application (motivation,
          experience and optional proof) for an Admin to evaluate.
        </Text>
        {feedback ? (
          <div className={'ss-inline-msg ' + (feedback.type === 'success' ? 'ss-msg-success' : 'ss-msg-error')}>
            {feedback.text}
          </div>
        ) : null}
        <Form layout='vertical' onFinish={onFinish} initialValues={{ role: 'USER' }}>
          <Form.Item
            label='Full Name'
            name='fullName'
            rules={[
              { required: true, message: 'Please enter your full name' },
              { pattern: /^[A-Za-z .]+$/, message: 'Only letters, spaces and dots allowed' },
            ]}
          >
            <Input prefix={<UserOutlined />} placeholder='Your full name' />
          </Form.Item>
          <Form.Item
            label='Username'
            name='username'
            rules={[
              { required: true, message: 'Please choose a username' },
              { pattern: /^[A-Za-z0-9_]{3,20}$/, message: '3-20 characters: letters, numbers, underscore' },
            ]}
          >
            <Input prefix={<UserOutlined />} placeholder='username' />
          </Form.Item>
          <Form.Item
            label='Email'
            name='email'
            rules={[
              { required: true, message: 'Please enter an email address' },
              { type: 'email', message: 'Please enter a valid email address' },
            ]}
          >
            <Input prefix={<MailOutlined />} placeholder='you@example.com' />
          </Form.Item>
          <Form.Item
            label='Password'
            name='password'
            rules={[
              { required: true, message: 'Please enter a password' },
              { min: 6, message: 'Password must be at least 6 characters' },
            ]}
          >
            <Input.Password
              prefix={<LockOutlined />}
              placeholder='password'
            />
          </Form.Item>
          <div className='ss-auth-group-divider' />
          <Form.Item
            label='Register as (optional)'
            name='role'
            extra='Defaults to User. Authors can upload papers; Users have read-only access.'
          >
            <Select
              placeholder='User (default)'
              allowClear
              options={[
                { value: 'USER', label: 'User — read-only access to papers' },
                { value: 'AUTHOR', label: 'Author — can upload and manage own papers' },
              ]}
            />
          </Form.Item>
          <Form.Item>
            <Button
              block
              type={applyReviewer ? 'primary' : 'default'}
              onClick={() => setApplyReviewer(!applyReviewer)}
            >
              {applyReviewer
                ? 'Reviewer application will be sent with this account'
                : 'I want to apply for the Reviewer role (Admin approval required)'}
            </Button>
          </Form.Item>
          {applyReviewer ? (
            <div className='ss-reviewer-apply'>
              <Title level={5} style={{ marginTop: 0 }}>Reviewer Application</Title>
              <Text className='ss-muted'>
                An Admin evaluates every application before granting reviewer access. Fill this in
                professionally — you can keep using ScholarStream while they decide.
              </Text>
              <Form.Item
                label='Field of expertise'
                name='reviewerExpertise'
                rules={[{ required: true, message: 'Please list your fields of expertise' }]}
              >
                <Input placeholder='e.g. Machine Learning, NLP, Data Science' />
              </Form.Item>
              <Form.Item
                label='Why do you need reviewer access?'
                name='reviewerMotivation'
                rules={[
                  { required: true, message: 'Please explain why you need reviewer access' },
                  { min: 30, message: 'Please write at least 30 characters' },
                ]}
              >
                <Input.TextArea
                  rows={3}
                  maxLength={1000}
                  showCount
                  placeholder='Why do you want to review papers, and how does the community benefit?'
                />
              </Form.Item>
              <Form.Item
                label='Experience & qualifications'
                name='reviewerExperience'
                rules={[
                  { required: true, message: 'Please describe your experience and qualifications' },
                  { min: 30, message: 'Please write at least 30 characters' },
                ]}
              >
                <Input.TextArea
                  rows={3}
                  maxLength={1000}
                  showCount
                  placeholder='Degrees, positions, publications, prior reviewing for conferences or journals…'
                />
              </Form.Item>
              <Form.Item
                label='Proof of qualifications (optional)'
                extra='CV, certificates or publications — PDF/DOC/image, max 5 MB. Visible to Admins only.'
              >
                <Upload
                  maxCount={1}
                  accept='.pdf,.doc,.docx,.png,.jpg,.jpeg'
                  beforeUpload={(file) => {
                    setProofFile(file);
                    return false;
                  }}
                  onRemove={() => setProofFile(null)}
                >
                  <Button>Attach proof document</Button>
                </Upload>
              </Form.Item>
            </div>
          ) : null}
          <Button type='primary' htmlType='submit' block loading={submitting}>
            Create Account
          </Button>
        </Form>
        <div className='ss-role-note'>
          <Text className='ss-muted'>
            Role rules: User by default (read-only). Author: upload and manage your own papers.
            Reviewer: application with motivation, experience and proof required — approved by an Admin.
          </Text>
        </div>
        </Card>
      </div>
    </div>
  );
};

export default Register;
