import React, { useEffect, useState } from 'react';
import { Layout, Menu, Tag } from 'antd';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { useDispatch } from 'react-redux';
import { logout } from '../store/authSlice';
import axios from 'axios';

const { Content, Footer } = Layout;

const MainLayout = ({ children }) => {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const location = useLocation();
  const [theme, setTheme] = useState(() => localStorage.getItem('ssTheme') || 'light');
  const token = localStorage.getItem('token');
  const role = localStorage.getItem('role') || '';
  const username = localStorage.getItem('username') || '';
  // Phase 2: notification bell state (polling, no WebSockets).
  const [notifOpen, setNotifOpen] = useState(false);
  const [notifs, setNotifs] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme);
    localStorage.setItem('ssTheme', theme);
  }, [theme]);

  const toggleTheme = () => setTheme(theme === 'light' ? 'dark' : 'light');

  // Poll the unread count every 45s while logged in.
  useEffect(() => {
    if (!token) {
      return undefined;
    }
    let mounted = true;
    const refresh = () => {
      axios.get('/api/notifications/unread-count')
        .then((res) => {
          if (mounted && res.data && typeof res.data.count === 'number') {
            setUnreadCount(res.data.count);
          }
        })
        .catch(() => {});
    };
    refresh();
    const interval = setInterval(refresh, 45000);
    return () => {
      mounted = false;
      clearInterval(interval);
    };
  }, [token]);

  // Load the notification list when the panel opens.
  const openNotifPanel = () => {
    if (!notifOpen) {
      axios.get('/api/notifications?page=0&size=15')
        .then((res) => {
          if (res.data && Array.isArray(res.data.content)) setNotifs(res.data.content);
        })
        .catch(() => {});
    }
    setNotifOpen(!notifOpen);
  };

  const markAllNotifsRead = () => {
    axios.put('/api/notifications/read-all')
      .then(() => {
        setNotifs((list) => list.map((n) => ({ ...n, read: true })));
        setUnreadCount(0);
      })
      .catch(() => {});
  };

  const relTime = (iso) => {
    if (!iso) return '';
    const diff = Date.now() - new Date(iso).getTime();
    const mins = Math.floor(diff / 60000);
    if (mins < 1) return 'just now';
    if (mins < 60) return mins + 'm ago';
    const hours = Math.floor(mins / 60);
    if (hours < 24) return hours + 'h ago';
    return new Date(iso).toLocaleDateString();
  };

  // Deep-link paper notifications to the paper page; mark read on click.
  const openNotif = (n) => {
    if (!n.read) {
      axios.put('/api/notifications/' + n.id + '/read').catch(() => {});
      setNotifs((list) => list.map((x) => (x.id === n.id ? { ...x, read: true } : x)));
      setUnreadCount((c) => Math.max(0, c - 1));
    }
    const paperTypes = ['PAPER_SUBMITTED', 'PAPER_UNDER_REVIEW', 'PAPER_APPROVED',
      'PAPER_REJECTED', 'PAPER_REVISION_REQUESTED', 'PAPER_RESUBMITTED', 'REVIEWER_ASSIGNED'];
    if (n.relatedEntityId && paperTypes.includes(n.type)) {
      navigate('/papers/' + n.relatedEntityId);
      setNotifOpen(false);
    }
  };

  const handleLogout = () => {
    dispatch(logout());
    localStorage.removeItem('username');
    navigate('/login');
  };

  const items = [];
  if (token) {
    items.push(
      { key: 'home', label: <Link to='/home'>Home</Link> },
      { key: 'papers', label: <Link to='/papers'>Papers</Link> }
    );
    // Uploading is an Author ability (Reviewers/Admins keep theirs);
    // plain User accounts are read-only, so they get no Upload entry.
    if (role === 'ROLE_AUTHOR' || role === 'ROLE_REVIEWER' || role === 'ROLE_ADMIN') {
      items.push({ key: 'upload', label: <Link to='/upload'>Upload Paper</Link> });
    }
    items.push({ key: 'profile', label: <Link to='/profile'>Profile</Link> });
    if (role === 'ROLE_ADMIN') {
      items.push({ key: 'admin', label: <Link to='/admin'>Admin</Link> });
    }
    if (role === 'ROLE_REVIEWER' || role === 'ROLE_ADMIN') {
      items.push({ key: 'review', label: <Link to='/review'>Review</Link> });
    }
    items.push({ key: 'logout', label: <span onClick={handleLogout}>Logout</span> });
  } else {
    items.push(
      { key: 'register', label: <Link to='/register'>Register</Link> },
      { key: 'login', label: <Link to='/login'>Login</Link> }
    );
  }

  const selected = location.pathname.split('/')[1] || (token ? 'home' : 'register');

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <header className='ss-header'>
        <div className='ss-logo'>
          <Link to='/'>
            <img src='/logo.png' alt='ScholarStream logo' className='ss-logo-img' />
            <span className='ss-logo-name'><span className='ss-name-gold'>Scholar</span><span className='ss-name-tint'>Stream</span></span>
          </Link>
        </div>
        <Menu theme='dark' mode='horizontal' className='ss-menu' selectedKeys={[selected]} items={items} />
        {token ? (
          <div className='ss-notif-wrap'>
            <button className='ss-notif-bell' onClick={openNotifPanel} title='Notifications'>
              <span className='ss-notif-icon'>🔔</span>
              {unreadCount > 0 ? (
                <span className='ss-notif-badge'>{unreadCount > 9 ? '9+' : unreadCount}</span>
              ) : null}
            </button>
            {notifOpen ? (
              <div className='ss-notif-panel'>
                <div className='ss-notif-head'>
                  <span>Notifications</span>
                  {unreadCount > 0 ? (
                    <button className='ss-notif-markall' onClick={markAllNotifsRead}>Mark all as read</button>
                  ) : null}
                </div>
                {notifs.length === 0 ? (
                  <div className='ss-notif-empty'>No new notifications.</div>
                ) : (
                  <ul className='ss-notif-list'>
                    {notifs.map((n) => (
                      <li
                        key={n.id}
                        className={n.read ? 'ss-notif-item' : 'ss-notif-item ss-notif-unread'}
                        onClick={() => openNotif(n)}
                      >
                        <span className='ss-notif-dot' />
                        <div className='ss-notif-body'>
                          <div className='ss-notif-title'>{n.title}</div>
                          <div className='ss-notif-msg'>{n.message}</div>
                          <div className='ss-notif-time'>{relTime(n.createdAt)}</div>
                        </div>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            ) : null}
          </div>
        ) : null}
        <button className='ss-theme-toggle' onClick={toggleTheme}>
          <span className='ss-toggle-icon'>{theme === 'light' ? '☾' : '☀'}</span>
          <span>{theme === 'light' ? 'Night mode' : 'Day mode'}</span>
        </button>
        {token ? (
          <Tag className='ss-user-tag'>
            {username || 'user'}
            {role ? ' - ' + role.replace('ROLE_', '') : ''}
          </Tag>
        ) : null}
      </header>
      <Content className='ss-content'>{children}</Content>
      <Footer className='ss-footer'>ScholarStream - Academic Paper Management System</Footer>
    </Layout>
  );
};

export default MainLayout;
