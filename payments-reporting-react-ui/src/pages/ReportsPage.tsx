import { useEffect, useState } from 'react'
import { getFiles, getReportDownloadUrl, getReportPreviewUrl, runReport } from '../api'

const achSubtypeOptions = ['ALL', 'CCD', 'PPD', 'WEB', 'TEL', 'IAT', 'CTX']

const templates = [
  { id: '1', name: 'ACH Operations', description: 'ACH-specific detail including trace number, entry code, debit or credit flag, and effective date.' },
  { id: '4', name: 'ACH Addenda', description: 'Show ACH entries that carry addenda or remittance text, including addenda type and payment-related information.' },
  { id: '5', name: 'ACH Batch Summary', description: 'Summarize ACH batches by company, SEC code, entry count, addenda count, and debit or credit totals.' },
  { id: '6', name: 'ACH File Summary', description: 'Summarize ACH file-level origin, destination, creation time, batch count, and overall debit or credit totals.' },
  { id: '7', name: 'ACH Returns / NOC', description: 'ACH returns and change notices using parsed return or change codes, original trace, original DFI, and corrected data when available.' },
  { id: '8', name: 'ACH Exceptions', description: 'ACH transactions flagged for review or carrying non-success processing states.' },
  { id: '2', name: 'Wire Transfers', description: 'Wire-specific detail including reference, sender, receiver, value date, and settlement status.' },
  { id: '10', name: 'BAI2 Account Activity', description: 'BAI2 treasury statement activity with account, transaction code, reference, posting date, and debit or credit amount detail.' },
  { id: '11', name: 'BAI2 Opening Balance', description: 'Dedicated BAI2 report that highlights the opening ledger balance for each account in the selected file.' },
  { id: '12', name: 'BAI2 Closing Balance', description: 'Dedicated BAI2 report that highlights the closing ledger balance for each account in the selected file.' },
  { id: '13', name: 'BAI2 Available Balance', description: 'Dedicated BAI2 report that highlights the available balance for each account in the selected file.' },
  { id: '9', name: 'ISO 20022 Payments', description: 'ISO 20022 payment activity across pacs, pain, and camt messages with message type, reference, parties, banks, and value date details.' },
  { id: '3', name: 'Payments Overview', description: 'Combined cross-rail report with separate ACH, wire, BAI2, and ISO 20022 sections when data is available.' },
]

const achTemplateIds = new Set(['1', '4', '5', '6', '7', '8'])

function reportTypeForTemplate(templateId: string) {
  switch (templateId) {
    case '5':
      return 'BATCH_SUMMARY'
    case '6':
    case '3':
    case '11':
    case '12':
    case '13':
      return 'FILE_SUMMARY'
    case '7':
    case '8':
      return 'EXCEPTION_ERROR'
    default:
      return 'TRANSACTION_DETAIL'
  }
}

function isoDate(offsetDays = 0) {
  const date = new Date()
  date.setDate(date.getDate() + offsetDays)
  return date.toISOString().slice(0, 10)
}

