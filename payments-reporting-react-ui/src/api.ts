const ENV_API_BASE = import.meta.env.VITE_API_BASE_URL || ''
const API_BASE_STORAGE_KEY = 'payments-api-base-url'
const LOCAL_GATEWAY = 'http://localhost:8080'
const LEGACY_LOCAL_GATEWAY = 'http://localhost:18080'
const LOCAL_REPORT_SERVICE = 'http://localhost:8084'
const LEGACY_LOCAL_REPORT_SERVICE = 'http://localhost:18084'
const LEGACY_DEPLOYED_BACKEND = 'http://44.222.91.133'
const TEMPLATE_PATHS = ['/api/report-templates', '/api/reports/templates']

function normalizeBase(value: string) {
  const trimmed = value.trim()

  if (!trimmed) {
    return ''
  }

  if (
    trimmed === LEGACY_LOCAL_GATEWAY ||
    trimmed === LOCAL_GATEWAY ||
    (trimmed === LEGACY_DEPLOYED_BACKEND && typeof window !== 'undefined' && !isLocalDevHost(window.location.hostname))
  ) {
    return normalizeBase(ENV_API_BASE)
  }

  return trimmed
}

function isLocalDevHost(hostname: string) {
  return hostname === 'localhost' || hostname === '127.0.0.1' || hostname.endsWith('.local')
}

function getDefaultApiBase() {
  const envBase = normalizeBase(ENV_API_BASE)

  if (envBase) {
    return envBase
  }

  return ''
}

function getApiBase() {
  const override = normalizeBase(localStorage.getItem(API_BASE_STORAGE_KEY) || '')
  const base = override || getDefaultApiBase()

  if (!base || base === '/') {
    return ''
  }

  return base.replace(/\/+$/, '')
}

function buildUrl(path: string) {
  const normalizedPath = path.startsWith('/') ? path : `/${path}`
  const base = getApiBase()

  return base ? `${base}${normalizedPath}` : normalizedPath
}

export function getApiUrl(path: string) {
  return buildUrl(path)
}

function isAbsoluteUrl(value: string) {
  return /^https?:\/\//i.test(value)
}

function buildRequestUrl(pathOrUrl: string) {
  return isAbsoluteUrl(pathOrUrl) ? pathOrUrl : buildUrl(pathOrUrl)
}

function shouldUseLocalReportServiceFallback() {
  const base = getApiBase()
  return !base || base === LOCAL_GATEWAY || base === LEGACY_LOCAL_GATEWAY
}

function withLocalReportServiceFallback(paths: string[]) {
  if (!shouldUseLocalReportServiceFallback()) {
    return paths
  }

  const directUrls = paths
    .filter((path) => path.startsWith('/api/report-templates') || path.startsWith('/api/report-schedules'))
    .flatMap((path) => [`${LOCAL_REPORT_SERVICE}${path}`, `${LEGACY_LOCAL_REPORT_SERVICE}${path}`])

  return [...paths, ...new Set(directUrls)]
}

export type ApiCapabilities = {
  files: boolean
  reports: boolean
  templates: boolean
  transactions: boolean
  replay: boolean
}

function authHeaders(token?: string) {
  return token ? { Authorization: `Bearer ${token}` } : {}
}

async function parseBody(response: Response) {
  const contentType = response.headers.get('content-type') || ''

  if (contentType.includes('application/json')) {
    return response.json()
  }

  const text = await response.text()
  return text || null
}

function toErrorMessage(prefix: string, response: Response, body: unknown, url: string) {
  const detail =
    typeof body === 'string'
      ? body
      : typeof body === 'object' && body && 'message' in body
        ? String(body.message)
        : response.statusText

  return `${prefix} (${response.status}) at ${url}${detail ? `: ${detail}` : ''}`
}

async function request(paths: string[], init: RequestInit, errorPrefix: string) {
  let lastError: Error | null = null

  for (const pathOrUrl of paths) {
    const url = buildRequestUrl(pathOrUrl)

    try {
      const response = await fetch(url, init)
      const body = await parseBody(response)

      if (response.ok) {
        return body
      }

      lastError = new Error(toErrorMessage(errorPrefix, response, body, url))

      if (response.status !== 404) {
        throw lastError
      }
    } catch (error) {
      if (error instanceof TypeError) {
        throw new Error(
          `${errorPrefix}: unable to reach ${url}. If you are running the Vite dev server, keep the API base blank and use the built-in proxy to avoid CORS issues.`,
        )
      }

      if (error instanceof Error) {
        lastError = error
      }
    }
  }

  throw lastError || new Error(errorPrefix)
}

