import React, { useEffect, useState, useCallback } from 'react';
import { Card, Table, Tag, Button, Statistic, Row, Col, Typography, Spin, Tabs, Select, Space, message, Modal, Input } from 'antd';
import axios from 'axios';
import { categoryLabel } from '../utils/category';

const { Title, Text } = Typography;

const ROLE_OPTIONS = ['ROLE_USER', 'ROLE_AUTHOR', 'ROLE_REVIEWER', 'ROLE_ADMIN'];

const AdminDashboard = () => {
  const role = localStorage.getItem('role') || '';
  const [papers, setPapers] = useState([]);
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [health, setHealth] = useState('...');
  const [detailsUser, setDetailsUser] = useState(null);
  // Phase 3B: audit log tab state (Admin-only, backend-filtered).
  const [auditLogs, setAuditLogs] = useState([]);
  const [auditTotal, setAuditTotal] = useState(0);
  const [auditPage, setAuditPage] = useState(0);
  const [auditLoading, setAuditLoading] = useState(false);
  const [auditAction, setAuditAction] = useState(null);
  const [auditUser, setAuditUser] = useState('');
  const [auditFrom, setAuditFrom] = useState('');
  const [auditTo, setAuditTo] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    const [papersRes, usersRes] = await Promise.allSettled([
      axios.get('/api/papers'),
      axios.get('/admin/users'),
    ]);
    setPapers(
      papersRes.status === 'fulfilled' && Array.isArray(papersRes.value.data) ? papersRes.value.data : []
    );
    setUsers(
      usersRes.status === 'fulfilled' && Array.isArray(usersRes.value.data) ? usersRes.value.data : []
    );
    setLoading(false);
  }, []);

  useEffect(() => {
    const checkHealth = async () => {
      try {
        await axios.get('/admin/health');
        setHealth('Online');
      } catch (err) {
        setHealth('Offline');
      }
    };
    checkHealth();
    load();
  }, [load]);

  // Phase 3B: fetch one audit page with the active filters.
  const loadAudit = useCallback(async (targetPage = 0) => {
    setAuditLoading(true);
    try {
      const res = await axios.get('/admin/audit-logs', {
        params: {
          action: auditAction || undefined,
          user: auditUser || undefined,
          from: auditFrom || undefined,
          to: auditTo || undefined,
          page: targetPage,
          size: 10,
        },
      });
      setAuditLogs(Array.isArray(res.data.content) ? res.data.content : []);
      setAuditTotal(typeof res.data.totalElements === 'number' ? res.data.totalElements : 0);
      setAuditPage(targetPage);
    } catch (err) {
      setAuditLogs([]);
      setAuditTotal(0);
    } finally {
      setAuditLoading(false);
    }
  }, [auditAction, auditUser, auditFrom, auditTo]);

  const pending = users.filter((u) => u && u.reviewerRequestStatus === 'PENDING');

  const decideReviewerRequest = async (user, status) => {
    try {
      const res = await axios.put('/admin/users/' + user.id + '/reviewer-request', { status: status });
      message.success((res.data && res.data.message) || 'Done');
      load();
    } catch (err) {
      message.error((err.response?.data && err.response.data.message) || 'Failed to update reviewer application');
    }
  };

  // Opens the applicant's proof document (CV/certificates) in a new tab via
  // an authenticated blob fetch — Admins only.
  const viewProof = async (user) => {
    try {
      const res = await axios.get('/admin/users/' + user.id + '/reviewer-proof', { responseType: 'blob' });
      const type = (res.headers && res.headers['content-type']) || 'application/octet-stream';
      const url = URL.createObjectURL(new Blob([res.data], { type }));
      window.open(url, '_blank');
      setTimeout(() => URL.revokeObjectURL(url), 60000);
    } catch (err) {
      message.error('No proof document attached, or it could not be opened.');
    }
  };

  const changeRole = async (user, newRole) => {
    try {
      const res = await axios.put('/admin/users/' + user.id + '/role', { role: newRole });
      message.success((res.data && res.data.message) || 'Role updated');
      load();
    } catch (err) {
      message.error((err.response?.data && err.response.data.message) || 'Failed to change role');
    }
  };

  const removeUser = async (user) => {
    try {
      const res = await axios.delete('/admin/users/' + user.id);
      message.success((res.data && res.data.message) || 'User removed');
      load();
    } catch (err) {
      message.error((err.response?.data && err.response.data.message) || 'Failed to remove user');
    }
  };

  const handleDeletePaper = async (paperId) => {
    try {
      await axios.delete('/api/papers/' + paperId);
      message.success('Paper deleted successfully');
      load();
    } catch (err) {
      message.error('Failed to delete paper');
    }
  };

  if (role !== 'ROLE_ADMIN') {
    return (
      <div className='ss-page'>
        <Card className='ss-card'>
          <Title level={3}>Admin access required</Title>
          <Text>Please login with the administrator account to manage the repository.</Text>
        </Card>
      </div>
    );
  }

  const requestColumns = [
    { title: 'ID', dataIndex: 'id', key: 'id' },
    { title: 'Username', dataIndex: 'username', key: 'username' },
    { title: 'Full Name', dataIndex: 'fullName', key: 'fullName' },
    { title: 'Email', dataIndex: 'email', key: 'email' },
    {
      title: 'Expertise',
      dataIndex: 'reviewerExpertise',
      key: 'expertise',
      render: (t) => (t ? (
        <Text style={{ maxWidth: 160, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis', display: 'inline-block' }} title={t}>
          {t}
        </Text>
      ) : '—'),
    },
    {
      title: 'Application',
      key: 'request-details',
      render: (text, record) => (
        <Button size='small' onClick={() => setDetailsUser(record)}>
          View Details
        </Button>
      ),
    },
    {
      title: 'Actions',
      key: 'request-actions',
      render: (text, record) => (
        <Space>
          <Button type='primary' size='small' onClick={() => decideReviewerRequest(record, 'APPROVED')}>
            Approve
          </Button>
          <Button danger size='small' onClick={() => decideReviewerRequest(record, 'REJECTED')}>
            Reject
          </Button>
        </Space>
      ),
    },
  ];

  const userColumns = [
    { title: 'ID', dataIndex: 'id', key: 'id' },
    { title: 'Username', dataIndex: 'username', key: 'username' },
    { title: 'Full Name', dataIndex: 'fullName', key: 'fullName' },
    { title: 'Email', dataIndex: 'email', key: 'email' },
    {
      title: 'Role',
      dataIndex: 'role',
      key: 'role',
      render: (r) => (
        <Tag className={r === 'ROLE_ADMIN' ? 'ss-tag-warn' : r === 'ROLE_REVIEWER' ? 'ss-tag-teal' : 'ss-tag'}>
          {r}
        </Tag>
      ),
    },
    {
      title: 'Change Role',
      key: 'role-action',
      render: (text, record) => (
        <Select value={record.role} size='small' style={{ width: 150 }} onChange={(value) => changeRole(record, value)}>
          {ROLE_OPTIONS.map((r) => (
            <Select.Option key={r} value={r}>
              {r.replace('ROLE_', '')}
            </Select.Option>
          ))}
        </Select>
      ),
    },
    {
      title: 'Actions',
      key: 'user-actions',
      render: (text, record) => (
        <Button danger size='small' onClick={() => removeUser(record)}>
          Remove User
        </Button>
      ),
    },
  ];

  const paperColumns = [
    { title: 'ID', dataIndex: 'id', key: 'id' },
    { title: 'Title', dataIndex: 'title', key: 'title' },
    {
      title: 'Category',
      dataIndex: 'category',
      key: 'category',
      render: (c) => <Tag className='ss-tag'>{categoryLabel(c)}</Tag>,
    },
    { title: 'Pages', dataIndex: 'pages', key: 'pages' },
    {
      title: 'Status',
      dataIndex: 'status',
      key: 'status',
      render: (s) => <Tag className='ss-tag-warn'>{s}</Tag>,
    },
    {
      title: 'Actions',
      key: 'paper-actions',
      render: (text, record) => (
        <Button danger size='small' onClick={() => handleDeletePaper(record.id)}>
          Delete Paper
        </Button>
      ),
    },
  ];

  const items = [
    {
      key: 'requests',
      label: 'Reviewer Requests (' + pending.length + ')',
      children: (
        <Card title='Pending Reviewer Applications' className='ss-card'>
          <Table dataSource={pending} columns={requestColumns} rowKey='id' />
        </Card>
      ),
    },
    {
      key: 'users',
      label: 'Users (' + users.length + ')',
      children: (
        <Card title='All Users' className='ss-card'>
          <Table dataSource={users} columns={userColumns} rowKey='id' />
        </Card>
      ),
    },
    {
      key: 'papers',
      label: 'Papers (' + papers.length + ')',
      children: (
        <Card title='Repository Papers' className='ss-card'>
          <Table dataSource={papers} columns={paperColumns} rowKey='id' />
        </Card>
      ),
    },
    {
      key: 'audit',
      label: 'Audit Log (' + auditTotal + ')',
      children: (
        <Card title='System Audit Log' className='ss-card'>
          <p className='ss-muted' style={{ marginTop: 0 }}>
            Immutable, server-side trail of every significant action — role changes, submissions,
            reviews, revisions and deletions. Entries can never be edited or deleted.
          </p>
          <div className='ss-search-bar'>
            <span className='ss-search-label'>Filters</span>
            <Select
              showSearch
              allowClear
              placeholder='Action type...'
              style={{ width: 230 }}
              value={auditAction || undefined}
              optionFilterProp='label'
              onChange={(value) => setAuditAction(value || null)}
              options={[
                'USER_REGISTERED', 'USER_ROLE_CHANGED', 'PAPER_SUBMITTED', 'PAPER_REVISED',
                'PAPER_APPROVED', 'PAPER_REJECTED', 'PAPER_DELETED', 'REVIEW_SUBMITTED',
                'REVIEWER_APPLICATION_SUBMITTED', 'REVIEWER_APPLICATION_APPROVED',
                'REVIEWER_APPLICATION_REJECTED', 'REVIEWER_ASSIGNED',
              ].map((a) => ({ value: a, label: a }))}
            />
            <Input
              placeholder='User...'
              value={auditUser}
              onChange={(e) => setAuditUser(e.target.value)}
              style={{ width: 150 }}
            />
            <Input type='date' value={auditFrom} onChange={(e) => setAuditFrom(e.target.value)} style={{ width: 150 }} title='From date' />
            <Input type='date' value={auditTo} onChange={(e) => setAuditTo(e.target.value)} style={{ width: 150 }} title='To date' />
            <Button type='primary' onClick={() => loadAudit(0)}>Apply</Button>
            <Button onClick={() => { setAuditAction(null); setAuditUser(''); setAuditFrom(''); setAuditTo(''); loadAudit(0); }}>
              Clear
            </Button>
          </div>
          <Table
            loading={auditLoading}
            dataSource={auditLogs}
            rowKey='id'
            columns={[
              { title: 'When', dataIndex: 'createdAt', key: 'when', render: (t) => (t ? new Date(t).toLocaleString() : '—') },
              { title: 'Action', dataIndex: 'actionType', key: 'action', render: (a) => <Tag className='ss-tag'>{a}</Tag> },
              { title: 'By', dataIndex: 'performedBy', key: 'by' },
              { title: 'Target', key: 'target', render: (text, record) => (record.targetType ? record.targetType + ' #' + record.targetEntityId : '—') },
              { title: 'Description', dataIndex: 'description', key: 'description' },
            ]}
            pagination={false}
          />
          <div style={{ display: 'flex', gap: 10, alignItems: 'center', justifyContent: 'center', marginTop: 14 }}>
            <Button size='small' disabled={auditPage === 0} onClick={() => loadAudit(auditPage - 1)}>Previous</Button>
            <span className='ss-muted'>Page {auditPage + 1} — {auditTotal} entries</span>
            <Button size='small' disabled={(auditPage + 1) * 10 >= auditTotal} onClick={() => loadAudit(auditPage + 1)}>Next</Button>
          </div>
        </Card>
      ),
    },
  ];

  return (
    <div className='ss-page'>
      <Title level={3} className='ss-page-title'>Admin Dashboard</Title>
      <Row gutter={16} className='ss-stats'>
        <Col xs={24} sm={6}>
          <Card className='ss-stat-card'><Statistic title='Total Papers' value={papers.length} /></Card>
        </Col>
        <Col xs={24} sm={6}>
          <Card className='ss-stat-card'><Statistic title='Total Users' value={users.length} /></Card>
        </Col>
        <Col xs={24} sm={6}>
          <Card className='ss-stat-card'><Statistic title='Pending Reviewer Apps' value={pending.length} /></Card>
        </Col>
        <Col xs={24} sm={6}>
          <Card className='ss-stat-card'><Statistic title='Backend Status' value={health} /></Card>
        </Col>
      </Row>
      {loading ? <Spin /> : <Tabs items={items} />}

      <Modal
        title={detailsUser ? 'Reviewer application — ' + detailsUser.username : 'Reviewer application'}
        open={!!detailsUser}
        onCancel={() => setDetailsUser(null)}
        width={640}
        footer={[
          <Button
            key='proof'
            onClick={() => viewProof(detailsUser)}
            disabled={!detailsUser || !detailsUser.reviewerProofFileName}
          >
            {detailsUser && detailsUser.reviewerProofFileName ? 'View Proof Document' : 'No Proof Attached'}
          </Button>,
          <Button
            key='reject'
            danger
            onClick={() => { decideReviewerRequest(detailsUser, 'REJECTED'); setDetailsUser(null); }}
          >
            Reject
          </Button>,
          <Button
            key='approve'
            type='primary'
            onClick={() => { decideReviewerRequest(detailsUser, 'APPROVED'); setDetailsUser(null); }}
          >
            Approve as Reviewer
          </Button>,
        ]}
      >
        {detailsUser ? (
          <div>
            <p><b>Applicant:</b> {detailsUser.fullName} ({detailsUser.email})</p>
            <p>
              <b>Applied:</b>{' '}
              {detailsUser.reviewerAppliedAt ? new Date(detailsUser.reviewerAppliedAt).toLocaleString() : '—'}
            </p>
            <p><b>Field of expertise:</b> {detailsUser.reviewerExpertise || '—'}</p>
            <p><b>Why they need reviewer access:</b></p>
            <p style={{ whiteSpace: 'pre-wrap', marginTop: 0 }}>{detailsUser.reviewerMotivation || '—'}</p>
            <p><b>Experience & qualifications:</b></p>
            <p style={{ whiteSpace: 'pre-wrap', marginTop: 0 }}>{detailsUser.reviewerExperience || '—'}</p>
            <p><b>Proof document:</b> {detailsUser.reviewerProofFileName || 'None attached'}</p>
          </div>
        ) : null}
      </Modal>
    </div>
  );
};

export default AdminDashboard;
