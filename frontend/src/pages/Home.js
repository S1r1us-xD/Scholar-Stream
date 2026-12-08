import React, { useEffect, useState } from 'react';
import { Row, Col, Card, Statistic, Button, List, Tag, Typography, Spin, Empty } from 'antd';
import { Link } from 'react-router-dom';
import axios from 'axios';
import { categoryLabel } from '../utils/category';

const { Title, Paragraph, Text } = Typography;

const Home = () => {
  const [papers, setPapers] = useState([]);
  const [loading, setLoading] = useState(false);
  const [apiUp, setApiUp] = useState(false);
  // Authors upload papers; Reviewers/Admins keep that ability; plain Users
  // are read-only, so the Upload shortcut is hidden for them.
  const canUpload = ['ROLE_AUTHOR', 'ROLE_REVIEWER', 'ROLE_ADMIN'].includes(
    localStorage.getItem('role') || ''
  );

  useEffect(() => {
    let mounted = true;
    const load = async () => {
      setLoading(true);
      try {
        const res = await axios.get('/api/papers');
        const data = Array.isArray(res && res.data) ? res.data : [];
        if (mounted) {
          setPapers(data);
          setApiUp(true);
        }
      } catch (err) {
        if (mounted) setApiUp(false);
      } finally {
        if (mounted) setLoading(false);
      }
    };
    load();
    return () => {
      mounted = false;
    };
  }, []);

  const recent = papers.slice(0, 5);

  return (
    <div className='ss-page'>
      <div className='ss-hero'>
        <Title level={2} className='ss-hero-title'>Welcome to ScholarStream</Title>
        <Paragraph className='ss-hero-sub'>
          Upload, discover, review and manage academic papers in one workspace.
        </Paragraph>
        <div className='ss-hero-actions'>
          <Link to='/papers'><Button type='primary' size='large'>Browse Papers</Button></Link>
          {canUpload ? <Link to='/upload'><Button size='large'>Upload New Paper</Button></Link> : null}
          <Link to='/register'><Button size='large'>Create Account</Button></Link>
        </div>
      </div>

      <Row gutter={16} className='ss-stats'>
        <Col xs={24} sm={8}>
          <Card className='ss-stat-card'><Statistic title='Total Papers' value={papers.length} /></Card>
        </Col>
        <Col xs={24} sm={8}>
          <Card className='ss-stat-card'><Statistic title='Backend Status' value={apiUp ? 'Online' : 'Offline'} /></Card>
        </Col>
        <Col xs={24} sm={8}>
          <Card className='ss-stat-card'><Statistic title='Recent Uploads' value={recent.length} /></Card>
        </Col>
      </Row>

      <Card title='Recently Uploaded Papers' className='ss-card'>
        {loading ? (
          <Spin />
        ) : recent.length === 0 ? (
          <Empty description='No papers yet. Be the first to upload one.' />
        ) : (
          <List
            dataSource={recent}
            renderItem={(p) => (
              <List.Item key={p.id} className='ss-paper-item'>
                <List.Item.Meta
                  title={<Link to={'/papers/' + p.id}>{p.title}</Link>}
                  description={
                    <span>
                      <Tag className='ss-tag'>{categoryLabel(p.category)}</Tag>
                      <Text className='ss-muted'>{p.author || 'Unknown author'}</Text>
                    </span>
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

export default Home;
