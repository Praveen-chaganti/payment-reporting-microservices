import { useState } from 'react'
import { getReplayHistory } from '../api'

export default function ReplayPage({ token }: { token: string }) {
  const [rows, setRows] = useState<any[]>([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  async function load() {
    try {
      setLoading(true)
      setError('')
      const data = await getReplayHistory(token)
      setRows(Array.isArray(data) ? data : data.content || [])
    } catch (loadError: any) {
      setError(loadError.message || 'Replay load failed')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="page-stack">
      <article className="card">
        <div className="panel-header">
          <div>
            <div className="panel-title">Replay monitor</div>
            <div className="small">Pull the latest replay history and surface exception work for follow-up.</div>
          </div>
          <button className="primary" onClick={load} disabled={loading}>
            {loading ? 'Loading...' : 'Load replay history'}
          </button>
        </div>
        {error && <div className="error banner-error">{error}</div>}
      </article>

      <article className="card">
        <table className="table">
          <thead>
            <tr>
              <th>ID</th>
              <th>Source File</th>
              <th>Status</th>
              <th>Requested By</th>
              <th>Approver</th>
            </tr>
          </thead>
          <tbody>
            {rows.length === 0 ? (
              <tr>
                <td colSpan={5} className="empty-cell">
                  No replay records loaded yet.
                </td>
              </tr>
            ) : (
              rows.map((row, index) => (
                <tr key={row.id || index}>
                  <td>{row.id || '-'}</td>
                  <td>{row.sourceFileId || row.fileId || '-'}</td>
                  <td>
                    <span className="badge">{row.status || 'PENDING_APPROVAL'}</span>
                  </td>
                  <td>{row.requestedBy || '-'}</td>
                  <td>{row.approver || '-'}</td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </article>
    </div>
  )
}
