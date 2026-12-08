import React, { useEffect, useState, useCallback } from 'react';
import { Card, Tag, Typography, Button, Spin, Empty, Modal, Input, InputNumber, Space, message, Divider, Upload } from 'antd';
import { useParams, useNavigate, Link } from 'react-router-dom';
import axios from 'axios';
import { categoryLabel } from '../utils/category';

const { Title, Paragraph, Text } = Typography;

// Paper review status -> antd tag colors
const STATUS_COLORS = { PENDING: 'gold', APPROVED: 'green', REJECTED: 'red' };

const PaperDetails = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const [paper, setPaper] = useState(null);
  const [loading, setLoading] = useState(true);
  const [editOpen, setEditOpen] = useState(false);
  const [saving, setSaving] = useState(false);
  const [editForm, setEditForm] = useState({ title: '', category: '', paperAbstract: '', pages: 1 });
  // Phase 3A: revise & resubmit state (owner-only, REJECTED papers).
  const [reviseOpen, setReviseOpen] = useState(false);
  const [reviseFile, setReviseFile] = useState(null);
  const [reviseSubmitting, setReviseSubmitting] = useState(false);
  const [reviseForm, setReviseForm] = useState({ title: '', paperAbstract: '', keywords: '' });
  const [bookmarked, setBookmarked] = useState(false);
  const [bookmarkBusy, setBookmarkBusy] = useState(false);

  const role = localStorage.getItem('role') || '';
  const username = localStorage.getItem('username') || '';
  const isAdmin = role === 'ROLE_ADMIN';
  const canManageOwn = role === 'ROLE_AUTHOR' || role === 'ROLE_REVIEWER';

  const loadPaper = useCallback(async () => {
    setLoading(true);
    try {
      const res = await axios.get('/api/papers/' + id);
      const data = (res && res.data) || null;
      setPaper(data);
      if (data) {
        setEditForm({
          title: data.title || '',
          category: categoryLabel(data.category),
          paperAbstract: data.abstractText || data.paperAbstract || data.abstract || '',
          pages: data.pages || 1,
        });
      }
    } catch (err) {
      const status = err && err.response && err.response.status;
      message.error(status === 404 ? 'Paper not found.' : 'Failed to load paper details.');
      setPaper(null);
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    loadPaper();
  }, [loadPaper]);

  // Load the current user's bookmarked paper ids to render the toggle state.
  useEffect(() => {
    let mounted = true;
    axios
      .get('/bookmarks/ids')
      .then((res) => {
        if (mounted && Array.isArray(res.data)) {
          setBookmarked(res.data.map(Number).includes(Number(id)));
        }
      })
      .catch(() => {});
    return () => {
      mounted = false;
    };
  }, [id]);

  const handleDelete = async () => {
    try {
      await axios.delete('/api/papers/' + id);
      message.success('Paper deleted successfully');
      navigate('/papers');
    } catch (err) {
      message.error(err.response?.status === 403 ? 'You can only delete papers you uploaded.' : 'Failed to delete paper');
    }
  };

  // Opens the attached document in a new tab via an authenticated blob fetch.
  const viewFile = async () => {
    try {
      const res = await axios.get('/api/papers/' + id + '/file', { responseType: 'blob' });
      const type = (res.headers && res.headers['content-type']) || paper.fileType || 'application/octet-stream';
      const url = URL.createObjectURL(new Blob([res.data], { type }));
      window.open(url, '_blank');
      setTimeout(() => URL.revokeObjectURL(url), 60000);
    } catch (err) {
      const status = err && err.response && err.response.status;
      message.error(status === 404 ? 'No document is attached to this paper.' : 'Failed to open the document.');
    }
  };

  const handleEditSave = async () => {
    setSaving(true);
    try {
      await axios.put('/api/papers/' + id, { ...paper, ...editForm });
      message.success('Paper updated successfully');
      setEditOpen(false);
      loadPaper();
    } catch (err) {
      message.error('Failed to update paper');
    } finally {
      setSaving(false);
    }
  };

  // Toggle: bookmark when not bookmarked, remove the bookmark when it is.
  const handleBookmark = async () => {
    setBookmarkBusy(true);
    try {
      if (bookmarked) {
        await axios.delete('/bookmarks/' + id);
        setBookmarked(false);
        message.success('Bookmark removed');
      } else {
        await axios.post('/bookmarks', { paperId: Number(id) });
        setBookmarked(true);
        message.success('Paper bookmarked');
      }
    } catch (err) {
      const status = err && err.response && err.response.status;
      message.error(status === 401 ? 'Session expired. Please login again.' : 'Could not update the bookmark.');
    } finally {
      setBookmarkBusy(false);
    }
  };

  if (loading) {
    return (
      <div className='ss-page ss-center'>
        <Spin size='large' />
      </div>
    );
  }

  if (!paper) {
    return (
      <div className='ss-page'>
        <Empty description='Paper not available.' />
        <div className='ss-center'>
          <Link to='/papers'><Button>Back to Papers</Button></Link>
        </div>
      </div>
    );
  }

  // Plain Users are strictly read-only — no Edit/Delete. Authors and
  // Reviewers manage only their own uploads; Admins manage any paper.
  const canManage = isAdmin || (canManageOwn && paper.author && paper.author === username);
  // Phase 3A: only the original Author may revise their own REJECTED paper.
  const canRevise = canManageOwn && paper.author && paper.author === username && paper.status === 'REJECTED';

  const openRevise = () => {
    setReviseForm({
      title: paper.title || '',
      paperAbstract: paper.abstractText || paper.paperAbstract || paper.abstract || '',
      keywords: paper.keywords || '',
    });
    setReviseFile(null);
    setReviseOpen(true);
  };

  const handleRevise = async () => {
    if (!reviseFile) {
      message.error('A revised document is required — attach the updated PDF/DOC file.');
      return;
    }
    setReviseSubmitting(true);
    try {
      const formData = new FormData();
      formData.append('title', reviseForm.title || '');
      formData.append('abstractText', reviseForm.paperAbstract || '');
      formData.append('keywords', reviseForm.keywords || '');
      formData.append('file', reviseFile);
      await axios.post('/api/papers/' + id + '/revise', formData);
      message.success('Paper revised and resubmitted — it is awaiting review again.');
      setReviseOpen(false);
      loadPaper();
    } catch (err) {
      const serverMsg = err && err.response && err.response.data && err.response.data.message;
      message.error(serverMsg || 'Failed to revise the paper.');
    } finally {
      setReviseSubmitting(false);
    }
  };

  return (
    <div className='ss-page'>
      <Link to='/papers' className='ss-muted'>Back to Papers</Link>
      <Card className='ss-card' style={{ marginTop: 12 }}>
        <Title level={3} className='ss-page-title'>{paper.title}</Title>
        <Space wrap>
          <Tag className='ss-tag'>{categoryLabel(paper.category)}</Tag>
          <Tag>{paper.pages ? paper.pages + ' pages' : 'Pages: N/A'}</Tag>
          <Tag color={STATUS_COLORS[paper.status] || 'gold'}>{paper.status || 'PENDING'}</Tag>
          {paper.version ? <Tag className='ss-version-tag'>Version {paper.version}</Tag> : null}
          {paper.uploadedAt ? <Tag>{new Date(paper.uploadedAt).toLocaleDateString()}</Tag> : null}
        </Space>
        <Divider />
        <Title level={5}>Abstract</Title>
        <Paragraph>{paper.abstractText || paper.paperAbstract || paper.abstract || 'No abstract provided.'}</Paragraph>
        <Text className='ss-muted'>
          Author:{' '}
          {paper.author ? <Link to={'/profile/u_' + paper.author}>{paper.author}</Link> : (paper.user && paper.user.username) || 'Unknown'}
        </Text>
        <Divider />
        <Title level={5}>Reviewer remark</Title>
        {paper.reviewRemark ? (
          <>
            <Paragraph>"{paper.reviewRemark}"</Paragraph>
            <Text className='ss-muted'>Reviewed by: {paper.reviewedBy || 'Reviewer'}</Text>
          </>
        ) : (
          <Text className='ss-muted'>
            {(paper.status || 'PENDING') === 'PENDING'
              ? 'Awaiting review — the reviewer has not left a remark yet.'
              : 'The reviewer did not leave a remark.'}
          </Text>
        )}
        <Divider />
        <Space wrap>
          {canManage ? <Button type='primary' onClick={() => setEditOpen(true)}>Edit Paper</Button> : null}
          {canManage ? <Button danger onClick={handleDelete}>Delete Paper</Button> : null}
          {canRevise ? <Button type='primary' onClick={openRevise}>Revise & Resubmit</Button> : null}
          <Button onClick={handleBookmark} loading={bookmarkBusy}>
            {bookmarked ? 'Remove Bookmark' : 'Bookmark'}
          </Button>
          {paper.fileName ? <Button type='link' onClick={viewFile}>View Document</Button> : null}
        </Space>
        {paper.fileName ? (
          <Text className='ss-muted' style={{ display: 'block', marginTop: 8 }}>
            Attached document: {paper.fileName}
          </Text>
        ) : null}
      </Card>

      <Modal
        title='Edit Paper'
        open={editOpen}
        onOk={handleEditSave}
        onCancel={() => setEditOpen(false)}
        confirmLoading={saving}
        okText='Save Changes'
      >
        <p>Title</p>
        <Input value={editForm.title} onChange={(e) => setEditForm({ ...editForm, title: e.target.value })} />
        <p style={{ marginTop: 10 }}>Category</p>
        <Input value={editForm.category} onChange={(e) => setEditForm({ ...editForm, category: e.target.value })} />
        <p style={{ marginTop: 10 }}>Abstract</p>
        <Input.TextArea rows={4} value={editForm.paperAbstract} onChange={(e) => setEditForm({ ...editForm, paperAbstract: e.target.value })} />
        <p style={{ marginTop: 10 }}>Pages</p>
        <InputNumber min={1} value={editForm.pages} onChange={(v) => setEditForm({ ...editForm, pages: v || 1 })} />
      </Modal>

      <Modal
        title='Revise & Resubmit'
        open={reviseOpen}
        onOk={handleRevise}
        onCancel={() => setReviseOpen(false)}
        confirmLoading={reviseSubmitting}
        okText='Resubmit for Review'
      >
        <p>
          Resubmitting returns this paper to <b>PENDING</b> and re-enters the review flow as the
          next version. The reviewer's previous remarks stay visible to them.
        </p>
        <p>Title</p>
        <Input value={reviseForm.title} onChange={(e) => setReviseForm({ ...reviseForm, title: e.target.value })} />
        <p style={{ marginTop: 10 }}>Abstract</p>
        <Input.TextArea
          rows={4}
          value={reviseForm.paperAbstract}
          onChange={(e) => setReviseForm({ ...reviseForm, paperAbstract: e.target.value })}
        />
        <p style={{ marginTop: 10 }}>Keywords (comma-separated)</p>
        <Input
          placeholder='e.g. machine learning, diagnostics'
          value={reviseForm.keywords}
          onChange={(e) => setReviseForm({ ...reviseForm, keywords: e.target.value })}
        />
        <p style={{ marginTop: 10 }}>Revised document (required)</p>
        <Upload
          maxCount={1}
          accept='.pdf,.doc,.docx,application/pdf'
          beforeUpload={(file) => {
            setReviseFile(file);
            return false;
          }}
          onRemove={() => setReviseFile(null)}
        >
          <Button>Attach revised document</Button>
        </Upload>
      </Modal>
    </div>
  );
};

export default PaperDetails;
