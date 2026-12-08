import React, { useState, useEffect } from 'react';
import { Input, List, Card, Button , Tag, message, Select } from 'antd';
import { Link } from 'react-router-dom';
import axios from 'axios';
import { categoryLabel } from '../utils/category';

// Paper review status -> antd tag colors
const STATUS_COLORS = { PENDING: 'gold', APPROVED: 'green', REJECTED: 'red' };

const PaperList = () => {
  const [papers, setPapers] = useState([]);
  const [searchText, setSearchText] = useState('');
  const [loading, setLoading] = useState(false);
  // Phase 3C: backend-driven filters (search executes on the server).
  const [categoryFilter, setCategoryFilter] = useState(null);
  const [authorFilter, setAuthorFilter] = useState('');
  const [fromFilter, setFromFilter] = useState('');
  const [toFilter, setToFilter] = useState('');
  const [page, setPage] = useState(0);
  const [total, setTotal] = useState(0);
  const [categories, setCategories] = useState([]);
  const role = localStorage.getItem('role') || '';
  const username = localStorage.getItem('username') || '';
  const isAdmin = role === 'ROLE_ADMIN';
  // Only Authors (plus Reviewers/Admins, whose permissions are unchanged)
  // manage papers — and only their own uploads. Users are read-only.
  const canManagePapers = role === 'ROLE_AUTHOR' || role === 'ROLE_REVIEWER' || isAdmin;

  useEffect(() => {
    axios.get('/api/categories')
      .then((res) => {
        if (Array.isArray(res.data)) setCategories(res.data);
      })
      .catch(() => {});
  }, []);

  const buildSearchParams = () => ({
    q: searchText || undefined,
    category: categoryFilter || undefined,
    author: authorFilter || undefined,
    from: fromFilter || undefined,
    to: toFilter || undefined,
    page: page,
    size: 10,
  });

  const fetchPapers = async () => {
    setLoading(true);
    try {
      // Phase 3C: search + visibility + pagination happen on the backend.
      const response = await axios.get('/api/papers/search', { params: buildSearchParams() });
      const body = response.data || {};
      setPapers(Array.isArray(body.content) ? body.content : []);
      setTotal(typeof body.totalElements === 'number' ? body.totalElements : 0);
    } catch (error) {
      if (error.response?.status === 401) {
        localStorage.setItem('token', '');
        localStorage.setItem('role', '');
        message.error('Session expired. Please log in again.');
      } else if (error.response?.status === 500) {
        message.error('Paper-specific failure during paper load');
      } else {
        message.error('Failed to load papers');
      }
      setPapers([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchPapers();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [searchText, page]);

  const handleClear = () => {
    setSearchText('');
    setCategoryFilter(null);
    setAuthorFilter('');
    setFromFilter('');
    setToFilter('');
    setPage(0);
  };

  const handleDelete = async (id) => {
    try {
      const response = await axios.delete(`/api/papers/${id}`);
      message.success(response.data || 'Paper deleted successfully');
      fetchPapers();
    } catch (error) {
      if (error.response?.status === 401) {
        localStorage.setItem('token', '');
        localStorage.setItem('role', '');
        message.error('Session expired. Please log in again.');
      } else if (error.response?.status === 403) {
        message.error('You can only delete papers you uploaded.');
      } else if (error.response?.status === 500) {
        message.error('Paper-specific failure during paper load');
      } else {
        message.error('Failed to delete paper');
      }
    }
  };

  // Opens the attached document in a new tab. The request goes through axios
  // so the JWT header is included; the blob URL then renders inline in the
  // browser (PDF) or downloads (DOC/DOCX).
  const viewFile = async (paper) => {
    try {
      const res = await axios.get('/api/papers/' + paper.id + '/file', { responseType: 'blob' });
      const type = (res.headers && res.headers['content-type']) || paper.fileType || 'application/octet-stream';
      const url = URL.createObjectURL(new Blob([res.data], { type }));
      window.open(url, '_blank');
      setTimeout(() => URL.revokeObjectURL(url), 60000);
    } catch (error) {
      if (error.response?.status === 401) {
        localStorage.setItem('token', '');
        localStorage.setItem('role', '');
        message.error('Session expired. Please log in again.');
      } else if (error.response?.status === 404) {
        message.error('No document is attached to this paper.');
      } else {
        message.error('Failed to open the document.');
      }
    }
  };

  return (
    <div>
      <div className='ss-search-bar'>
        <span className='ss-search-label'>Search</span>
        <Input.Search
          placeholder="Quick search"
          value={searchText}
          onChange={(e) => setSearchText(e.target.value)}
          onSearch={() => { setPage(0); fetchPapers(); }}
          style={{ width: 260 }}
          allowClear
        />
        <Select
          showSearch
          allowClear
          placeholder='Category...'
          style={{ width: 190 }}
          value={categoryFilter || undefined}
          optionFilterProp='label'
          onChange={(value) => { setCategoryFilter(value || null); setPage(0); }}
          options={categories.map((c) => ({ value: c.id, label: c.name }))}
        />
        <Input
          placeholder='Author...'
          value={authorFilter}
          onChange={(e) => setAuthorFilter(e.target.value)}
          style={{ width: 150 }}
        />
        <Input type='date' value={fromFilter} onChange={(e) => setFromFilter(e.target.value)} style={{ width: 150 }} title='From date' />
        <Input type='date' value={toFilter} onChange={(e) => setToFilter(e.target.value)} style={{ width: 150 }} title='To date' />
        <Button type='primary' onClick={() => { setPage(0); fetchPapers(); }}>Search</Button>
        <Button onClick={handleClear}>Clear</Button>
      </div>

      <List
        grid={{ gutter: 16, column: 1 }}
        itemLayout="horizontal"
        dataSource={papers}
        loading={loading}
        renderItem={paper => (
          <List.Item>
            <Card title={<Link to={'/papers/' + paper.id}>{paper.title}</Link>} style={{ width: '100%' }}>
              <p>{paper.abstractText}</p>
              <p>
                <strong>Author:</strong>{' '}
                {paper.author ? <Link to={'/profile/u_' + paper.author}>{paper.author}</Link> : 'Unknown author'}
                {paper.version ? (
                  <Tag className='ss-version-tag' style={{ marginLeft: 8 }}>Version {paper.version}</Tag>
                ) : null}
              </p>
                <p><strong>Category:</strong> {categoryLabel(paper.category)}</p>
                <p><strong>Pages:</strong> {paper.pages}</p>
                <p>
                  <strong>Status:</strong>{' '}
                  <Tag color={STATUS_COLORS[paper.status] || 'gold'}>{paper.status || 'PENDING'}</Tag>
                </p>
                {paper.reviewRemark ? (
                  <p>
                    <strong>Reviewer remark:</strong> "{paper.reviewRemark}"
                    {paper.reviewedBy ? <em> — by {paper.reviewedBy}</em> : null}
                  </p>
                ) : null}
                {paper.fileName ? (
                  <p>
                    <strong>Document:</strong> {paper.fileName}{' '}
                    <Button type="link" size="small" onClick={() => viewFile(paper)}>
                      View Document
                    </Button>
                  </p>
                ) : (
                  <p><strong>Document:</strong> No document attached</p>
                )}
                {/* Authors/Reviewers delete only their OWN uploads; Admins delete any paper.
                    Plain Users are read-only and get no Delete button. */}
                {(isAdmin || (canManagePapers && paper.author && paper.author === username)) ? (
                  <Button
                    type="primary"
                    danger
                    onClick={() => handleDelete(paper.id)}
                  >
                    Delete
                  </Button>
                ) : null}
              </Card>
            </List.Item>
          )}
        />

        {papers.length === 0 && !loading && (
          <div>No papers found</div>
        )}

        <div style={{ display: 'flex', gap: 10, alignItems: 'center', justifyContent: 'center', marginTop: 18 }}>
          <Button size='small' disabled={page === 0} onClick={() => setPage(page - 1)}>
            Previous
          </Button>
          <span className='ss-muted'>
            Page {page + 1} — {total} paper{total === 1 ? '' : 's'}
          </span>
          <Button
            size='small'
            disabled={(page + 1) * 10 >= total}
            onClick={() => setPage(page + 1)}
          >
            Next
          </Button>
        </div>
      </div>
  );
};

export default PaperList;