export function isNotFoundError(error: unknown, pathFragment?: string) {
  if (!(error instanceof Error)) {
    return false
  }

  if (!error.message.includes('(404)')) {
    return false
  }

  return pathFragment ? error.message.includes(pathFragment) : true
}

export function getStoredApiBase() {
  return normalizeBase(localStorage.getItem(API_BASE_STORAGE_KEY) || '') || getDefaultApiBase() || ''
}

export function setStoredApiBase(value: string) {
  const nextValue = normalizeBase(value)

  if (!nextValue) {
    localStorage.removeItem(API_BASE_STORAGE_KEY)
    return
  }

  localStorage.setItem(API_BASE_STORAGE_KEY, nextValue)
}

export async function login(username: string, password: string) {
  return request(
    ['/auth/login'],
    {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username, password }),
    },
    'Login failed',
  )
}

async function probeEndpoint(token: string, path: string, init: RequestInit = {}) {
  try {
    const response = await fetch(buildUrl(path), {
      ...init,
      headers: {
        ...authHeaders(token),
        ...(init.headers || {}),
      },
    })

    return response.status !== 404
  } catch {
    return false
  }
}

export async function getApiCapabilities(token: string): Promise<ApiCapabilities> {
  const [files, reports, templates, transactions, replay] = await Promise.all([
    probeEndpoint(token, '/api/files'),
    probeEndpoint(token, '/api/reports/runs'),
    probeEndpoint(token, '/api/report-templates'),
    probeEndpoint(token, '/api/transactions'),
    probeEndpoint(token, '/api/replay-approvals'),
  ])

  return {
    files,
    reports,
    templates,
    transactions,
    replay,
  }
}

function parseJsonRecord(value: unknown) {
  if (typeof value !== 'string' || !value.trim()) {
    return null
  }

  try {
    const parsed = JSON.parse(value)
    return parsed && typeof parsed === 'object' ? (parsed as Record<string, unknown>) : null
  } catch {
    return null
  }
}

function normalizeReportRun(run: any) {
  if (!run || typeof run !== 'object') {
    return run
  }

  const filters = parseJsonRecord(run.filterCriteriaJson)
  const sourceFileId = run.sourceFileId ?? filters?.sourceFileId ?? null

  return {
    ...run,
    templateId: run.templateId ?? run.reportTemplateId ?? null,
    templateConfigId: run.templateConfigId ?? run.reportTemplateId ?? run.templateId ?? null,
    runType: run.runType ?? run.reportType ?? null,
    triggeredBy: run.triggeredBy ?? run.requestedBy ?? null,
    outputFormat: run.outputFormat ?? run.reportFormat ?? null,
    generatedFilePath: run.generatedFilePath ?? run.outputLocation ?? null,
    sourceFileId,
    notificationStatus: run.notificationStatus ?? (run.status === 'SUCCESS' ? 'SENT' : 'PENDING'),
    recordCount: run.recordCount ?? null,
  }
}

export async function getSessionProfile(token: string) {
  return request(
    ['/auth/me'],
    { headers: authHeaders(token) },
    'Profile fetch failed',
  )
}

export async function uploadFile(token: string, file: File, type: string) {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('type', type)
  formData.append('channel', type)

  return request(
    ['/api/files/upload'],
    {
      method: 'POST',
      headers: authHeaders(token),
      body: formData,
    },
    'Upload failed',
  )
}

export async function getFiles(token: string) {
  return request(
    ['/api/files'],
    { headers: authHeaders(token) },
    'Files fetch failed',
  )
}

export async function getFileLoadSummary(token: string, sourceFileId: string | number) {
  return request(
    [`/api/parser/files/${encodeURIComponent(String(sourceFileId))}/summary`],
    { headers: authHeaders(token) },
    'File load summary failed',
  )
}

export async function getFileLoadEvents(token: string, sourceFileId: string | number) {
  return request(
    [`/api/parser/files/${encodeURIComponent(String(sourceFileId))}/events`],
    { headers: authHeaders(token) },
    'File load events failed',
  )
}

