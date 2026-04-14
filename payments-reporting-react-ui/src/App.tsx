import { useEffect, useMemo, useState } from 'react'
import { getApiCapabilities, getStoredApiBase, login, setStoredApiBase, type ApiCapabilities } from './api'
import DashboardPage from './pages/DashboardPage'
import UploadPage from './pages/UploadPage'
import TransactionsPage from './pages/TransactionsPage'
import ReportsPage from './pages/ReportsPage'
import ReplayPage from './pages/ReplayPage'
import TemplatesPage from './pages/TemplatesPage'

type Tab = 'dashboard' | 'upload' | 'reports' | 'templates' | 'transactions' | 'replay'

const NAV_ITEMS: Array<{ id: Tab; label: string; caption: string }> = [
  { id: 'dashboard', label: 'Dashboard', caption: 'Health and routing' },
  { id: 'upload', label: 'Upload', caption: 'File intake and status' },
  { id: 'reports', label: 'Reports', caption: 'Generate and preview' },
  { id: 'templates', label: 'Templates', caption: 'Automation patterns' },
  { id: 'transactions', label: 'Transactions', caption: 'Payment lookup' },
  { id: 'replay', label: 'Replay', caption: 'Recovery history' },
]

const DEFAULT_CAPABILITIES: ApiCapabilities = {
  files: true,
  reports: true,
  templates: true,
  transactions: true,
  replay: true,
}

const TAB_META: Record<Tab, { title: string; subtitle: string }> = {
  dashboard: {
    title: 'Operations Dashboard',
    subtitle: 'Use one workspace for file intake, reporting, transactions, and recovery.',
  },
  upload: {
    title: 'Upload Files',
    subtitle: 'Send a payment file to the gateway and check the saved response.',
  },
  reports: {
    title: 'Generate Reports',
    subtitle: 'Run a report and see the final status, file path, and backend response clearly.',
  },
  templates: {
    title: 'Report Templates',
    subtitle: 'Create tenant-scoped templates with accounts, recipients, trigger mode, and a simple run-now action.',
  },
  transactions: {
    title: 'Transactions',
    subtitle: 'Search current transactions from the parser service.',
  },
  replay: {
    title: 'Replay History',
    subtitle: 'Load replay approval history from the replay service.',
  },
}

function getDefaultApiMessage() {
  return 'Using the current site origin when this field is blank.'
}

