import React, { useEffect, useState, useCallback } from 'react';
import { Card, List, Tag, Button, Statistic, Row, Col, Typography, Spin, Empty, message, Input, Divider, Space } from 'antd';
import { Link } from 'react-router-dom';
import axios from 'axios';
import { categoryLabel } from '../utils/category';

const { Title, Text, Paragraph } = Typography;

// Paper review status -> antd tag colors
const STATUS_COLORS = { PENDING: 'gold', APPROVED: 'green', REJECTED: 'red' };

const ReviewDashboard = () => {
  const role = localStorage.getItem('role') || '';
  const [papers, setPapers] = useState([]);
  const [reviews, setReviews] = useState([]);
  const [remarks, setRemarks] = useState({});
  const [submitting, setSubmitting] = useState({});
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await axios.get('/api/papers');
      setPapers(Array.isArray(res && res.data) ? res.data : []);
    } catch (err) {
      setPapers([]);
    }
    try {
      const resReviews = await axios.get('/reviews');
      setReviews(Array.isArray(resReviews && resReviews.data) ? resReviews.data : []);
    } catch (err) {
      setReviews([]);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  // The reviewer writes a remark on the uploaded paper, then approves or
  // rejects it. The remark is required — it is shown to the author on the
  // papers pages together with the decision.
  const submitReview = async (paperId, decision) => {
    const remark = (remarks[paperId] || '').trim();
    if (!remark) {
      message.warning('Please write a remark before approving or rejecting.');
      return;
    }
    setSubmitting((s) => ({ ...s, [paperId]: decision }));
    try {
      await axios.post('/reviews', { paperId, decision, remark });
      message.success('Review recorded: paper ' + decision.toLowerCase());
      setRemarks((r) => ({ ...r, [paperId]: '' }));
      load();
    } catch (err) {
      const status = err && err.response && err.response.status;
      const serverMsg = err && err.response && err.response.data && err.response.data.message;
      message.error(
        status === 401
          ? 'Session expired. Please login again.'
          : serverMsg || 'Failed to submit review.'
      );
    } finally {
      setSubmitting((s) => ({ ...s, [paperId]: null }));
    }
  };

  if (role !== 'ROLE_REVIEWER' && role !== 'ROLE_ADMIN') {
    return (
      <div className='ss-page'>
        <Card className='ss-card'>
          <Title level={3}>Reviewer access required</Title>
          <Text>Please login with a REVIEWER account to access the review queue.</Text>
        </Card>
      </div>
    );
  }

  // Papers still waiting for a decision.
  const queue = papers.filter((p) => (p.status || 'PENDING') === 'PENDING');
  // Resolve review paper titles from the loaded papers (avoids a backend join).
  const titleMap = {};
  papers.forEach((p) => {
    titleMap[p.id] = p.title;
  });

  return (
    <div className='ss-page'>
      <Title level={3} className='ss-page-title'>Reviewer Dashboard</Title>
      <Row gutter={16} className='ss-stats'>
        <Col xs={24} sm={8}>
          <Card className='ss-stat-card'><Statistic title='Papers In Queue' value={queue.length} /></Card>
        </Col>
        <Col xs={24} sm={8}>
          <Card className='ss-stat-card'><Statistic title='Reviews Recorded' value={reviews.length} /></Card>
        </Col>
        <Col xs={24} sm={8}>
          <Card className='ss-stat-card'><Statistic title='Signed In As' value='REVIEWER' /></Card>
        </Col>
      </Row>
      <Card title='Papers Awaiting Review' className='ss-card'>
        {loading ? (
          <Spin />
        ) : queue.length === 0 ? (
          <Empty description='Nothing to review right now.' />
        ) : (
          <List
            dataSource={queue}
            renderItem={(p) => (
              <List.Item
                key={p.id}
                className='ss-paper-item'
                actions={[
                  <Button
                    key='ok'
                    type='primary'
                    size='small'
                    loading={submitting[p.id] === 'APPROVED'}
                    onClick={() => submitReview(p.id, 'APPROVED')}
                  >
                    Approve
                  </Button>,
                  <Button
                    key='no'
                    danger
                    size='small'
                    loading={submitting[p.id] === 'REJECTED'}
                    onClick={() => submitReview(p.id, 'REJECTED')}
                  >
                    Reject
                  </Button>,
                ]}
              >
                <List.Item.Meta
                  title={<Link to={'/papers/' + p.id}>{p.title}</Link>}
                  description={
                    <div>
                      <Space wrap>
                        <Tag className='ss-tag'>{categoryLabel(p.category)}</Tag>
                        <Text className='ss-muted'>{p.author || 'Unknown author'}</Text>
                        <Tag color={STATUS_COLORS[p.status] || 'gold'}>{p.status || 'PENDING'}</Tag>
                      </Space>
                      <Input.TextArea
                        rows={2}
                        placeholder='Write your remark about this paper (required)…'
                        value={remarks[p.id] || ''}
                        onChange={(e) => setRemarks((r) => ({ ...r, [p.id]: e.target.value }))}
                        style={{ marginTop: 8 }}
                      />
                    </div>
                  }
                />
              </List.Item>
            )}
          />
        )}
      </Card>

      <Divider />
      <Card title='Recent Reviews' className='ss-card'>
        {!loading && reviews.length === 0 ? (
          <Empty description='No reviews recorded yet.' />
        ) : (
          <List
            dataSource={reviews}
            renderItem={(r) => (
              <List.Item key={r.id} className='ss-paper-item'>
                <List.Item.Meta
                  title={
                    <Space wrap>
                      <Tag color={STATUS_COLORS[r.decision] || 'default'}>{r.decision}</Tag>
                      <Link to={'/papers/' + r.paperId}>
                        {titleMap[r.paperId] || 'Paper #' + r.paperId}
                      </Link>
                    </Space>
                  }
                  description={
                    <div>
                      <Text className='ss-muted'>
                        By {r.reviewer || 'Reviewer'}
                        {r.createdAt ? ' on ' + new Date(r.createdAt).toLocaleString() : ''}
                      </Text>
                      <Paragraph style={{ marginBottom: 0 }}>"{r.remark}"</Paragraph>
                    </div>
                  }
                />
              </List.Item>
            )}
          />
        )}
      </Card>
    </div>
  );
};

export default ReviewDashboard;
