type DashboardPageProps = {
  apiBaseInput: string
  apiMessage: string
  connectionMode: 'proxy' | 'direct'
  onApiBaseChange: (value: string) => void
  onSaveApiBase: () => void
}

const workspaceSections = [
  {
    title: 'Upload files',
    detail: 'Submit ACH, wire, ISO 20022, and BAI2 files and check parser status quickly.',
  },
  {
    title: 'Generate reports',
    detail: 'Run PDF, CSV, or TXT output and preview successful PDFs directly in the app.',
  },
  {
    title: 'Manage templates',
    detail: 'Manage schedules, upload triggers, and notification recipients for recurring delivery.',
  },
]

export default function DashboardPage({
  apiBaseInput,
  apiMessage,
  connectionMode,
  onApiBaseChange,
  onSaveApiBase,
}: DashboardPageProps) {
  return (
    <div className="page-stack">
      <section className="split-layout">
        <article className="card dashboard-main-card">
          <div className="panel-header">
            <div>
              <div className="panel-title">Workspace overview</div>
              <div className="small">Core flows for intake, reporting, and automation.</div>
            </div>
            <span className="status-pill">Ready</span>
          </div>

          <div className="dashboard-section-list">
            {workspaceSections.map((section) => (
              <div key={section.title} className="dashboard-section-item">
                <div className="dashboard-section-mark" />
                <div>
                  <strong>{section.title}</strong>
                  <div className="small">{section.detail}</div>
                </div>
              </div>
            ))}
          </div>
        </article>

        <article className="card dashboard-side-card">
          <div className="panel-header">
            <div>
              <div className="panel-title">Gateway routing</div>
              <div className="small">Use the proxy for local work or point the UI at a specific backend.</div>
            </div>
            <span className={`status-pill ${connectionMode === 'proxy' ? 'status-proxy' : 'status-direct'}`}>
              {connectionMode === 'proxy' ? 'Proxy mode' : 'Direct mode'}
            </span>
          </div>

            <div className="gateway-card-copy">
            <div className="gateway-route-banner compact">
              <strong>{connectionMode === 'proxy' ? 'Recommended path' : 'Custom target'}</strong>
              <span className="small">
                {connectionMode === 'proxy'
                  ? 'Leave the field blank for local or hosted same-origin routing.'
                  : 'Use a direct base only when you want to target a specific backend host.'}
              </span>
            </div>

            <div className="gateway-quick-actions">
              <button className={`secondary ${connectionMode === 'proxy' ? 'gateway-option-active' : ''}`} onClick={() => onApiBaseChange('')}>
                Use proxy
              </button>
              <button
                className={`secondary ${apiBaseInput.trim() === 'http://localhost:8080' || apiBaseInput.trim() === 'http://localhost:18080' ? 'gateway-option-active' : ''}`}
                onClick={() => onApiBaseChange('http://localhost:8080')}
              >
                Local gateway
              </button>
            </div>

            <div>
              <label>API base URL</label>
              <input
                placeholder="Leave blank to use the current site origin"
                value={apiBaseInput}
                onChange={(event) => onApiBaseChange(event.target.value)}
              />
            </div>

            <div className="gateway-footer">
              <button className="primary" onClick={onSaveApiBase}>
                Save connection
              </button>
              <div className="small">{apiMessage}</div>
            </div>
          </div>
        </article>
      </section>
    </div>
  )
}
