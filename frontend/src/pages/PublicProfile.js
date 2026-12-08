import React, { useEffect, useState } from 'react';
import { Card, Avatar, Tag, Typography, List, Empty, Spin, Statistic, Row, Col } from 'antd';
import { Link, useParams } from 'react-router-dom';
import axios from 'axios';
import { categoryLabel } from '../utils/category';

const { Title, Text } = Typography;

// Phase 3D: Public Author Profile — reachable by clicking an author's name
// from PaperDetails/PaperList/search results. Shows only safe fields and
// APPROVED papers (backend-enforced). The route param supports both a
// numeric user id and 'u_<username>' (papers carry the author's username).
const PublicProfile = () => {
  const { userId } = useParams();
  const [profile, setProfile] = useState(null);
  const [loading, setLoading] = useState(true);
  const [notFound, setNotFound] = useState(false);

  useEffect(() => {
    let mounted = true;
    setLoading(true);
    const url = String(userId).startsWith('u_')
      ? '/users/by-username/' + encodeURIComponent(String(userId).slice(2)) + '/public-profile'
      : '/users/' + userId + '/public-profile';
    axios
      .get(url)
      .then((res) => {
        if (mounted && res.data) setProfile(res.data);
      })
      .catch(() => {
        if (mounted) setNotFound(true);
      })
      .finally(() => {
        if (mounted) setLoading(false);
      });
    return () => {
      mounted = false;
    };
  }, [userId]);

  if (loading) {
    return (
      <div className='ss-page ss-center'>
        <Spin size='large' />
      </div>
    );
  }

  if (notFound || !profile) {
    return (
      <div className='ss-page'>
        <Card className='ss-card'>
          <Empty description='Profile not found.' />
        </Card>
      </div>
    );
  }

  return (
    <div className='ss-page'>
      <Card className='ss-card'>
        <div className='ss-center'>
          <Avatar size={72} className='ss-avatar'>
            {String(profile.username || '?').charAt(0).toUpperCase()}
          </Avatar>
          <Title level={3} style={{ marginTop: 12, marginBottom: 2 }}>
            {profile.fullName || profile.username}
          </Title>
          <Text className='ss-muted'>@{profile.username}</Text>
          {profile.expertise ? (
            <div style={{ marginTop: 8 }}>
              <Tag className='ss-tag'>{profile.expertise}</Tag>
            </div>
          ) : null}
          {profile.bio ? (
            <p style={{ maxWidth: 640, margin: '14px auto 0', color: 'var(--ss-ink)' }}>{profile.bio}</p>
          ) : null}
        </div>
        <Row gutter={16} style={{ marginTop: 20 }}>
          <Col span={12}>
            <Statistic title='Published Papers' value={profile.publishedCount || 0} />
          </Col>
        </Row>
      </Card>
      <Card title='Published Papers' className='ss-card' style={{ marginTop: 16 }}>
        {!profile.papers || profile.papers.length === 0 ? (
          <Empty description='No approved publications yet.' />
        ) : (
          <List
            dataSource={profile.papers}
            renderItem={(p) => (
              <List.Item key={p.id} className='ss-paper-item'>
                <List.Item.Meta
                  title={<Link to={'/papers/' + p.id}>{p.title}</Link>}
                  description={
                    <span>
                      {p.category ? <Tag className='ss-tag'>{categoryLabel(p.category)}</Tag> : null}
                      {p.uploadedAt ? <Text className='ss-muted'>{new Date(p.uploadedAt).toLocaleDateString()}</Text> : null}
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

export default PublicProfile;