export default function ReportsPage({ token }: { token: string }) {
  const [templateId, setTemplateId] = useState('1')
  const [achSubtype, setAchSubtype] = useState('ALL')
  const [format, setFormat] = useState('PDF')
  const [accounts, setAccounts] = useState('')
  const [files, setFiles] = useState<any[]>([])
  const [selectedSourceFileId, setSelectedSourceFileId] = useState('')
  const [dateFrom, setDateFrom] = useState(isoDate(-30))
  const [dateTo, setDateTo] = useState(isoDate())
  const [result, setResult] = useState<any | null>(null)
  const [error, setError] = useState('')
  const [running, setRunning] = useState(false)

  useEffect(() => {
    getFiles(token)
      .then((allFiles) => {
        const orderedFiles = Array.isArray(allFiles) ? [...allFiles].sort((left, right) => Number(right.id || 0) - Number(left.id || 0)) : []
        setFiles(orderedFiles)
        if (orderedFiles.length > 0 && !selectedSourceFileId) {
          setSelectedSourceFileId(String(orderedFiles[0].id))
        }
      })
      .catch(() => undefined)
  }, [token])

  const payload = {
    templateId: Number(templateId),
    reportType: reportTypeForTemplate(templateId),
    outputFormat: format,
    accounts: accounts
      .split(',')
      .map((value) => value.trim())
      .filter(Boolean),
    filters: {
      dateFrom,
      dateTo,
      sourceFileId: selectedSourceFileId || undefined,
      achSubtype: achTemplateIds.has(templateId) ? achSubtype : undefined,
    },
  }

  const selectedTemplate = templates.find((template) => template.id === templateId) || templates[0]

  async function submit() {
    try {
      setRunning(true)
      setError('')
      const res = await runReport(token, payload)
      setResult(res)
      if (res?.status && res.status !== 'SUCCESS') {
        setError(res.errorMessage || `Report finished with status ${res.status}`)
      }
    } catch (reportError: any) {
      setError(reportError.message || 'Report failed')
      setResult(null)
    } finally {
      setRunning(false)
    }
  }

  return (
    <div className="page-stack">
      <article className="card reports-config-card">
        <div className="panel-header">
          <div>
            <div className="panel-title">Report configuration</div>
            <div className="small">Choose a report, narrow the data scope, and generate a preview-ready output.</div>
          </div>
        </div>

        <div className="reports-compact-header">
          <div className="reports-compact-copy">
            <span className="eyebrow">Selected report</span>
            <h3>{selectedTemplate.name}</h3>
            <p>{selectedTemplate.description}</p>
          </div>
          <div className="reports-compact-meta">
            <span className="template-chip">Format: {format}</span>
            <span className="template-chip">Scope: {selectedSourceFileId ? `File #${selectedSourceFileId}` : 'All files'}</span>
            <span className="template-chip">Window: {dateFrom} to {dateTo}</span>
          </div>
        </div>

        <div className="reports-form-grid">
          <div>
            <label>Template</label>
            <select value={templateId} onChange={(event) => setTemplateId(event.target.value)}>
              {templates.map((template) => (
                <option key={template.id} value={template.id}>
                  {template.name}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label>Format</label>
            <select value={format} onChange={(event) => setFormat(event.target.value)}>
              <option>PDF</option>
              <option>CSV</option>
              <option>TXT</option>
            </select>
          </div>
          <div>
            <label>Uploaded file</label>
            <select value={selectedSourceFileId} onChange={(event) => setSelectedSourceFileId(event.target.value)}>
              <option value="">All uploaded files</option>
              {files.map((file) => (
                <option key={file.id} value={String(file.id)}>
                  {file.fileName || `File ${file.id}`} (#{file.id})
                </option>
              ))}
            </select>
          </div>
          {achTemplateIds.has(templateId) ? (
            <div>
              <label>ACH subtype</label>
              <select value={achSubtype} onChange={(event) => setAchSubtype(event.target.value)}>
                {achSubtypeOptions.map((option) => (
                  <option key={option} value={option}>
                    {option === 'ALL' ? 'All ACH types' : option}
                  </option>
                ))}
              </select>
            </div>
          ) : null}
          <div>
            <label>Start date</label>
            <input type="date" value={dateFrom} onChange={(event) => setDateFrom(event.target.value)} />
          </div>
          <div>
            <label>End date</label>
            <input type="date" value={dateTo} onChange={(event) => setDateTo(event.target.value)} />
          </div>
        </div>

        <div style={{ marginTop: 16 }}>
          <label>Accounts</label>
          <input value={accounts} onChange={(event) => setAccounts(event.target.value)} placeholder="Optional comma-separated accounts" />
        </div>

        <div className="reports-actions-row" style={{ marginTop: 16 }}>
          <button className="primary" onClick={submit} disabled={running}>
            {running ? 'Generating...' : 'Generate report'}
          </button>
          <span className="small">PDF opens inline after success. CSV and TXT stay downloadable from the result panel.</span>
        </div>

        {error && <div className="error banner-error">{error}</div>}
      </article>

      <article className="card reports-result-card">
        <div className="panel-header">
          <div>
            <div className="panel-title">Report result</div>
            <div className="small">Status, delivery actions, and a refined preview frame for reviewing generated output.</div>
          </div>
        </div>

        {result ? (
          <div className="result-stack">
            <div className="result-grid">
              <div className="result-box">
                <span className="small">Status</span>
                <strong>{result.status || 'Unknown'}</strong>
              </div>
              <div className="result-box">
                <span className="small">Run ID</span>
                <strong>{result.id || '-'}</strong>
              </div>
              <div className="result-box">
                <span className="small">Format</span>
                <strong>{result.outputFormat || format}</strong>
              </div>
            </div>
            <div>
              <label>Generated file</label>
              <input readOnly value={result.generatedFilePath || 'No file path returned'} />
            </div>
            {result.status === 'SUCCESS' && result.id ? (
              <div className="result-stack">
                <div className="reports-result-toolbar">
                  <a className="primary button-link" href={getReportDownloadUrl(result.id)} target="_blank" rel="noreferrer">
                    {format === 'PDF' ? 'Download PDF' : `Download ${format}`}
                  </a>
                  {format === 'PDF' ? (
                    <a className="secondary button-link" href={getReportPreviewUrl(result.id)} target="_blank" rel="noreferrer">
                      Open in new tab
                    </a>
                  ) : null}
                  <span className="small">Preview stays in the app for PDF reports. Export formats remain downloadable.</span>
                </div>
                {format === 'PDF' ? (
                  <div className="report-preview-stage">
                    <label>Report preview</label>
                    <iframe
                      key={result.id}
                      className="report-preview"
                      src={getReportPreviewUrl(result.id)}
                      title={`Report preview ${result.id}`}
                    />
                  </div>
                ) : null}
              </div>
            ) : null}
            <pre className="response-panel compact">{JSON.stringify(result, null, 2)}</pre>
          </div>
        ) : (
          <div className="empty-state">Run a report to see the response here.</div>
        )}
      </article>
    </div>
  )
}
