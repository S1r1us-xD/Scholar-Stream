import React, { useEffect, useState } from 'react';
import { Card, Avatar, Tag, Typography, Button, List, Empty, Spin, Statistic, Row, Col, Divider, Space, message, Modal, Form, Input, Upload } from 'antd';
import { Link } from 'react-router-dom';
import axios from 'axios';
import { useSelector } from 'react-redux';
import { categoryLabel } from '../utils/category';

const { Title, Text } = Typography;

const readJson = (key, fallback) => {
  try {
    return JSON.parse(localStorage.getItem(key) || fallback);
  } catch (e) {
    return fallback;
  }
};

const Profile = () => {
  const auth = useSelector((s) => (s && s.auth) || {});
  const authUser = auth.user;
  const username =
    (typeof authUser === 'string' && authUser) ||
    auth.username ||
    localStorage.getItem('username') ||
    'guest';
  const role = auth.role || localStorage.getItem('role') || 'ROLE_USER';
  const [papers, setPapers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [me, setMe] = useState(null);
  const [applyOpen, setApplyOpen] = useState(false);
  const [applySubmitting, setApplySubmitting] = useState(false);
  const [proofFile, setProofFile] = useState(null);
  const [applyForm] = Form.useForm();
  // Phase 3D: owner-only profile editing (bio) — the recipient is resolved
  // from the JWT, so only the owner can ever save their own profile.
  const [bio, setBio] = useState('');
  const [bioSaving, setBioSaving] = useState(false);

  const profiles = readJson('userProfiles', '{}');
  const profile = profiles[String(username).toLowerCase()] || {};
  const reviewerStatus = me ? me.reviewerRequestStatus || 'NONE' : null;

  useEffect(() => {
    let mounted = true;
    const load = async () => {
      try {
        const res = await axios.get('/api/papers');
        const data = Array.isArray(res && res.data) ? res.data : [];
        if (mounted) setPapers(data.filter((p) => p.author === username));
      } catch (err) {
        if (mounted) setPapers([]);
      } finally {
        if (mounted) setLoading(false);
      }
    };
    load();
    return () => {
      mounted = false;
    };
  }, [username]);

  // Load the real profile (role + reviewer application status) from the backend.
  useEffect(() => {
    let mounted = true;
    axios
      .get('/users/me')
      .then((res) => {
        if (mounted && res.data) {
          setMe(res.data);
          if (typeof res.data.bio === 'string') setBio(res.data.bio);
          // Keep the cached role in sync with the real backend role.
          if (res.data.role) {
            localStorage.setItem('role', res.data.role);
          }
        }
      })
      .catch(() => {});
    return () => {
      mounted = false;
    };
  }, []);

  const openApply = () => {
    applyForm.resetFields();
    setProofFile(null);
    setApplyOpen(true);
  };

  // Submits the professional application: motivation + experience are
  // mandatory (enforced here and by the backend); the proof document is
  // optional and stored for Admin evaluation only.
  const submitApplication = async () => {
    let values;
    try {
      values = await applyForm.validateFields();
    } catch (validationErr) {
      return; // field errors are shown inline
    }
    setApplySubmitting(true);
    try {
      const formData = new FormData();
      formData.append('motivation', values.reviewerMotivation || '');
      formData.append('experience', values.reviewerExperience || '');
      formData.append('expertise', values.reviewerExpertise || '');
      if (proofFile) {
        formData.append('proofFile', proofFile);
      }
      const res = await axios.post('/users/reviewer-application', formData);
      message.success((res.data && res.data.message) || 'Reviewer application submitted!');
      setApplyOpen(false);
      const refreshed = await axios.get('/users/me');
      if (refreshed.data) setMe(refreshed.data);
    } catch (err) {
      message.error((err.response?.data && err.response.data.message) || 'Failed to submit application');
    } finally {
      setApplySubmitting(false);
    }
  };

  const saveBio = async () => {
    setBioSaving(true);
    try {
      await axios.put('/users/me/bio', { bio: bio });
      message.success('Profile updated');
    } catch (err) {
      message.error((err.response?.data && err.response.data.message) || 'Failed to update profile');
    } finally {
      setBioSaving(false);
    }
  };

  return (
    <div className='ss-page ss-narrow'>
      <Card className='ss-card'>
        <div className='ss-center'>
          <Avatar size={72} className='ss-avatar'>
            {String(username).charAt(0).toUpperCase()}
          </Avatar>
          <Title level={3} style={{ marginTop: 12, marginBottom: 2 }}>{username}</Title>
          {profile.fullName ? <Text className='ss-muted'>{profile.fullName}</Text> : null}
          <div style={{ marginTop: 8 }}>
            <Tag className={role === 'ROLE_ADMIN' ? 'ss-tag-warn' : role === 'ROLE_REVIEWER' ? 'ss-tag-teal' : 'ss-tag'}>
              {role}
            </Tag>
          </div>
        </div>
        <Divider />
        <Row gutter={16}>
          <Col span={12}>
            <Statistic title='My Papers' value={papers.length} />
          </Col>
          <Col span={12}>
            <Statistic title='Role' value={role.replace('ROLE_', '') || 'USER'} />
          </Col>
        </Row>
        <Divider />
        {role === 'ROLE_USER' ? (
          <div className='ss-reviewer-box'>
            <Title level={5} style={{ marginTop: 0 }}>Reviewer Program</Title>
            <Text className='ss-muted'>
              Reviewers approve or reject uploaded papers. Applying requires your motivation,
              experience and (optionally) a proof document — an Admin evaluates every application
              before granting the Reviewer role.
            </Text>
            <div style={{ marginTop: 10 }}>
              {reviewerStatus === 'PENDING' ? (
                <Tag className='ss-tag-warn'>Application PENDING</Tag>
              ) : reviewerStatus === 'APPROVED' ? (
                <Tag className='ss-tag'>Application APPROVED</Tag>
              ) : reviewerStatus === 'REJECTED' ? (
                <Space direction='vertical'>
                  <Tag className='ss-tag-warn'>Application REJECTED</Tag>
                  <Button type='primary' onClick={openApply}>
                    Apply Again
                  </Button>
                </Space>
              ) : (
                <Button type='primary' onClick={openApply} loading={!me}>
                  Apply for Reviewer Role
                </Button>
              )}
            </div>
          </div>
        ) : null}
        <Divider />
        <Title level={5}>About me</Title>
        <Input.TextArea
          rows={3}
          maxLength={600}
          placeholder='Tell other readers about yourself — research interests, background…'
          value={bio}
          onChange={(e) => setBio(e.target.value)}
        />
        <div style={{ marginTop: 8 }}>
          <Button size='small' onClick={saveBio} loading={bioSaving}>Save About</Button>
        </div>
        <Divider />
        <Title level={5}>My Publications</Title>
        {loading ? (
          <Spin />
        ) : papers.length === 0 ? (
          <Empty description='You have not uploaded any papers yet.' />
        ) : (
          <List
            dataSource={papers}
            renderItem={(p) => (
              <List.Item key={p.id} className='ss-paper-item'>
                <List.Item.Meta
                  title={<Link to={'/papers/' + p.id}>{p.title}</Link>}
                  description={<Tag className='ss-tag'>{categoryLabel(p.category)}</Tag>}
                />
              </List.Item>
            )}
          />
        )}
        <Divider />
        <Space wrap>
          <Link to='/upload'><Button type='primary'>Upload New Paper</Button></Link>
          <Link to='/papers'><Button>Browse Repository</Button></Link>
        </Space>
      </Card>

      <Modal
        title='Reviewer Application'
        open={applyOpen}
        onCancel={() => setApplyOpen(false)}
        onOk={submitApplication}
        confirmLoading={applySubmitting}
        okText='Submit Application'
      >
        <Text className='ss-muted'>
          An Admin evaluates every application. Explain professionally why you need reviewer access.
        </Text>
        <Form form={applyForm} layout='vertical' style={{ marginTop: 12 }}>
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
              placeholder='Degrees, positions, publications, prior reviewing experience…'
            />
          </Form.Item>
          <Form.Item
            label='Proof of qualifications (optional)'
            extra='PDF/DOC/image, max 5 MB — visible to Admins only.'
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
        </Form>
      </Modal>
    </div>
  );
};

export default Profile;