export default function App() {
  const [token, setToken] = useState(localStorage.getItem('token') || '')
  const [tab, setTab] = useState<Tab>('dashboard')
  const [username, setUsername] = useState('admin')
  const [password, setPassword] = useState('admin123')
  const [error, setError] = useState('')
  const [loggingIn, setLoggingIn] = useState(false)
  const [capabilities, setCapabilities] = useState<ApiCapabilities>(DEFAULT_CAPABILITIES)
  const [capabilityMessage, setCapabilityMessage] = useState('')
  const [apiBaseInput, setApiBaseInput] = useState(getStoredApiBase())
  const [apiMessage, setApiMessage] = useState(getDefaultApiMessage())
  const connectionMode = apiBaseInput.trim() ? 'direct' : 'proxy'
  const todayLabel = new Intl.DateTimeFormat(undefined, {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  }).format(new Date())

  const supportedTabs = useMemo(() => {
    return {
      dashboard: true,
      upload: capabilities.files,
      reports: capabilities.reports,
      templates: capabilities.templates,
      transactions: capabilities.transactions,
      replay: capabilities.replay,
    } satisfies Record<Tab, boolean>
  }, [capabilities])

  useEffect(() => {
    if (!token) {
      setCapabilities(DEFAULT_CAPABILITIES)
      setCapabilityMessage('')
      return
    }

    let cancelled = false

    getApiCapabilities(token)
      .then((nextCapabilities) => {
        if (cancelled) {
          return
        }

        setCapabilities(nextCapabilities)
        const missing = Object.entries(nextCapabilities)
          .filter(([, enabled]) => !enabled)
          .map(([key]) => key)

        setCapabilityMessage(
          missing.length > 0
            ? `Current backend is missing these modules: ${missing.join(', ')}. Unsupported tabs have been disabled.`
            : '',
        )
      })
      .catch(() => {
        if (cancelled) {
          return
        }

        setCapabilities(DEFAULT_CAPABILITIES)
        setCapabilityMessage('')
      })

    return () => {
      cancelled = true
    }
  }, [token, apiBaseInput])

  useEffect(() => {
    if (!supportedTabs[tab]) {
      setTab('dashboard')
    }
  }, [supportedTabs, tab])

  async function handleLogin() {
    try {
      setLoggingIn(true)
      setError('')
      const res = await login(username, password)
      localStorage.setItem('token', res.token)
      setToken(res.token)
    } catch (loginError: any) {
      setError(loginError.message || 'Login failed')
    } finally {
      setLoggingIn(false)
    }
  }

  function logout() {
    localStorage.removeItem('token')
    setToken('')
  }

  function saveApiBase() {
    setStoredApiBase(apiBaseInput)
    setApiMessage(apiBaseInput.trim() ? `API base saved: ${apiBaseInput.trim()}` : getDefaultApiMessage())
  }

  if (!token) {
    return (
      <div className="auth-shell">
        <div className="auth-panel">
          <h1>Payments Reporting</h1>
          <p className="small">Sign in with the local demo account to use upload and report tools.</p>
          <div className="form-grid">
            <div>
              <label>Username</label>
              <input value={username} onChange={(event) => setUsername(event.target.value)} />
            </div>
            <div>
              <label>Password</label>
              <input type="password" value={password} onChange={(event) => setPassword(event.target.value)} />
            </div>
          </div>
          <div className="auth-actions">
            <button className="primary" onClick={handleLogin} disabled={loggingIn}>
              {loggingIn ? 'Signing in...' : 'Enter workspace'}
            </button>
            <span className="small">Default credentials: admin / admin123</span>
          </div>
          {error && <div className="error banner-error">{error}</div>}
        </div>
      </div>
    )
  }

  const activeMeta = TAB_META[tab]

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="sidebar-brand">
          <span className="sidebar-kicker">Payments operations</span>
          <h1>Payments Control</h1>
          <p className="sidebar-subtitle">Upload, report, automate, and recover from one place.</p>
        </div>

        <div className="sidebar-section-label">Navigation</div>

        <nav className="nav-stack">
          {NAV_ITEMS.map((item) => (
            <button
              key={item.id}
              className={`nav-button ${tab === item.id ? 'active' : ''}`}
              onClick={() => setTab(item.id)}
              disabled={!supportedTabs[item.id]}
              title={supportedTabs[item.id] ? item.caption : `${item.label} is not available on the current backend`}
            >
              <span className="nav-label">{item.label}</span>
              <span className="nav-caption">{item.caption}</span>
            </button>
          ))}
        </nav>

        <div className="sidebar-footer">
          <div className="user-badge">
            <div className="user-badge-mark">{username.slice(0, 1).toUpperCase()}</div>
            <div>
              <div className="user-name">{username}</div>
              <div className="user-subtitle">Local admin session</div>
            </div>
          </div>
          <button className="ghost-button sidebar-logout" onClick={logout}>
            Logout
          </button>
        </div>
      </aside>

      <main className="main-content">
        <section className="page-header page-header-card">
          <div className="page-header-main">
            <span className="page-header-eyebrow">Payments reporting platform</span>
            <h2>{activeMeta.title}</h2>
            <p>{activeMeta.subtitle}</p>
          </div>
          <div className="page-header-aside">
            <div className="header-chip-group">
              <span className="header-chip header-chip-dark">Workspace</span>
              <span className="header-chip">{activeMeta.title}</span>
              <span className={`header-chip ${connectionMode === 'proxy' ? 'header-chip-good' : 'header-chip-warn'}`}>
                {connectionMode === 'proxy' ? 'Proxy routing' : 'Direct routing'}
              </span>
            </div>
            <div className="page-header-date">{todayLabel}</div>
          </div>
        </section>

        {capabilityMessage ? <div className="banner-error">{capabilityMessage}</div> : null}

        {tab === 'dashboard' && (
          <DashboardPage
            apiBaseInput={apiBaseInput}
            apiMessage={apiMessage}
            connectionMode={connectionMode}
            onApiBaseChange={setApiBaseInput}
            onSaveApiBase={saveApiBase}
          />
        )}
        {tab === 'upload' && <UploadPage token={token} />}
        {tab === 'reports' && <ReportsPage token={token} />}
        {tab === 'templates' && <TemplatesPage token={token} />}
        {tab === 'transactions' && <TransactionsPage token={token} />}
        {tab === 'replay' && <ReplayPage token={token} />}
      </main>
    </div>
  )
}
