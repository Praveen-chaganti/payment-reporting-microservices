import { useEffect, useRef, useState } from 'react'
import { downloadUploadedFile, fileOutUploadedFile, getFileLoadErrors, getFileLoadEvents, getFileLoadSummary, getFiles, getUploadedFileText, purgeFileLoadData, retryFileProcessing, uploadFile } from '../api'

const pageSizeOptions = [10, 20, 50, 100]

const fileTypeNotes: Record<string, string> = {
  NACHA: 'ACH batches and payroll files with validation-sensitive record structures.',
  BAI2: 'Cash positioning and account activity statements for treasury reporting.',
  WIRE: 'Urgent transfer instructions with high-value review expectations.',
  RTP: 'Real-time payment messages where immediate acknowledgement matters.',
  ISO20022: 'Structured XML-based messages for modern payment orchestration.',
}

function inferFileType(value?: string | null) {
  const normalized = String(value || '').toLowerCase()

  if (!normalized) {
    return ''
  }
  if (normalized.endsWith('.pacs.xml') || normalized.endsWith('.pain.xml') || normalized.endsWith('.camt.xml') || normalized.endsWith('.iso20022.xml') || normalized.endsWith('.xml')) {
    return 'ISO20022'
  }
  if (normalized.endsWith('.wire.json')) {
    return 'WIRE'
  }
  if (normalized.endsWith('.rtp.json')) {
    return 'RTP'
  }
  if (normalized.endsWith('.ach') || normalized.endsWith('.nacha')) {
    return 'NACHA'
  }
  if (normalized.endsWith('.bai') || normalized.endsWith('.bai2')) {
    return 'BAI2'
  }
  return ''
}

