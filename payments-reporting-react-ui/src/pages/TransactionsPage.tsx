import { useEffect, useMemo, useState } from 'react'
import { getTransactions } from '../api'

const pageSizeOptions = [10, 20, 50, 100]

export default function TransactionsPage({ token }: { token: string }) {
  const [account, setAccount] = useState('')
  const [status, setStatus] = useState('')
  const [sourceFileId, setSourceFileId] = useState('')
  const [railType, setRailType] = useState('')
  const [searchText, setSearchText] = useState('')
  const [items, setItems] = useState<any[]>([])
  const [selectedTransaction, setSelectedTransaction] = useState<any | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const [currentPage, setCurrentPage] = useState(1)
  const [pageSize, setPageSize] = useState(10)

  useEffect(() => {
    search().catch(() => undefined)
  }, [token])

  async function search() {
    try {
      setLoading(true)
      setError('')
      const params = new URLSearchParams()
      if (account.trim()) params.set('account', account.trim())
      if (status.trim()) params.set('status', status.trim())
      if (sourceFileId.trim()) params.set('sourceFileId', sourceFileId.trim())
      if (railType.trim()) params.set('railType', railType.trim())
      const data = await getTransactions(token, params.toString() ? `?${params.toString()}` : '')
      const nextItems = Array.isArray(data) ? data : Array.isArray(data?.content) ? data.content : []
      setItems(nextItems)
      setCurrentPage(1)
    } catch (searchError: any) {
      setError(searchError.message || 'Search failed')
    } finally {
      setLoading(false)
    }
  }

  function clearFilters() {
    setAccount('')
    setStatus('')
    setSourceFileId('')
    setRailType('')
    setSearchText('')
    setCurrentPage(1)
    setSelectedTransaction(null)
  }

  const filteredItems = useMemo(() => {
    const term = searchText.trim().toLowerCase()
    if (!term) {
      return items
    }

    return items.filter((row) =>
      [
        row.id,
        row.sourceFileId,
        row.accountNumber,
        row.account,
        row.status,
        row.railType,
        row.transactionCode,
        row.traceNumber,
        row.referenceNumber,
        row.secCode,
        row.companyName,
        row.companyId,
        row.companyEntryDescription,
        row.senderName,
        row.receiverName,
        row.individualName,
        row.individualIdNumber,
        row.receivingDfiId,
      ]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(term)),
    )
  }, [items, searchText])

  const summary = useMemo(() => {
    return filteredItems.reduce(
      (result, row) => {
        const amount = Number(row.amount || 0)
        result.total += 1
        result.files.add(String(row.sourceFileId || ''))
        if (String(row.railType || '').toUpperCase() === 'ACH') {
          result.ach += 1
        }
        if (String(row.railType || '').toUpperCase() === 'WIRE') {
          result.wire += 1
        }
        if (String(row.railType || '').toUpperCase() === 'BAI2') {
          result.bai2 += 1
        }
        if (String(row.debitCreditFlag || '').toUpperCase().startsWith('C')) {
          result.credits += amount
        } else {
          result.debits += amount
        }
        return result
      },
      {
        total: 0,
        ach: 0,
        wire: 0,
        bai2: 0,
        credits: 0,
        debits: 0,
        files: new Set<string>(),
      },
    )
  }, [filteredItems])

  const totalPages = Math.max(1, Math.ceil(filteredItems.length / pageSize))
  const safeCurrentPage = Math.min(currentPage, totalPages)
  const pageStart = (safeCurrentPage - 1) * pageSize
  const pagedItems = filteredItems.slice(pageStart, pageStart + pageSize)

  return (
    <>
      <div className="page-stack">
        <article className="card">
          <div className="panel-header">
            <div>
              <div className="panel-title">Transactions explorer</div>
              <div className="small">Investigate parsed payment activity by file, account, rail, and transaction metadata.</div>
            </div>
            <div className="row-actions">
              <button className="secondary" onClick={clearFilters}>
                Clear
              </button>
              <button className="primary" onClick={search} disabled={loading}>
                {loading ? 'Searching...' : 'Search'}
              </button>
            </div>
          </div>

          <div className="form-grid-wide">
            <div>
              <label>Account</label>
              <input value={account} onChange={(event) => setAccount(event.target.value)} placeholder="1234567890" />
            </div>
            <div>
              <label>Status</label>
              <input value={status} onChange={(event) => setStatus(event.target.value)} placeholder="PARSED or SUCCESS" />
            </div>
            <div>
              <label>Source file ID</label>
              <input value={sourceFileId} onChange={(event) => setSourceFileId(event.target.value)} placeholder="26" />
            </div>
            <div>
              <label>Rail type</label>
              <select value={railType} onChange={(event) => setRailType(event.target.value)}>
                <option value="">All rails</option>
                <option value="ACH">ACH</option>
                <option value="WIRE">WIRE</option>
                <option value="BAI2">BAI2</option>
                <option value="ISO20022">ISO20022</option>
              </select>
            </div>
            <div>
              <label>Quick contains filter</label>
              <input
                value={searchText}
                onChange={(event) => {
                  setSearchText(event.target.value)
                  setCurrentPage(1)
                }}
                placeholder="trace, reference, SEC code, company, receiver..."
              />
            </div>
            <div>
              <label>Page size</label>
              <select
                value={String(pageSize)}
                onChange={(event) => {
                  setPageSize(Number(event.target.value))
                  setCurrentPage(1)
                }}
              >
                {pageSizeOptions.map((option) => (
                  <option key={option} value={option}>
                    {option}
                  </option>
                ))}
              </select>
            </div>
          </div>

          {error && <div className="error banner-error">{error}</div>}
        </article>

        <section className="insight-grid">
          <article className="metric-card">
            <div className="small">Visible transactions</div>
            <strong>{summary.total}</strong>
          </article>
          <article className="metric-card">
            <div className="small">ACH / Wire / BAI2</div>
            <strong>{summary.ach} / {summary.wire} / {summary.bai2}</strong>
          </article>
          <article className="metric-card">
            <div className="small">Source files</div>
            <strong>{Array.from(summary.files).filter(Boolean).length}</strong>
          </article>
          <article className="metric-card">
            <div className="small">Credits / Debits</div>
            <strong>{formatCurrency(summary.credits)} / {formatCurrency(summary.debits)}</strong>
          </article>
        </section>

        <article className="card">
          <div className="panel-header">
            <div>
              <div className="panel-title">Results</div>
              <div className="small">Click a row to inspect the full transaction details, ACH fields, wire references, and raw payload.</div>
            </div>
            <span className="small">
              Showing {filteredItems.length === 0 ? 0 : pageStart + 1}-{Math.min(pageStart + pageSize, filteredItems.length)} of {filteredItems.length}
            </span>
          </div>

          <div className="table-wrap">
            <table className="table table-clickable">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>File</th>
                  <th>Rail</th>
                  <th>Account</th>
                  <th>Party</th>
                  <th>Amount</th>
                  <th>Trace / Ref</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {pagedItems.length === 0 ? (
                  <tr>
                    <td colSpan={8} className="empty-cell">
                      No transactions matched these filters yet.
                    </td>
                  </tr>
                ) : (
                  pagedItems.map((row, index) => (
                    <tr key={row.id || `${row.traceNumber || row.referenceNumber || 'tx'}-${index}`} onClick={() => setSelectedTransaction(row)}>
                      <td>{row.id || '-'}</td>
                      <td>{row.sourceFileId || '-'}</td>
                      <td>
                        <span className="badge">{row.railType || 'UNKNOWN'}</span>
                      </td>
                      <td>{row.accountNumber || row.account || '-'}</td>
                      <td>{partyLabel(row)}</td>
                      <td>{formatAmountWithDirection(row)}</td>
                      <td>{row.traceNumber || row.referenceNumber || '-'}</td>
                      <td>
                        <span className="badge">{row.status || 'UNKNOWN'}</span>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>

          {filteredItems.length > 0 ? (
            <div className="simple-actions" style={{ justifyContent: 'space-between', marginTop: 12 }}>
              <span className="small">Use the quick filter to narrow within the current result set without hitting the backend again.</span>
              <div className="row-actions">
                <button className="secondary" onClick={() => setCurrentPage((page) => Math.max(1, page - 1))} disabled={safeCurrentPage === 1}>
                  Previous
                </button>
                <span className="small">Page {safeCurrentPage} of {totalPages}</span>
                <button className="secondary" onClick={() => setCurrentPage((page) => Math.min(totalPages, page + 1))} disabled={safeCurrentPage === totalPages}>
                  Next
                </button>
              </div>
            </div>
          ) : null}
        </article>
      </div>

      {selectedTransaction ? (
        <div className="modal-backdrop" onClick={() => setSelectedTransaction(null)}>
          <div className="modal-card" onClick={(event) => event.stopPropagation()}>
            <div className="panel-header">
              <div>
                <div className="panel-title">Transaction details</div>
                <div className="small">Transaction {selectedTransaction.id || '-'} from file {selectedTransaction.sourceFileId || '-'}</div>
              </div>
              <button className="secondary" onClick={() => setSelectedTransaction(null)}>
                Close
              </button>
            </div>

            <div className="result-stack">
              <div className="result-grid">
                <div className="result-box">
                  <div className="small">Rail / status</div>
                  <strong>{selectedTransaction.railType || 'UNKNOWN'} / {selectedTransaction.status || 'UNKNOWN'}</strong>
                </div>
                <div className="result-box">
                  <div className="small">Account / amount</div>
                  <strong>{selectedTransaction.accountNumber || '-'} / {formatAmountWithDirection(selectedTransaction)}</strong>
                </div>
                <div className="result-box">
                  <div className="small">Source file / trace</div>
                  <strong>{selectedTransaction.sourceFileId || '-'} / {selectedTransaction.traceNumber || selectedTransaction.referenceNumber || '-'}</strong>
                </div>
              </div>

              <div className="split-layout">
                <div className="list-panel transaction-detail-list">
                  <div className="list-row">
                    <strong>Identifiers</strong>
                    <div className="small">Transaction code: {selectedTransaction.transactionCode || '-'}</div>
                    <div className="small">Reference number: {selectedTransaction.referenceNumber || '-'}</div>
                    <div className="small">Debit / credit: {selectedTransaction.debitCreditFlag || '-'}</div>
                    <div className="small">Currency: {selectedTransaction.currencyCode || 'USD'}</div>
                  </div>
                  <div className="list-row">
                    <strong>Parties</strong>
                    <div className="small">Sender: {selectedTransaction.senderName || selectedTransaction.companyName || '-'}</div>
                    <div className="small">Receiver: {selectedTransaction.receiverName || selectedTransaction.individualName || '-'}</div>
                    <div className="small">Individual ID: {selectedTransaction.individualIdNumber || '-'}</div>
                    <div className="small">Receiving DFI: {selectedTransaction.receivingDfiId || '-'}</div>
                  </div>
                </div>

                <div className="list-panel transaction-detail-list">
                  <div className="list-row">
                    <strong>ACH / wire details</strong>
                    <div className="small">SEC code: {selectedTransaction.secCode || '-'}</div>
                    <div className="small">Company ID: {selectedTransaction.companyId || '-'}</div>
                    <div className="small">Company entry description: {selectedTransaction.companyEntryDescription || '-'}</div>
                    <div className="small">Effective date: {selectedTransaction.effectiveDate || selectedTransaction.valueDate || '-'}</div>
                  </div>
                  <div className="list-row">
                    <strong>Names and notes</strong>
                    <div className="small">Company name: {selectedTransaction.companyName || '-'}</div>
                    <div className="small">Transaction description: {selectedTransaction.transactionDescription || '-'}</div>
                    <div className="small">Other data: {selectedTransaction.otherData || '-'}</div>
                    <div className="small">Created: {formatDateTime(selectedTransaction.createdAt)}</div>
                  </div>
                </div>
              </div>

              <div>
                <label>Raw payload</label>
                <pre className="response-panel compact">{formatPayload(selectedTransaction.rawPayloadJson || selectedTransaction)}</pre>
              </div>
            </div>
          </div>
        </div>
      ) : null}
    </>
  )
}

function partyLabel(row: any) {
  return row.receiverName || row.individualName || row.senderName || row.companyName || '-'
}

function formatAmountWithDirection(row: any) {
  const amount = Number(row.amount || 0)
  const label = formatCurrency(amount)
  const direction = String(row.debitCreditFlag || '').toUpperCase()
  if (!direction) {
    return label
  }
  return `${label} ${direction.startsWith('C') ? 'CR' : 'DR'}`
}

function formatCurrency(value: number) {
  if (!Number.isFinite(value)) {
    return '-'
  }

  return new Intl.NumberFormat(undefined, {
    style: 'currency',
    currency: 'USD',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(value)
}

function formatDateTime(value?: string | null) {
  if (!value) {
    return '-'
  }

  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return value
  }

  return date.toLocaleString()
}

function formatPayload(value: unknown) {
  if (typeof value === 'string') {
    try {
      return JSON.stringify(JSON.parse(value), null, 2)
    } catch {
      return value
    }
  }

  try {
    return JSON.stringify(value, null, 2)
  } catch {
    return String(value)
  }
}