export async function getFileLoadErrors(token: string, sourceFileId: string | number) {
  return request(
    [`/api/parser/files/${encodeURIComponent(String(sourceFileId))}/errors`],
    { headers: authHeaders(token) },
    'File load errors failed',
  )
}

export async function purgeFileLoadData(token: string, sourceFileId: string | number) {
  return request(
    [`/api/parser/files/${encodeURIComponent(String(sourceFileId))}/data`],
    {
      method: 'DELETE',
      headers: authHeaders(token),
    },
    'File data purge failed',
  )
}

export async function fileOutUploadedFile(token: string, fileId: string | number) {
  return request(
    [`/api/files/${encodeURIComponent(String(fileId))}/file-out`],
    {
      method: 'POST',
      headers: authHeaders(token),
    },
    'File out failed',
  )
}

export async function retryFileProcessing(
  token: string,
  fileId: string | number,
  payload: {
    fileType: string
    objectKey: string
    requestedBy?: string
  },
) {
  const query = new URLSearchParams({
    fileType: payload.fileType,
    objectKey: payload.objectKey,
    dryRun: 'false',
    requestedBy: payload.requestedBy || 'ui',
  })

  return request(
    [`/api/parser-replay/file/${encodeURIComponent(String(fileId))}?${query.toString()}`],
    {
      method: 'POST',
      headers: authHeaders(token),
    },
    'File reprocess failed',
  )
}

function parseFilenameFromDisposition(disposition: string | null, fallback: string) {
  if (!disposition) {
    return fallback
  }

  const utf8Match = disposition.match(/filename\*=UTF-8''([^;]+)/i)
  if (utf8Match?.[1]) {
    return decodeURIComponent(utf8Match[1])
  }

  const plainMatch = disposition.match(/filename="?([^"]+)"?/i)
  return plainMatch?.[1] || fallback
}

async function fetchUploadedFile(token: string, fileId: number | string, disposition: 'inline' | 'attachment') {
  const url = getApiUrl(`/api/files/${fileId}/content?disposition=${disposition}`)
  const response = await fetch(url, {
    headers: authHeaders(token),
  })

  if (!response.ok) {
    const body = await parseBody(response)
    throw new Error(toErrorMessage('Uploaded file preview failed', response, body, url))
  }

  return response
}

export async function getUploadedFileText(token: string, fileId: number | string) {
  const response = await fetchUploadedFile(token, fileId, 'inline')
  const buffer = await response.arrayBuffer()
  const contentType = response.headers.get('content-type') || ''
  return {
    content: new TextDecoder().decode(buffer),
    contentType,
  }
}

export async function downloadUploadedFile(token: string, fileId: number | string, fallbackName = `file-${fileId}`) {
  const response = await fetchUploadedFile(token, fileId, 'attachment')
  const blob = await response.blob()
  const downloadUrl = URL.createObjectURL(blob)
  const fileName = parseFilenameFromDisposition(response.headers.get('content-disposition'), fallbackName)

  const anchor = document.createElement('a')
  anchor.href = downloadUrl
  anchor.download = fileName
  document.body.appendChild(anchor)
  anchor.click()
  document.body.removeChild(anchor)
  URL.revokeObjectURL(downloadUrl)

  return {
    fileName,
    contentType: response.headers.get('content-type') || '',
  }
}

export async function getTransactions(token: string, q: string) {
  const suffix = q || ''

  return request(
    [
      `/api/transactions${suffix}`,
      `/transactions${suffix}`,
      `/api/transactions/search${suffix}`,
      `/transactions/search${suffix}`,
      `/api/payment-transactions${suffix}`,
    ],
    { headers: authHeaders(token) },
    'Transactions fetch failed',
  )
}

export async function runReport(token: string, payload: unknown) {
  const requestPayload = typeof payload === 'object' && payload ? (payload as Record<string, any>) : {}
  const format = String(requestPayload.outputFormat || requestPayload.format || 'PDF')
  const reportType = requestPayload.reportType ? String(requestPayload.reportType) : ''
  const filters = {
    templateId: requestPayload.templateId ?? 1,
    accounts: Array.isArray(requestPayload.accounts) ? requestPayload.accounts : [],
    ...(requestPayload.filters && typeof requestPayload.filters === 'object' ? requestPayload.filters : {}),
  }

  const query = new URLSearchParams()
  query.set('format', format)
  if (reportType) {
    query.set('reportType', reportType)
  }

  const result = await request(
    [`/api/reports/run?${query.toString()}`],
    {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...authHeaders(token),
      },
      body: JSON.stringify(filters),
    },
    'Report run failed',
  )

  return normalizeReportRun(result)
}

