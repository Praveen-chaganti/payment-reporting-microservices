import { useEffect, useMemo, useState } from 'react'
import {
  createTemplate,
  deleteTemplate,
  getReportDownloadUrl,
  getReportPreviewUrl,
  getReportRuns,
  getSessionProfile,
  getTemplateSchedule,
  getTemplates,
  isNotFoundError,
  runTemplate,
  saveTemplateSchedule,
  setTemplateScheduleStatus,
  setTemplateStatus,
  updateTemplate,
} from '../api'

type TemplateSchedule = {
  id?: number
  templateId: number
  cronExpression: string
  timezone: string
  outputFormat: string
  activeFlag: boolean
  lastRunAt?: string | null
  nextRunAt?: string | null
}

type TemplateRecord = {
  id: number
  tenantId: string
  templateName: string
  reportType: string
  fileType: string
  outputFormat: string
  triggerMode: string
  timezone: string
  generateOnlyWhenDataAvailable: boolean
  activeFlag: boolean
  accounts: Array<{ id?: number; accountNumber: string; accountName?: string; activeFlag?: boolean }>
  recipients: Array<{ id?: number; email: string; activeFlag?: boolean }>
  createdBy?: string
  createdAt?: string
  updatedAt?: string
  schedule?: TemplateSchedule | null
}

type TemplateRun = {
  id: number
  templateId?: number | null
  templateConfigId?: number | null
  runType: string
  outputFormat?: string | null
  generatedFilePath?: string | null
  triggeredBy?: string | null
  sourceFileId?: string | null
  recordCount?: number | null
  notificationStatus?: string | null
  startedAt?: string | null
  completedAt?: string | null
  status: string
  errorMessage?: string | null
}

type TenantMembership = {
  tenantId: string
  roleName: string
}

const reportTypes = ['ACH', 'WIRE', 'BAI2', 'ISO20022', 'OVERVIEW']
const outputFormats = ['PDF', 'CSV', 'TXT']
const triggerModes = ['MANUAL', 'ON_UPLOAD', 'SCHEDULED', 'BOTH']
const weekdayOptions = ['MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT', 'SUN']

const emptyForm = {
  tenantId: '',
  templateName: '',
  reportType: 'ACH',
  fileType: 'ACH',
  outputFormat: 'PDF',
  triggerMode: 'MANUAL',
  timezone: 'America/New_York',
  generateOnlyWhenDataAvailable: true,
  activeFlag: true,
  accountsText: '',
  recipientsText: '',
  scheduleEnabled: false,
  scheduleCadence: 'DAILY',
  scheduleHour: '18',
  scheduleMinute: '0',
  scheduleWeekday: 'MON',
  scheduleActive: true,
}