export default function UploadPage({ token }: { token: string }) {
  const [type, setType] = useState('NACHA')
  const [file, setFile] = useState<File | null>(null)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [responseBody, setResponseBody] = useState('')
  const [uploadResult, setUploadResult] = useState<any | null>(null)
  const [uploading, setUploading] = useState(false)
  const [files, setFiles] = useState<any[]>([])
  const [currentPage, setCurrentPage] = useState(1)
  const [pageSize, setPageSize] = useState(10)
  const [loadingFiles, setLoadingFiles] = useState(false)
  const [selectedFileId, setSelectedFileId] = useState<string>('')
  const [selectedEvents, setSelectedEvents] = useState<any[]>([])
  const [selectedErrors, setSelectedErrors] = useState<any[]>([])
  const [loadingDetails, setLoadingDetails] = useState(false)
  const [uploadResultOpen, setUploadResultOpen] = useState(false)
  const [previewOpen, setPreviewOpen] = useState(false)
  const [previewLoading, setPreviewLoading] = useState(false)
  const [previewError, setPreviewError] = useState('')
  const [previewContent, setPreviewContent] = useState('')
  const [previewContentType, setPreviewContentType] = useState('')
  const [downloadingFileId, setDownloadingFileId] = useState<string>('')
  const [retryingFileId, setRetryingFileId] = useState<string>('')
  const [filingOutFileId, setFilingOutFileId] = useState<string>('')
  const reuploadInputRef = useRef<HTMLInputElement | null>(null)
  const selectedFile = files.find((entry) => String(entry.id) === selectedFileId) || null
  const selectedParserStatus = String(selectedFile?.loadSummary?.latestStatus || 'PENDING').toUpperCase()

  async function loadFiles(preferredFileId?: string) {
    try {
      setLoadingFiles(true)
      const allFiles = await getFiles(token)
      const orderedFiles = Array.isArray(allFiles) ? [...allFiles].sort((left, right) => Number(right.id || 0) - Number(left.id || 0)) : []
      const filesWithSummary = await Promise.all(
        orderedFiles.map(async (entry) => {
          try {
            const summary = await getFileLoadSummary(token, entry.id)
            return { ...entry, loadSummary: summary }
          } catch {
            return { ...entry, loadSummary: null }
          }
        }),
      )
      setFiles(filesWithSummary)
      const nextSelectedId = preferredFileId || selectedFileId || String(filesWithSummary[0]?.id || '')
      if (nextSelectedId) {
        setSelectedFileId(nextSelectedId)
      }
      const selectedIndex = filesWithSummary.findIndex((entry) => String(entry.id) === nextSelectedId)
      setCurrentPage(selectedIndex >= 0 ? Math.floor(selectedIndex / pageSize) + 1 : 1)
    } finally {
      setLoadingFiles(false)
    }
  }

  async function loadDetails(sourceFileId: string) {
    if (!sourceFileId) {
      setSelectedEvents([])
      setSelectedErrors([])
      return
    }

    try {
      setLoadingDetails(true)
      const [events, errors] = await Promise.all([getFileLoadEvents(token, sourceFileId), getFileLoadErrors(token, sourceFileId)])
      setSelectedEvents(Array.isArray(events) ? events : [])
      setSelectedErrors(Array.isArray(errors) ? errors : [])
    } finally {
      setLoadingDetails(false)
    }
  }

  useEffect(() => {
    loadFiles().catch(() => undefined)
  }, [token])

  useEffect(() => {
    loadDetails(selectedFileId).catch(() => undefined)
  }, [selectedFileId, token])

  useEffect(() => {
    if (!previewOpen) {
      setPreviewError('')
      setPreviewContent('')
      setPreviewContentType('')
      setPreviewLoading(false)
    }
  }, [previewOpen])

  async function submit() {
    if (!file) {
      setError('Choose a file before starting the upload.')
      return
    }

    try {
      setUploading(true)
      setError('')
      setMessage('Uploading file to the gateway...')
      const res = await uploadFile(token, file, type)
      setUploadResult(res)
      setResponseBody(JSON.stringify(res, null, 2))
      setUploadResultOpen(true)
      setMessage(
        res?.duplicateFlag
          ? `${file.name} was already uploaded earlier. Showing the existing saved record.`
          : `Upload complete for ${file.name}`,
      )
      await loadFiles(String(res?.id || ''))
    } catch (uploadError: any) {
      setError(uploadError.message || 'Upload failed')
      setMessage('')
      setResponseBody('')
      setUploadResult(null)
      setUploadResultOpen(false)
    } finally {
      setUploading(false)
    }
  }

  async function openPreview(fileToPreview?: any) {
    const targetFile = fileToPreview || selectedFile
    if (!targetFile) {
      return
    }

    try {
      setSelectedFileId(String(targetFile.id))
      setPreviewOpen(true)
      setPreviewLoading(true)
      setPreviewError('')
      const result = await getUploadedFileText(token, targetFile.id)
      setPreviewContent(result.content)
      setPreviewContentType(result.contentType)
    } catch (previewLoadError: any) {
      setPreviewError(previewLoadError.message || 'Unable to load file preview')
      setPreviewContent('')
      setPreviewContentType('')
    } finally {
      setPreviewLoading(false)
    }
  }

  async function downloadSelectedFile() {
    if (!selectedFile) {
      return
    }

    try {
      setDownloadingFileId(String(selectedFile.id))
      setError('')
      await downloadUploadedFile(token, selectedFile.id, selectedFile.fileName || `file-${selectedFile.id}`)
    } catch (downloadError: any) {
      setError(downloadError.message || 'Unable to download this file')
    } finally {
      setDownloadingFileId('')
    }
  }

  async function reprocessSelectedFile() {
    if (!selectedFile) {
      return
    }

    const inferredFileType = inferFileType(selectedFile.fileName || selectedFile.rawStoragePath)
    const resolvedFileType =
      inferredFileType ||
      (selectedFile.fileType && String(selectedFile.fileType).toUpperCase() !== 'UNKNOWN'
        ? selectedFile.fileType
        : selectedFile.sourceChannel)

    if (!resolvedFileType || !selectedFile.rawStoragePath) {
      setError('This file does not have enough metadata to replay processing.')
      return
    }

    try {
      setRetryingFileId(String(selectedFile.id))
      setError('')
      setMessage(`Reprocessing ${selectedFile.fileName || `file ${selectedFile.id}`} with the latest parser...`)
      await retryFileProcessing(token, selectedFile.id, {
        fileType: resolvedFileType,
        objectKey: selectedFile.rawStoragePath,
        requestedBy: 'ui',
      })
      await loadFiles(String(selectedFile.id))
      await loadDetails(String(selectedFile.id))
      setMessage(`Parser replay started for ${selectedFile.fileName || `file ${selectedFile.id}`}. Use this to refresh older ACH files with the latest return and NOC parsing too.`)
    } catch (retryError: any) {
      setError(retryError.message || 'Unable to retry parser processing')
    } finally {
      setRetryingFileId('')
    }
  }

  async function fileOutSelectedFile(replacementFile?: File | null) {
    if (!selectedFile) {
      return
    }

    try {
      setFilingOutFileId(String(selectedFile.id))
      setError('')
      setMessage(`Filing out ${selectedFile.fileName || `file ${selectedFile.id}`} and clearing parsed data...`)
      await purgeFileLoadData(token, selectedFile.id)
      await fileOutUploadedFile(token, selectedFile.id)

      if (replacementFile) {
        const replacementType = selectedFile.sourceChannel || selectedFile.fileType || type
        const res = await uploadFile(token, replacementFile, replacementType)
        setUploadResult(res)
        setResponseBody(JSON.stringify(res, null, 2))
        setUploadResultOpen(true)
        setMessage(`Filed out ${selectedFile.fileName || `file ${selectedFile.id}`} and uploaded ${replacementFile.name}.`)
        await loadFiles(String(res?.id || ''))
      } else {
        setMessage(`Filed out ${selectedFile.fileName || `file ${selectedFile.id}`}. You can now upload the same content again without duplicate hash blocking, and its old parser transactions were removed.`)
        await loadFiles()
        await loadDetails(String(selectedFile.id))
      }
    } catch (fileOutError: any) {
      setError(fileOutError.message || 'Unable to file out this upload')
    } finally {
      setFilingOutFileId('')
      if (reuploadInputRef.current) {
        reuploadInputRef.current.value = ''
      }
    }
  }

  function startFileOutAndReupload() {
    if (!selectedFile) {
      return
    }
    reuploadInputRef.current?.click()
  }

  const canReprocessSelectedFile =
    !!selectedFile &&
    !!(selectedFile.fileType || selectedFile.sourceChannel) &&
    !!selectedFile.rawStoragePath
  const showRecoveryActions = canReprocessSelectedFile && ['PENDING', 'FAILED', 'ERROR'].includes(selectedParserStatus)
  const totalPages = Math.max(1, Math.ceil(files.length / pageSize))
  const safeCurrentPage = Math.min(currentPage, totalPages)
  const pageStart = (safeCurrentPage - 1) * pageSize
  const pagedFiles = files.slice(pageStart, pageStart + pageSize)

  return (
    <>
      <div className="page-stack">
      <article className="card simple-card">
        <div className="simple-grid">
          <div>
            <label>File type</label>
            <select value={type} onChange={(event) => setType(event.target.value)}>
              <option>NACHA</option>
              <option>BAI2</option>
              <option>WIRE</option>
              <option>RTP</option>
              <option>ISO20022</option>
            </select>
          </div>
          <div>
            <label>File</label>
            <input
              type="file"
              onChange={(event) => {
                const nextFile = event.target.files?.[0] || null
                setFile(nextFile)
                const inferredType = inferFileType(nextFile?.name)
                if (inferredType) {
                  setType(inferredType)
                }
              }}
            />
          </div>
        </div>

        <div className="simple-actions">
          <button className="primary" onClick={submit} disabled={uploading}>
            {uploading ? 'Uploading...' : 'Upload file'}
          </button>
          <span className="small">{file ? `${file.name} • ${Math.max(file.size / 1024, 1).toFixed(1)} KB` : fileTypeNotes[type]}</span>
        </div>

        {message && <div className="success banner-success">{message}</div>}
        {error && <div className="error banner-error">{error}</div>}
      </article>

      <article className="card">
        <div className="panel-header">
          <div>
            <div className="panel-title">Uploaded files</div>
            <div className="small">Track file status, parser activity, and load events from the UI.</div>
          </div>
          <div className="simple-actions file-actions">
            <button className="secondary" onClick={() => loadFiles()} disabled={loadingFiles}>
              {loadingFiles ? 'Refreshing...' : 'Refresh'}
            </button>
          </div>
        </div>

        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>File</th>
                <th>Channel</th>
                <th>Upload status</th>
                <th>Parser status</th>
                <th>Transactions</th>
                <th>Errors</th>
                <th>Received</th>
              </tr>
            </thead>
            <tbody>
              {files.length === 0 ? (
                <tr>
                  <td colSpan={7} className="small">No uploaded files yet.</td>
                </tr>
              ) : (
                pagedFiles.map((entry) => (
                  <tr
                    key={entry.id}
                    className={String(entry.id) === selectedFileId ? 'row-active' : ''}
                    onClick={() => openPreview(entry)}
                  >
                    <td>{entry.fileName || `File ${entry.id}`}</td>
                    <td>{entry.sourceChannel || entry.fileType || 'UNKNOWN'}</td>
                    <td><span className="badge">{entry.processingStatus || 'RECEIVED'}</span></td>
                    <td><span className="badge">{entry.loadSummary?.latestStatus || 'PENDING'}</span></td>
                    <td>{entry.loadSummary?.transactionCount ?? 0}</td>
                    <td>{entry.loadSummary?.errorCount ?? entry.errorCount ?? 0}</td>
                    <td>{entry.receivedAt ? new Date(entry.receivedAt).toLocaleString() : '-'}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        {files.length > 0 ? (
          <div className="simple-actions" style={{ justifyContent: 'space-between', marginTop: 12 }}>
            <div className="simple-actions" style={{ gap: 12 }}>
              <span className="small">
                Showing {pageStart + 1}-{Math.min(pageStart + pageSize, files.length)} of {files.length} files
              </span>
              <div>
                <label>Page size</label>
                <select
                  value={String(pageSize)}
                  onChange={(event) => {
                    const nextPageSize = Number(event.target.value)
                    const selectedIndex = files.findIndex((entry) => String(entry.id) === selectedFileId)
                    setPageSize(nextPageSize)
                    setCurrentPage(selectedIndex >= 0 ? Math.floor(selectedIndex / nextPageSize) + 1 : 1)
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

      {uploadResultOpen && uploadResult ? (
        <div className="modal-backdrop" onClick={() => setUploadResultOpen(false)}>
          <div className="modal-card" onClick={(event) => event.stopPropagation()}>
            <div className="panel-header">
              <div>
                <div className="panel-title">Upload result</div>
                <div className="small">The saved source file record returned by the backend.</div>
              </div>
              <button className="secondary" onClick={() => setUploadResultOpen(false)}>
                Close
              </button>
            </div>

            <div className="simple-grid modal-details">
              <div>
                <label>Status</label>
                <div className="readout">{uploadResult.duplicateFlag ? 'Already uploaded' : 'Saved'}</div>
              </div>
              <div>
                <label>Record ID</label>
                <div className="readout">{uploadResult.id ?? '-'}</div>
              </div>
              <div>
                <label>Processing state</label>
                <div className="readout">{uploadResult.processingStatus ?? '-'}</div>
              </div>
              <div>
                <label>Received at</label>
                <div className="readout">{uploadResult.receivedAt ? new Date(uploadResult.receivedAt).toLocaleString() : '-'}</div>
              </div>
            </div>

            <pre className="response-panel">{responseBody || 'Upload response unavailable.'}</pre>
          </div>
        </div>
      ) : null}

      {previewOpen && selectedFile ? (
        <div className="modal-backdrop" onClick={() => setPreviewOpen(false)}>
          <div className="modal-card" onClick={(event) => event.stopPropagation()}>
            <div className="panel-header">
              <div>
                <div className="panel-title">Uploaded file details</div>
                <div className="small">{selectedFile.fileName || `File ${selectedFile.id}`}</div>
              </div>
              <button className="secondary" onClick={() => setPreviewOpen(false)}>
                Close
              </button>
            </div>

            <div className="simple-grid modal-details">
              <div>
                <label>Record ID</label>
                <div className="readout">{selectedFile.id}</div>
              </div>
              <div>
                <label>Channel</label>
                <div className="readout">{selectedFile.sourceChannel || selectedFile.fileType || 'UNKNOWN'}</div>
              </div>
              <div>
                <label>Upload status</label>
                <div className="readout">{selectedFile.processingStatus || 'RECEIVED'}</div>
              </div>
              <div>
                <label>Parser status</label>
                <div className="readout">{selectedFile.loadSummary?.latestStatus || 'PENDING'}</div>
              </div>
              <div>
                <label>Transactions</label>
                <div className="readout">{selectedFile.loadSummary?.transactionCount ?? 0}</div>
              </div>
              <div>
                <label>Received</label>
                <div className="readout">{selectedFile.receivedAt ? new Date(selectedFile.receivedAt).toLocaleString() : '-'}</div>
              </div>
            </div>
            <div className="simple-actions file-actions file-toolbar">
              <span className="small">{previewContentType || 'text/plain'}</span>
              <button className="secondary compact-button" onClick={downloadSelectedFile} disabled={downloadingFileId === String(selectedFile.id)}>
                {downloadingFileId === String(selectedFile.id) ? 'Downloading...' : 'Download'}
              </button>
              <button className="secondary compact-button button-danger" onClick={() => fileOutSelectedFile()} disabled={filingOutFileId === String(selectedFile.id)}>
                {filingOutFileId === String(selectedFile.id) ? 'Filing out...' : 'File out'}
              </button>
              <button className="primary compact-button" onClick={startFileOutAndReupload} disabled={filingOutFileId === String(selectedFile.id)}>
                {filingOutFileId === String(selectedFile.id) ? 'Working...' : 'File out + reupload'}
              </button>
            </div>

            {showRecoveryActions ? (
              <div className="simple-actions" style={{ marginBottom: 16, justifyContent: 'space-between' }}>
                <span className="small">Recovery tool for stuck or failed parser runs.</span>
                <button className="secondary compact-button" onClick={reprocessSelectedFile} disabled={retryingFileId === String(selectedFile.id)}>
                  {retryingFileId === String(selectedFile.id) ? 'Retrying parser...' : 'Retry parser'}
                </button>
              </div>
            ) : null}

            {loadingDetails ? <div className="small">Loading file activity...</div> : null}

            {!loadingDetails ? (
              <div className="split-layout" style={{ marginBottom: 16 }}>
                <div>
                  <label>Parser events</label>
                  <div className="list-panel">
                    {selectedEvents.length === 0 ? (
                      <div className="small">No parser events yet. The file may still be waiting for Kafka delivery.</div>
                    ) : (
                      selectedEvents.map((event) => (
                        <div key={event.id || `${event.createdAt}-${event.status}`} className="list-row">
                          <strong>{event.status || 'PENDING'}</strong>
                          <div className="small">{event.message || 'No message'}</div>
                          <div className="small">{event.createdAt ? new Date(event.createdAt).toLocaleString() : '-'}</div>
                        </div>
                      ))
                    )}
                  </div>
                </div>
                <div>
                  <label>Validation errors</label>
                  <div className="list-panel">
                    {selectedErrors.length === 0 ? (
                      <div className="small">No validation errors recorded for this file.</div>
                    ) : (
                      selectedErrors.map((entry) => (
                        <div key={entry.id || `${entry.lineNumber}-${entry.errorCode}`} className="list-row">
                          <strong>{entry.errorCode || 'PARSE_ERROR'}</strong>
                          <div className="small">{entry.errorMessage || 'No error details'}</div>
                          <div className="small">{entry.sectionType || 'UNKNOWN'} {entry.lineNumber ? `• line ${entry.lineNumber}` : ''}</div>
                        </div>
                      ))
                    )}
                  </div>
                </div>
              </div>
            ) : null}

            {previewLoading ? <div className="small">Loading file preview...</div> : null}
            {previewError ? <div className="error banner-error">{previewError}</div> : null}
            {!previewLoading && !previewError ? (
              <pre className="response-panel modal-preview">{previewContent || 'No preview content available.'}</pre>
            ) : null}
          </div>
        </div>
      ) : null}
      <input
        ref={reuploadInputRef}
        type="file"
        style={{ display: 'none' }}
        onChange={(event) => {
          const replacementFile = event.target.files?.[0] || null
          if (replacementFile) {
            fileOutSelectedFile(replacementFile).catch(() => undefined)
          }
        }}
      />
    </>
  )
}