export async function getReportRuns(
  token: string,
  params: { templateConfigId?: number | string; sourceFileId?: number | string } = {},
) {
  const query = new URLSearchParams()

  if (params.templateConfigId !== undefined && params.templateConfigId !== null && String(params.templateConfigId) !== '') {
    query.set('templateConfigId', String(params.templateConfigId))
  }

  if (params.sourceFileId !== undefined && params.sourceFileId !== null && String(params.sourceFileId) !== '') {
    query.set('sourceFileId', String(params.sourceFileId))
  }

  const suffix = query.toString() ? `?${query.toString()}` : ''

  const result = await request(
    [`/api/reports/runs${suffix}`],
    { headers: authHeaders(token) },
    'Report runs fetch failed',
  )

  return Array.isArray(result) ? result.map(normalizeReportRun) : result
}

export async function getTemplates(token: string) {
  return request(
    withLocalReportServiceFallback(TEMPLATE_PATHS),
    { headers: authHeaders(token) },
    'Templates fetch failed',
  )
}

export async function createTemplate(token: string, payload: unknown) {
  return request(
    withLocalReportServiceFallback(TEMPLATE_PATHS),
    {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...authHeaders(token),
      },
      body: JSON.stringify(payload),
    },
    'Template create failed',
  )
}

export async function updateTemplate(token: string, templateId: number | string, payload: unknown) {
  return request(
    withLocalReportServiceFallback(TEMPLATE_PATHS.map((path) => `${path}/${encodeURIComponent(String(templateId))}`)),
    {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
        ...authHeaders(token),
      },
      body: JSON.stringify(payload),
    },
    'Template update failed',
  )
}

export async function setTemplateStatus(token: string, templateId: number | string, active: boolean) {
  return request(
    withLocalReportServiceFallback(TEMPLATE_PATHS.map((path) => `${path}/${encodeURIComponent(String(templateId))}/status?active=${String(active)}`)),
    {
      method: 'PATCH',
      headers: authHeaders(token),
    },
    'Template status update failed',
  )
}

export async function runTemplate(token: string, templateId: number | string) {
  return request(
    withLocalReportServiceFallback(TEMPLATE_PATHS.map((path) => `${path}/${encodeURIComponent(String(templateId))}/run`)),
    {
      method: 'POST',
      headers: authHeaders(token),
    },
    'Template run failed',
  )
}

export async function getTemplateSchedule(token: string, templateId: number | string) {
  return request(
    withLocalReportServiceFallback(TEMPLATE_PATHS.map((path) => `${path}/${encodeURIComponent(String(templateId))}/schedule`)),
    { headers: authHeaders(token) },
    'Template schedule fetch failed',
  )
}

export async function saveTemplateSchedule(token: string, templateId: number | string, payload: unknown) {
  return request(
    withLocalReportServiceFallback(TEMPLATE_PATHS.map((path) => `${path}/${encodeURIComponent(String(templateId))}/schedule`)),
    {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
        ...authHeaders(token),
      },
      body: JSON.stringify(payload),
    },
    'Template schedule save failed',
  )
}

export async function setTemplateScheduleStatus(token: string, scheduleId: number | string, active: boolean) {
  return request(
    withLocalReportServiceFallback([`/api/report-schedules/${encodeURIComponent(String(scheduleId))}/status?active=${String(active)}`]),
    {
      method: 'PATCH',
      headers: authHeaders(token),
    },
    'Template schedule status update failed',
  )
}

export async function deleteTemplate(token: string, templateId: number | string) {
  return request(
    withLocalReportServiceFallback(TEMPLATE_PATHS.map((path) => `${path}/${encodeURIComponent(String(templateId))}`)),
    {
      method: 'DELETE',
      headers: authHeaders(token),
    },
    'Template delete failed',
  )
}

export async function getReplayHistory(token: string) {
  return request(
    ['/api/replay-approvals'],
    { headers: authHeaders(token) },
    'Replay history failed',
  )
}

export function getReportDownloadUrl(runId: number | string) {
  return getApiUrl(`/api/reports/runs/${runId}/file`)
}

export function getReportPreviewUrl(runId: number | string) {
  return getApiUrl(`/api/reports/runs/${runId}/file?disposition=inline`)
}