export default function TemplatesPage({ token }: { token: string }) {
  const [templates, setTemplates] = useState<TemplateRecord[]>([])
  const [tenantMemberships, setTenantMemberships] = useState<TenantMembership[]>([])
  const [reportRuns, setReportRuns] = useState<TemplateRun[]>([])
  const [form, setForm] = useState(emptyForm)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [creating, setCreating] = useState(false)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [runningTemplateId, setRunningTemplateId] = useState<number | null>(null)
  const [deletingTemplateId, setDeletingTemplateId] = useState<number | null>(null)
  const [selectedDistribution, setSelectedDistribution] = useState<TemplateRun | null>(null)
  const [templatesUnavailable, setTemplatesUnavailable] = useState(false)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')

  const tenantOptions = useMemo(() => {
    const unique = new Map<string, TenantMembership>()
    tenantMemberships.forEach((membership) => {
      if (membership?.tenantId && !unique.has(membership.tenantId)) {
        unique.set(membership.tenantId, membership)
      }
    })
    return Array.from(unique.values())
  }, [tenantMemberships])

  useEffect(() => {
    load()
  }, [token])

  async function load() {
    try {
      setLoading(true)
      setError('')
      setTemplatesUnavailable(false)
      const [profileResult, templatesResult, runsResult] = await Promise.allSettled([
        getSessionProfile(token),
        getTemplates(token),
        getReportRuns(token),
      ])

      if (profileResult.status === 'rejected') {
        throw profileResult.reason
      }

      if (runsResult.status === 'rejected') {
        throw runsResult.reason
      }

      const profile = profileResult.value
      const allRuns = runsResult.value
      const memberships = Array.isArray(profile?.tenantMemberships) ? profile.tenantMemberships : []
      const templateRequestUnavailable =
        templatesResult.status === 'rejected' &&
        isNotFoundError(templatesResult.reason, '/api/report')
      const templateList =
        templatesResult.status === 'fulfilled' && Array.isArray(templatesResult.value) ? templatesResult.value : []

      if (templateRequestUnavailable) {
        setTemplatesUnavailable(true)
      } else if (templatesResult.status === 'rejected') {
        throw templatesResult.reason
      }

      const scheduleEntries = await Promise.all(
        templateList.map(async (template) => {
          try {
            const schedule = await getTemplateSchedule(token, template.id)
            return [template.id, schedule] as const
          } catch {
            return [template.id, null] as const
          }
        }),
      )

      const schedules = new Map<number, TemplateSchedule | null>(scheduleEntries)
      setTenantMemberships(memberships)
      setTemplates(
        templateList.map((template) => ({
          ...template,
          schedule: schedules.get(template.id) ?? null,
        })),
      )
      setReportRuns((Array.isArray(allRuns) ? allRuns : []).filter((run) => run?.templateConfigId))
      setForm((current) => ({
        ...current,
        tenantId: current.tenantId || memberships[0]?.tenantId || '',
      }))
    } catch (loadError: any) {
      setError(loadError.message || 'Failed to load templates')
    } finally {
      setLoading(false)
    }
  }

  function updateForm<K extends keyof typeof emptyForm>(key: K, value: (typeof emptyForm)[K]) {
    setForm((current) => ({ ...current, [key]: value }))
  }

  function templatePayload() {
    return {
      tenantId: form.tenantId || tenantOptions[0]?.tenantId || '',
      templateName: form.templateName.trim(),
      reportType: form.reportType,
      fileType: form.fileType.trim() || form.reportType,
      outputFormat: form.outputFormat,
      triggerMode: form.triggerMode,
      timezone: form.timezone.trim() || 'America/New_York',
      generateOnlyWhenDataAvailable: form.generateOnlyWhenDataAvailable,
      activeFlag: form.activeFlag,
      accounts: form.accountsText
        .split(',')
        .map((value) => value.trim())
        .filter(Boolean)
        .map((accountNumber) => ({ accountNumber, activeFlag: true })),
      recipients: form.recipientsText
        .split(',')
        .map((value) => value.trim())
        .filter(Boolean)
        .map((email) => ({ email, notifyOnSuccess: true, notifyOnFailure: true, notifyOnEmpty: false, activeFlag: true })),
    }
  }

  function cronFromForm() {
    const minute = clampNumber(form.scheduleMinute, 0, 59)
    const hour = clampNumber(form.scheduleHour, 0, 23)

    if (form.scheduleCadence === 'HOURLY') {
      return `0 ${minute} * * * *`
    }

    if (form.scheduleCadence === 'WEEKLY') {
      return `0 ${minute} ${hour} * * ${form.scheduleWeekday || 'MON'}`
    }

    return `0 ${minute} ${hour} * * *`
  }

  function applyScheduleToForm(schedule: TemplateSchedule | null | undefined, fallbackTimezone: string) {
    if (!schedule?.cronExpression) {
      setForm((current) => ({
        ...current,
        scheduleEnabled: false,
        scheduleCadence: 'DAILY',
        scheduleHour: '18',
        scheduleMinute: '0',
        scheduleWeekday: 'MON',
        scheduleActive: true,
      }))
      return
    }

    const parsed = parseCron(schedule.cronExpression)
    setForm((current) => ({
      ...current,
      timezone: schedule.timezone || fallbackTimezone || current.timezone,
      scheduleEnabled: true,
      scheduleCadence: parsed.cadence,
      scheduleHour: parsed.hour,
      scheduleMinute: parsed.minute,
      scheduleWeekday: parsed.weekday,
      scheduleActive: schedule.activeFlag !== false,
    }))
  }

  function startEdit(template: TemplateRecord) {
    setCreating(false)
    setEditingId(template.id)
    setMessage('')
    setError('')
    setForm({
      tenantId: template.tenantId || tenantOptions[0]?.tenantId || '',
      templateName: template.templateName || '',
      reportType: template.reportType || 'ACH',
      fileType: template.fileType || template.reportType || 'ACH',
      outputFormat: template.outputFormat || 'PDF',
      triggerMode: template.triggerMode || 'MANUAL',
      timezone: template.timezone || 'America/New_York',
      generateOnlyWhenDataAvailable: template.generateOnlyWhenDataAvailable !== false,
      activeFlag: template.activeFlag !== false,
      accountsText: (template.accounts || []).map((account) => account.accountNumber).filter(Boolean).join(', '),
      recipientsText: (template.recipients || []).map((recipient) => recipient.email).filter(Boolean).join(', '),
      scheduleEnabled: false,
      scheduleCadence: 'DAILY',
      scheduleHour: '18',
      scheduleMinute: '0',
      scheduleWeekday: 'MON',
      scheduleActive: true,
    })
    applyScheduleToForm(template.schedule, template.timezone || 'America/New_York')
  }

  function resetForm() {
    setCreating(false)
    setEditingId(null)
    setForm({
      ...emptyForm,
      tenantId: tenantOptions[0]?.tenantId || '',
    })
  }

  function startCreate() {
    if (templatesUnavailable) {
      setError('Template automation is not available on the current backend.')
      return
    }
    setMessage('')
    setError('')
    setEditingId(null)
    setCreating(true)
    setForm({
      ...emptyForm,
      tenantId: tenantOptions[0]?.tenantId || '',
    })
  }

  async function submit() {
    try {
      if (templatesUnavailable) {
        throw new Error('Template automation is not available on the current backend.')
      }
      setSaving(true)
      setError('')
      setMessage('')
      const payload = templatePayload()
      if (!payload.templateName) {
        throw new Error('Template name is required')
      }

      let savedTemplate: any
      if (editingId) {
        savedTemplate = await updateTemplate(token, editingId, payload)
        setMessage('Template updated.')
      } else {
        savedTemplate = await createTemplate(token, payload)
        setMessage('Template created.')
      }

      if (savedTemplate?.id && form.scheduleEnabled) {
        await saveTemplateSchedule(token, savedTemplate.id, {
          cronExpression: cronFromForm(),
          timezone: form.timezone.trim() || 'America/New_York',
          outputFormat: form.outputFormat,
          activeFlag: form.scheduleActive,
          recipientConfigJson: JSON.stringify({
            recipients: form.recipientsText
              .split(',')
              .map((value) => value.trim())
              .filter(Boolean),
          }),
        })
      } else if (editingId) {
        const existingSchedule = templates.find((template) => template.id === editingId)?.schedule
        if (existingSchedule?.id) {
          await setTemplateScheduleStatus(token, existingSchedule.id, false)
        }
      }

      resetForm()
      await load()
    } catch (saveError: any) {
      setError(saveError.message || 'Failed to save template')
    } finally {
      setSaving(false)
    }
  }

  async function toggle(template: TemplateRecord) {
    try {
      if (templatesUnavailable) {
        throw new Error('Template automation is not available on the current backend.')
      }
      setError('')
      setMessage('')
      await setTemplateStatus(token, template.id, !template.activeFlag)
      setMessage(template.activeFlag ? 'Template paused.' : 'Template activated.')
      await load()
    } catch (toggleError: any) {
      setError(toggleError.message || 'Failed to update template status')
    }
  }

  async function triggerRun(template: TemplateRecord) {
    try {
      if (templatesUnavailable) {
        throw new Error('Template automation is not available on the current backend.')
      }
      setRunningTemplateId(template.id)
      setError('')
      setMessage('')
      const result = await runTemplate(token, template.id)
      setMessage(`Run ${result?.id || ''} started for ${template.templateName}.`)
    } catch (runError: any) {
      setError(runError.message || 'Failed to run template')
    } finally {
      setRunningTemplateId(null)
    }
  }

  async function removeTemplate(template: TemplateRecord) {
    try {
      if (templatesUnavailable) {
        throw new Error('Template automation is not available on the current backend.')
      }

      const confirmed = window.confirm(`Delete template "${template.templateName}"? This removes its saved accounts, recipients, and schedule.`)
      if (!confirmed) {
        return
      }

      setDeletingTemplateId(template.id)
      setError('')
      setMessage('')
      await deleteTemplate(token, template.id)
      if (editingId === template.id) {
        resetForm()
      }
      setMessage('Template deleted.')
      await load()
    } catch (deleteError: any) {
      setError(deleteError.message || 'Failed to delete template')
    } finally {
      setDeletingTemplateId(null)
    }
  }

  const editorForm = (
    <>
      <div className="form-grid-wide">
        <div>
          <label>Tenant</label>
          <select value={form.tenantId} onChange={(event) => updateForm('tenantId', event.target.value)}>
            {tenantOptions.length === 0 ? <option value="">default</option> : null}
            {tenantOptions.map((membership) => (
              <option key={`${membership.tenantId}-${membership.roleName}`} value={membership.tenantId}>
                {membership.tenantId}
              </option>
            ))}
          </select>
        </div>
        <div>
          <label>Template name</label>
          <input value={form.templateName} onChange={(event) => updateForm('templateName', event.target.value)} placeholder="ACH Payroll Daily" />
        </div>
        <div>
          <label>Report type</label>
          <select
            value={form.reportType}
            onChange={(event) => {
              updateForm('reportType', event.target.value)
              updateForm('fileType', event.target.value)
            }}
          >
            {reportTypes.map((value) => (
              <option key={value} value={value}>
                {value}
              </option>
            ))}
          </select>
        </div>
        <div>
          <label>File type</label>
          <input value={form.fileType} onChange={(event) => updateForm('fileType', event.target.value)} placeholder="ACH, WIRE, BAI2, or ISO20022" />
        </div>
        <div>
          <label>Output format</label>
          <select value={form.outputFormat} onChange={(event) => updateForm('outputFormat', event.target.value)}>
            {outputFormats.map((value) => (
              <option key={value} value={value}>
                {value}
              </option>
            ))}
          </select>
        </div>
        <div>
          <label>Trigger mode</label>
          <select value={form.triggerMode} onChange={(event) => updateForm('triggerMode', event.target.value)}>
            {triggerModes.map((value) => (
              <option key={value} value={value}>
                {value}
              </option>
            ))}
          </select>
        </div>
        <div>
          <label>Timezone</label>
          <input value={form.timezone} onChange={(event) => updateForm('timezone', event.target.value)} />
        </div>
        <div>
          <label>Generate only when new data exists</label>
          <select
            value={form.generateOnlyWhenDataAvailable ? 'yes' : 'no'}
            onChange={(event) => updateForm('generateOnlyWhenDataAvailable', event.target.value === 'yes')}
          >
            <option value="yes">Yes</option>
            <option value="no">No</option>
          </select>
        </div>
        <div>
          <label>Template status</label>
          <select value={form.activeFlag ? 'active' : 'paused'} onChange={(event) => updateForm('activeFlag', event.target.value === 'active')}>
            <option value="active">Active</option>
            <option value="paused">Paused</option>
          </select>
        </div>
      </div>

      <div className="page-stack" style={{ marginTop: 16 }}>
        <div>
          <label>Accounts</label>
          <input
            value={form.accountsText}
            onChange={(event) => updateForm('accountsText', event.target.value)}
            placeholder="123456789, 555666777"
          />
        </div>
        <div>
          <label>Recipients</label>
          <input
            value={form.recipientsText}
            onChange={(event) => updateForm('recipientsText', event.target.value)}
            placeholder="ops@tenant.com, treasury@tenant.com"
          />
        </div>
      </div>

      <div className="schedule-card" style={{ marginTop: 16 }}>
        <div className="panel-header">
          <div>
            <div className="panel-title">Schedule</div>
            <div className="small">Choose a cadence here and the backend stores the cron expression for automatic report generation.</div>
          </div>
        </div>
        <div className="form-grid-wide">
          <div>
            <label>Enable schedule</label>
            <select value={form.scheduleEnabled ? 'yes' : 'no'} onChange={(event) => updateForm('scheduleEnabled', event.target.value === 'yes')}>
              <option value="no">No</option>
              <option value="yes">Yes</option>
            </select>
          </div>
          <div>
            <label>Cadence</label>
            <select value={form.scheduleCadence} onChange={(event) => updateForm('scheduleCadence', event.target.value)}>
              <option value="HOURLY">Hourly</option>
              <option value="DAILY">Daily</option>
              <option value="WEEKLY">Weekly</option>
            </select>
          </div>
          <div>
            <label>Schedule status</label>
            <select value={form.scheduleActive ? 'active' : 'paused'} onChange={(event) => updateForm('scheduleActive', event.target.value === 'active')}>
              <option value="active">Active</option>
              <option value="paused">Paused</option>
            </select>
          </div>
          <div>
            <label>Hour</label>
            <input value={form.scheduleHour} onChange={(event) => updateForm('scheduleHour', event.target.value)} placeholder="18" />
          </div>
          <div>
            <label>Minute</label>
            <input value={form.scheduleMinute} onChange={(event) => updateForm('scheduleMinute', event.target.value)} placeholder="00" />
          </div>
          <div>
            <label>Weekday</label>
            <select value={form.scheduleWeekday} onChange={(event) => updateForm('scheduleWeekday', event.target.value)} disabled={form.scheduleCadence !== 'WEEKLY'}>
              {weekdayOptions.map((day) => (
                <option key={day} value={day}>
                  {day}
                </option>
              ))}
            </select>
          </div>
        </div>
        <div className="readout" style={{ marginTop: 12 }}>
          {form.scheduleEnabled ? `Cron preview: ${cronFromForm()}` : 'Scheduling is disabled for this template.'}
        </div>
      </div>

      <div className="simple-actions" style={{ marginTop: 16 }}>
        <button className="primary" onClick={submit} disabled={saving || templatesUnavailable}>
          {saving ? 'Saving...' : editingId ? 'Update template' : 'Create template'}
        </button>
        <span className="small">The backend checks due schedules every minute and runs matching templates automatically.</span>
      </div>
    </>
  )

  return (
    <>
    <div className="page-stack templates-page">
      <article className="card">
        {error && <div className="error banner-error">{error}</div>}
        {message && <div className="banner-success">{message}</div>}

        <div className="template-toolbar">
          <div className="template-toolbar-copy">
            <div className="panel-title">Saved templates</div>
            <div className="small">Tenant-scoped report templates with accounts, recipients, schedules, and run-now controls.</div>
          </div>
          <div className="template-toolbar-actions">
            <div className="template-toolbar-count">
              {templates.length} template{templates.length === 1 ? '' : 's'}
            </div>
            <div className="row-actions">
              <button className="secondary" onClick={startCreate} disabled={templatesUnavailable}>
                Create template
              </button>
              <button className="secondary" onClick={load} disabled={loading}>
                {loading ? 'Refreshing...' : 'Refresh'}
              </button>
            </div>
          </div>
        </div>

        {templatesUnavailable ? (
          <div className="empty-state">
            Template automation endpoints are not available on the backend currently connected to this UI. Reports still work, but template create/edit/run needs the newer template API.
          </div>
        ) : loading ? (
          <div className="empty-state">Loading templates...</div>
        ) : templates.length === 0 ? (
          <div className="empty-state">No templates saved yet. Use Create template to add the first one.</div>
        ) : (
          <div className="template-list">
            {templates.map((template) => (
              <article key={template.id} className="template-item">
                <div className="template-item-top">
                  <div className="template-item-head">
                    <div>
                      <div className="template-item-kicker">Template</div>
                      <strong className="template-item-title">{template.templateName}</strong>
                      <div className="small">File type: {template.fileType || template.reportType}</div>
                    </div>
                    <span className={`badge ${template.activeFlag ? 'badge-live' : 'badge-muted'}`}>
                      {template.activeFlag ? 'ACTIVE' : 'PAUSED'}
                    </span>
                  </div>
                </div>

                <div className="template-meta">
                  <div className="template-meta-row">
                    <span className="template-chip">{template.tenantId || 'default'}</span>
                    <span className="template-chip">{template.reportType}</span>
                    <span className="template-chip">{template.outputFormat}</span>
                    <span className="template-chip">{formatTriggerMode(template.triggerMode)}</span>
                    <span className="template-stat-pill">
                      <span className="small">Accounts</span>
                      <strong>{template.accounts?.length || 0}</strong>
                    </span>
                    <span className="template-stat-pill">
                      <span className="small">Recipients</span>
                      <strong>{template.recipients?.length || 0}</strong>
                    </span>
                    <span className="template-stat-pill template-stat-pill-wide">
                      <span className="small">Next run</span>
                      <strong>{template.schedule?.nextRunAt ? formatDateTime(template.schedule.nextRunAt) : 'Not scheduled'}</strong>
                    </span>
                  </div>
                </div>

                <div className="template-item-actions">
                  <button className="secondary" onClick={() => startEdit(template)}>
                    Edit
                  </button>
                  <button className="secondary" onClick={() => toggle(template)}>
                    {template.activeFlag ? 'Pause' : 'Activate'}
                  </button>
                  <button className="secondary danger-soft" onClick={() => removeTemplate(template)} disabled={deletingTemplateId === template.id}>
                    {deletingTemplateId === template.id ? 'Deleting...' : 'Delete'}
                  </button>
                  <button className="primary" onClick={() => triggerRun(template)} disabled={runningTemplateId === template.id}>
                    {runningTemplateId === template.id ? 'Running...' : 'Run now'}
                  </button>
                </div>
              </article>
            ))}
          </div>
        )}
      </article>

      <article className="card">
        <div className="panel-header">
          <div>
            <div className="panel-title">Recent report distributions</div>
            <div className="small">See which template-driven reports were prepared for delivery, how many recipients they target, and whether email dispatch completed.</div>
          </div>
        </div>

        {reportRuns.length === 0 ? (
          <div className="empty-state">No report distributions yet.</div>
        ) : (
          <div className="table-wrap">
            <table className="table table-clickable">
              <thead>
                <tr>
                  <th>Template</th>
                  <th>Delivery type</th>
                  <th>Source file</th>
                  <th>Recipients</th>
                  <th>Records</th>
                  <th>Email status</th>
                  <th>Run status</th>
                  <th>Sent / started</th>
                </tr>
              </thead>
              <tbody>
                {reportRuns.slice(0, 10).map((run) => {
                  const template = templates.find((entry) => entry.id === run.templateConfigId)
                  return (
                    <tr key={run.id} onClick={() => setSelectedDistribution(run)}>
                      <td>{template?.templateName || `Template ${run.templateConfigId || '-'}`}</td>
                      <td>{formatTriggerMode(run.runType)}</td>
                      <td>{run.sourceFileId || '-'}</td>
                      <td>{template?.recipients?.length ?? 0}</td>
                      <td>{run.recordCount ?? 0}</td>
                      <td>
                        <span className={`badge ${(run.notificationStatus || '').toUpperCase() === 'SENT' ? 'badge-live' : 'badge-muted'}`}>
                          {run.notificationStatus || 'PENDING'}
                        </span>
                      </td>
                      <td>
                        <span className={`badge ${run.status === 'SUCCESS' ? 'badge-live' : 'badge-muted'}`}>{run.status}</span>
                      </td>
                      <td>{formatDateTime(run.completedAt || run.startedAt)}</td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        )}
      </article>
    </div>
    {selectedDistribution ? (
      <div className="modal-backdrop" onClick={() => setSelectedDistribution(null)}>
        <div className="modal-card" onClick={(event) => event.stopPropagation()}>
          {(() => {
            const distributionTemplate = templates.find((entry) => entry.id === selectedDistribution.templateConfigId)
            const distributionRecipients = distributionTemplate?.recipients || []
            const distributionFormat = selectedDistribution.outputFormat || distributionTemplate?.outputFormat || 'PDF'
            const canPreviewInline = selectedDistribution.status === 'SUCCESS' && !!selectedDistribution.id

            return (
              <>
          <div className="panel-header">
            <div>
              <div className="panel-title">Report distribution details</div>
              <div className="small">
                {distributionTemplate?.templateName || `Template ${selectedDistribution.templateConfigId || '-'}`}
              </div>
            </div>
            <button className="secondary" onClick={() => setSelectedDistribution(null)}>
              Close
            </button>
          </div>

          <div className="result-stack">
            <div className="result-grid">
              <div className="result-box">
                <div className="small">Run ID</div>
                <strong>{selectedDistribution.id}</strong>
              </div>
              <div className="result-box">
                <div className="small">Delivery type</div>
                <strong>{formatTriggerMode(selectedDistribution.runType)}</strong>
              </div>
              <div className="result-box">
                <div className="small">Format / email</div>
                <strong>{distributionFormat} / {selectedDistribution.notificationStatus || 'PENDING'}</strong>
              </div>
            </div>

            <div className="split-layout">
              <div className="list-panel transaction-detail-list">
                <div className="list-row">
                  <strong>Distribution summary</strong>
                  <div className="small">Template: {distributionTemplate?.templateName || '-'}</div>
                  <div className="small">Format: {distributionFormat}</div>
                  <div className="small">Source file: {selectedDistribution.sourceFileId || '-'}</div>
                  <div className="small">Records delivered: {selectedDistribution.recordCount ?? 0}</div>
                  <div className="small">Run status: {selectedDistribution.status || '-'}</div>
                </div>
                <div className="list-row">
                  <strong>Timing</strong>
                  <div className="small">Started: {formatDateTime(selectedDistribution.startedAt)}</div>
                  <div className="small">Completed: {formatDateTime(selectedDistribution.completedAt)}</div>
                  <div className="small">Triggered by: {selectedDistribution.triggeredBy || '-'}</div>
                </div>
              </div>

              <div className="list-panel transaction-detail-list">
                <div className="list-row">
                  <strong>Recipients</strong>
                  {distributionRecipients.length > 0 ? (
                    distributionRecipients.map((recipient) => (
                      <div key={recipient.id || recipient.email} className="small">{recipient.email}</div>
                    ))
                  ) : (
                    <div className="small">No recipients configured on this template.</div>
                  )}
                </div>
                <div className="list-row">
                  <strong>Output</strong>
                  <div className="small">Generated file: {selectedDistribution.generatedFilePath || 'Not available'}</div>
                  {selectedDistribution.errorMessage ? <div className="small">Error: {selectedDistribution.errorMessage}</div> : null}
                </div>
              </div>
            </div>

            {selectedDistribution.status === 'SUCCESS' ? (
              <div className="row-actions">
                <a className="primary button-link" href={getReportDownloadUrl(selectedDistribution.id)} target="_blank" rel="noreferrer">
                  Download report
                </a>
              </div>
            ) : null}

            {canPreviewInline ? (
              <div className="report-preview-stage">
                <label>Report preview</label>
                <iframe
                  key={selectedDistribution.id}
                  className="report-preview"
                  src={getReportPreviewUrl(selectedDistribution.id)}
                  title={`Distribution report preview ${selectedDistribution.id}`}
                />
              </div>
            ) : null}
          </div>
              </>
            )
          })()}
        </div>
      </div>
    ) : null}
    {editingId || creating ? (
      <div className="modal-backdrop" onClick={resetForm}>
        <div className="modal-card" onClick={(event) => event.stopPropagation()} style={{ maxWidth: 960, width: 'min(960px, 92vw)', maxHeight: '90vh', overflowY: 'auto' }}>
          <div className="panel-header">
            <div>
              <div className="panel-title">{editingId ? 'Edit template' : 'Create template'}</div>
              <div className="small">
                {editingId
                  ? 'Update the template settings without leaving the templates list.'
                  : 'Create a tenant-scoped template with accounts, recipients, and an optional schedule.'}
              </div>
            </div>
            <button className="secondary" onClick={resetForm}>
              Close
            </button>
          </div>
          {editorForm}
        </div>
      </div>
    ) : null}
    </>
  )
}

function clampNumber(value: string, min: number, max: number) {
  const parsed = Number.parseInt(value || '', 10)
  if (Number.isNaN(parsed)) {
    return String(min)
  }
  return String(Math.min(max, Math.max(min, parsed)))
}

function parseCron(cronExpression: string) {
  const parts = cronExpression.trim().split(/\s+/)
  if (parts.length !== 6) {
    return { cadence: 'DAILY', hour: '18', minute: '0', weekday: 'MON' }
  }

  const minute = parts[1] === '*' ? '0' : parts[1]
  const hour = parts[2] === '*' ? '0' : parts[2]
  const weekday = parts[5] === '*' ? 'MON' : parts[5]

  if (parts[2] === '*') {
    return { cadence: 'HOURLY', hour: '0', minute, weekday: 'MON' }
  }

  if (parts[5] !== '*') {
    return { cadence: 'WEEKLY', hour, minute, weekday }
  }

  return { cadence: 'DAILY', hour, minute, weekday: 'MON' }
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

function formatTriggerMode(value?: string | null) {
  if (!value) {
    return '-'
  }

  return value
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ')
}
