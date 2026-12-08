import React, { useState, useEffect, useRef } from 'react';
import { Input, Button, Form, Select, message } from 'antd';
import axios from 'axios';

const { TextArea } = Input;

const PaperForm = () => {
  const [title, setTitle] = useState('');
  const [abstractText, setAbstractText] = useState('');
  const [category, setCategory] = useState('');
  const [pages, setPages] = useState(0);
  const [pdfFile, setPdfFile] = useState(null);
  const [loading, setLoading] = useState(false);
  const titleInputRef = useRef(null);
  const role = localStorage.getItem('role') || '';
  // Read-only guard: plain User accounts cannot upload papers. Only an
  // explicit ROLE_USER is blocked here — a missing/legacy role still sees
  // the form, and the backend enforces the final permission check (403)
  // for anyone not permitted to upload.
  const canUpload = role !== 'ROLE_USER';
  const [categories, setCategories] = useState([]);
  const [catsLoading, setCatsLoading] = useState(false);

  useEffect(() => {
    // Focus the first editable input on mount
    if (titleInputRef.current) {
      titleInputRef.current.focus();
    }
  }, []);

  // The category catalog comes from the backend (single source of truth —
  // seeded from CategoryCatalog) and is grouped by scientific domain.
  useEffect(() => {
    let mounted = true;
    setCatsLoading(true);
    axios
      .get('/api/categories')
      .then((res) => {
        if (mounted && Array.isArray(res.data)) setCategories(res.data);
      })
      .catch(() => {})
      .finally(() => {
        if (mounted) setCatsLoading(false);
      });
    return () => {
      mounted = false;
    };
  }, []);

  // NOTE: Ant Design's <Form onFinish={...}> calls this handler with the form's
  // values object — NOT a DOM event — and it already prevents the native form
  // submission. Calling e.preventDefault() here caused:
  // "TypeError: e.preventDefault is not a function".
  const handleSubmit = async () => {
    if (!title.trim()) {
      message.error('Title is required');
      return;
    }
    if (!category) {
      message.error('Please select a category — it is required.');
      return;
    }
    if (!pdfFile) {
      message.error('Please attach a document (PDF or DOC) — a document is mandatory.');
      return;
    }
    setLoading(true);
    try {
      // Multipart submission: the backend stores the uploader, the abstract
      // and the attached document (PDF/DOC) in the database.
      const formData = new FormData();
      formData.append('title', title.trim());
      formData.append('pages', String(pages || 0));
      if (abstractText && abstractText.trim()) {
        formData.append('abstractText', abstractText.trim());
      }
      formData.append('categoryId', String(category));
      formData.append('file', pdfFile);
      await axios.post('/api/papers', formData);

      message.success('Paper uploaded successfully. Status: PENDING');
      // Reset form
      setTitle('');
      setAbstractText('');
      setCategory('');
      setPages(0);
      setPdfFile(null);
    } catch (error) {
      if (error.response?.status === 500) {
        message.error('Paper-specific failure during paper load');
      } else if (error.response?.status === 403) {
        message.error('You do not have permission to upload papers');
      } else if (error.response?.status === 401) {
        localStorage.setItem('token', '');
        localStorage.setItem('role', '');
        message.error('Session expired. Please log in again.');
      } else {
        message.error('Failed to upload paper');
      }
    } finally {
      setLoading(false);
    }
  };

  // Read-only guard: plain User accounts cannot upload papers.
  if (!canUpload) {
    return (
      <div>
        <h1>Upload Paper</h1>
        <p>
          Your account has read-only access to papers. Only Authors can upload — ask an Admin to
          upgrade your role, or register a new Author account.
        </p>
      </div>
    );
  }

  // Group the fetched categories by scientific domain for the picker.
  // antd's showSearch + optionFilterProp gives case-insensitive partial
  // matching on the label while typing.
  const groupedCategoryOptions = [];
  const byDomain = new Map();
  categories.forEach((c) => {
    const domain = (c && c.domain) || 'General';
    if (!byDomain.has(domain)) {
      const group = { label: domain, title: domain, options: [] };
      byDomain.set(domain, group);
      groupedCategoryOptions.push(group);
    }
    byDomain.get(domain).options.push({ value: c.id, label: c.name });
  });

  return (
    <div>
      <h1>Upload Paper</h1>
      <Form layout="vertical" onFinish={handleSubmit}>
        <Form.Item
          label="Title"
          required
        >
          <Input
            ref={titleInputRef}
            placeholder="Enter paper title"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            data-testid="title-input"
          />
        </Form.Item>

        <Form.Item
          label="Category"
          required
          extra="Type to search — e.g. “quantum”, “onco”, “blockchain”. Case-insensitive, partial matches."
        >
          <Select
            showSearch
            placeholder="Search categories..."
            style={{ width: '100%' }}
            value={category || undefined}
            onChange={(value) => setCategory(value)}
            loading={catsLoading}
            optionFilterProp="label"
            notFoundContent={catsLoading ? 'Loading categories…' : 'No matching category'}
            options={groupedCategoryOptions}
          />
        </Form.Item>

        <Form.Item label="Abstract">
          <TextArea
            rows={4}
            placeholder="Enter paper abstract"
            value={abstractText}
            onChange={(e) => setAbstractText(e.target.value)}
          />
        </Form.Item>

        <Form.Item label="Pages">
          <Input
            type="number"
            min={0}
            value={pages}
            onChange={(e) => setPages(parseInt(e.target.value) || 0)}
          />
        </Form.Item>

        <Form.Item
          label="Document (PDF / DOC)"
          required
          extra="Mandatory — papers cannot be submitted without an attached document."
        >
          <Input
            type="file"
            accept=".pdf,.doc,.docx,application/pdf"
            onChange={(e) => setPdfFile(e.target.files[0])}
          />
        </Form.Item>

        <Form.Item>
          <Button type="primary" htmlType="submit" loading={loading}>
            Upload Paper
          </Button>
        </Form.Item>
      </Form>
    </div>
  );
};

export default PaperForm;
