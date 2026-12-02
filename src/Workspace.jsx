import { useCallback, useEffect, useRef, useState } from 'react'
import { useTranslation } from 'react-i18next'
import i18n from './i18n.js'

const API_BASE = 'http://localhost:8080/api'
const PAGE_SIZE = 100
const DATA_REFRESH_INTERVAL_MS = 30_000
const ROLES = ['ADMIN', 'ACCOUNTANT', 'MANAGER', 'DRIVER']
const CREATE_USER_ROLES = ['ACCOUNTANT', 'MANAGER', 'ADMIN']
const TRANSACTION_TYPES_BY_DIRECTION = {
  INBOUND: ['LOAD', 'RECEIPT', 'UNLOAD'],
  OUTBOUND: ['LOAD', 'ISSUE', 'DELIVERY'],
  TRANSFER: ['LOAD', 'TRANSFER', 'UNLOAD'],
  DELIVERY: ['LOAD', 'UNLOAD'],
}
const NOW = new Date()
const TODAY = NOW.toISOString().slice(0, 10)
const START_OF_MONTH = new Date(NOW.getFullYear(), NOW.getMonth(), 1).toISOString().slice(0, 10)
function Brand() {
  return (
    <div className="brand">
      <span className="brand-mark" aria-hidden="true">
        <svg viewBox="0 0 34 34" fill="none">
          <path d="M4 8.5h17v13H4zM21 13h5.5l4 4v4.5H21z" />
          <path d="M8.5 25.5a3 3 0 1 0 0-6 3 3 0 0 0 0 6ZM25 25.5a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z" />
          <path d="M8 12h8M8 16h5" />
        </svg>
      </span>
      <span className="brand-name">haul<span>wise</span></span>
    </div>
  )
}

const NAVIGATION = {
  ADMIN: [
    ['overview', 'Overview', '▦'], ['trucks', 'Trucks', '▰'], ['inventory', 'Inventory', '▤'], ['inventory-goods', 'Goods catalog', '▧'],
    ['expenses', 'Expenses', '↗'], ['schedules', 'Schedules', '⌁'], ['routes', 'Routes', '⌖'],
    ['locations', 'Locations', '⌖'], ['users', 'Users', '♧'], ['expense-types', 'Expense types', '◷'], ['payroll', 'Payroll', '$'], ['reports', 'Reports', '▧'],
    ['settings', 'Settings', '⚙'],
  ],
  ACCOUNTANT: [
    ['overview', 'Overview', '▦'], ['inventory', 'Inventory', '▤'], ['inventory-goods', 'Goods catalog', '▧'], ['expenses', 'Expenses', '↗'],
    ['schedules', 'Schedules', '⌁'], ['payroll', 'Payroll advances', '$'], ['reports', 'Reports', '▧'], ['settings', 'Settings', '⚙'],
  ],
  MANAGER: [
    ['overview', 'Overview', '▦'], ['trucks', 'Trucks', '▰'], ['inventory', 'Inventory', '▤'], ['inventory-goods', 'Goods catalog', '▧'],
    ['expenses', 'Expenses', '↗'], ['schedules', 'Schedules', '⌁'], ['locations', 'Locations', '⌖'], ['users', 'Users', '♧'], ['reports', 'Reports', '▧'], ['settings', 'Settings', '⚙'],
  ],
  DRIVER: [
    ['overview', 'Overview', '▦'], ['trucks', 'My trucks', '▰'], ['schedules', 'My schedules', '⌁'], ['expenses', 'My expenses', '↗'], ['payroll', 'My advances', '$'], ['settings', 'Settings', '⚙'],
  ],
}

const TITLES = {
  overview: ['Operations overview', 'A live snapshot of fleet and approval activity.'],
  trucks: ['Truck management', 'Review vehicle availability, maintenance, and driver assignments.'],
  inventory: ['Inventory', 'Record inbound, outbound, and transfer transactions and assign them to schedules.'],
  'inventory-goods': ['Inventory goods', 'Manage the goods catalog used by inventory transactions.'],
  expenses: ['Expense management', 'Submit expense requests and review their approval status.'],
  schedules: ['Transport schedules', 'Plan routes, attach documents, assign transport orders, and manage schedule approvals.'],
  routes: ['Route configuration', 'Maintain the predefined routes available for schedules.'],
  locations: ['Location management', 'Maintain supplier, warehouse, and customer locations.'],
  users: ['User management', 'Create team accounts and manage roles and access.'],
  'expense-types': ['Expense type configuration', 'Maintain the types available for expense submissions.'],
  reports: ['Operations reports', 'Review transport costs and trip details across a date range.'],
  payroll: ['Payroll', 'Review payroll calculations and record employee advances.'],
  settings: ['Settings', 'Manage your language and appearance preferences.'],
}

async function apiRequest(path, token, options = {}) {
  const headers = new Headers(options.headers)
  if (token) headers.set('Authorization', `Bearer ${token}`)
  if (!headers.has('Accept-Language')) {
    headers.set('Accept-Language', i18n.resolvedLanguage || i18n.language || 'en')
  }
  if (options.body && !(options.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  const response = await fetch(`${API_BASE}${path}`, { ...options, headers, credentials: 'include' })
  if (!response.ok) {
    const body = await response.json().catch(() => null)
    const message = body?.message || body?.error
    throw new Error(message
      ? i18n.t(message)
      : i18n.t('Request failed ({{status}}). Please try again.', { status: response.status }))
  }
  if (response.status === 204) return null
  if (options.responseType === 'blob') return response.blob()
  const contentType = response.headers.get('content-type') || ''
  if (contentType.includes('application/json') || contentType.includes('+json')) {
    return response.json()
  }
  return response.text()
}

function queryString(values) {
  const query = new URLSearchParams()
  Object.entries(values).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') query.set(key, value)
  })
  return query.toString()
}

function pageQuery(extra = {}) {
  return queryString({ page: 0, size: PAGE_SIZE, ...extra })
}

function rowsOf(result) {
  return Array.isArray(result) ? result : result?.content || []
}

function money(value) {
  const language = i18n.resolvedLanguage || i18n.language
  const locale = language === 'vi' ? 'vi-VN' : 'en-US'
  return Number.isFinite(Number(value))
    ? new Intl.NumberFormat(locale, { maximumFractionDigits: 2 }).format(Number(value))
    : '—'
}

function dateTime(value) {
  if (!value) return '—'
  const parsed = new Date(value)
  const language = i18n.resolvedLanguage || i18n.language
  return Number.isNaN(parsed.getTime())
    ? value
    : parsed.toLocaleString(language === 'vi' ? 'vi-VN' : 'en-US')
}

function buildNotifications(role, permissions, schedules, expenses) {
  const can = (permission) => permissions.includes(permission)
  if (role === 'DRIVER') {
    return schedules
      .filter((schedule) => (
        ['PENDING', 'APPROVED'].includes(schedule.status)
        && !schedule.startAt
        && !schedule.endAt
      ))
      .map((schedule) => ({
        id: `schedule-${schedule.id}`,
        kind: 'newSchedule',
        page: 'schedules',
        routeName: schedule.routeName,
        scheduledAt: schedule.scheduledAt,
      }))
  }

  const items = []
  if (can('SCHEDULE_APPROVE')) {
    schedules
      .filter((schedule) => schedule.status === 'PENDING')
      .forEach((schedule) => items.push({
        id: `schedule-${schedule.id}`,
        kind: 'scheduleApproval',
        page: 'schedules',
        routeName: schedule.routeName,
        scheduledAt: schedule.scheduledAt,
      }))
  }
  if (can('EXPENSE_APPROVE')) {
    expenses
      .filter((expense) => expense.status === 'PENDING')
      .forEach((expense) => items.push({
        id: `expense-${expense.id}`,
        kind: 'expenseApproval',
        page: 'expenses',
        description: expense.description,
        type: expense.type,
        amount: expense.amount,
      }))
  }
  if (can('EXPENSE_SUBMIT')) {
    expenses
      .filter((expense) => expense.status === 'DRAFT')
      .forEach((expense) => items.push({
        id: `expense-${expense.id}`,
        kind: 'expenseSubmission',
        page: 'expenses',
        description: expense.description,
        type: expense.type,
        amount: expense.amount,
      }))
  }
  return items
}

function localDateTime(value, endOfDay = false) {
  if (!value) return ''
  return `${value}T${endOfDay ? '23:59:59' : '00:00:00'}`
}

function documentDownloadPath(value) {
  const filename = value.trim().split('/').pop()
  return `/documents/${encodeURIComponent(filename)}`
}

function FieldControl({ field, value, onChange }) {
  const { t } = useTranslation()
  const id = `field-${field.name}`
  const fieldValue = value ?? field.defaultValue ?? ''
  return (
    <label className={`workspace-field ${field.type === 'checkbox' ? 'workspace-checkbox' : ''}`} htmlFor={id}>
      <span>{t(field.label)}</span>
      {field.options ? (
        <select
          id={id}
          required={field.required !== false}
          disabled={field.disabled}
          value={fieldValue}
          onChange={(event) => onChange(field.name, event.target.value)}
        >
          {field.placeholder && <option value="">{t(field.placeholder)}</option>}
          {field.options.map((option) => (
            <option value={option.value} key={option.value}>{t(option.label)}</option>
          ))}
        </select>
      ) : field.type === 'checkbox' ? (
        <input
          id={id}
          type="checkbox"
          checked={Boolean(fieldValue)}
          onChange={(event) => onChange(field.name, event.target.checked)}
        />
      ) : field.type === 'textarea' ? (
        <textarea
          id={id}
          required={field.required !== false}
          disabled={field.disabled}
          value={fieldValue}
          placeholder={field.placeholder ? t(field.placeholder) : undefined}
          rows={3}
          onChange={(event) => onChange(field.name, event.target.value)}
        />
      ) : (
        <input
          id={id}
          type={field.type || 'text'}
          required={field.required !== false}
          disabled={field.disabled}
          min={field.min}
          minLength={field.minLength}
          step={field.step}
          placeholder={field.placeholder ? t(field.placeholder) : undefined}
          value={fieldValue}
          onChange={(event) => onChange(field.name, event.target.value)}
        />
      )}
    </label>
  )
}

function DataTable({ columns, rows, emptyText = 'No records found.' }) {
  const { t } = useTranslation()
  return (
    <div className="workspace-table-wrap">
      <table className="workspace-table">
        <thead><tr>{columns.map((column) => <th key={column.key}>{t(column.label)}</th>)}</tr></thead>
        <tbody>
          {rows.length ? rows.map((row, index) => (
            <tr
              key={row.id || row.truckId || row.userId || `${index}`}
              className={row.scheduleStatus === 'ON_SHIPPING' ? 'shipment-on-shipping' : ''}
            >
              {columns.map((column) => (
                <td key={column.key}>{column.render ? column.render(row) : (
                  ['status', 'role', 'direction'].includes(column.key) && row[column.key]
                    ? t(String(row[column.key]).replaceAll('_', ' ').toUpperCase())
                    : (row[column.key] ?? '—')
                )}</td>
              ))}
            </tr>
          )) : <tr><td className="workspace-empty" colSpan={columns.length}>{t(emptyText)}</td></tr>}
        </tbody>
      </table>
    </div>
  )
}

function StatusPill({ status, label }) {
  const { t } = useTranslation()
  return <span className={`status-pill status-${String(status || 'unknown').toLowerCase()}`}>{label || t(String(status || '—').replaceAll('_', ' ').toUpperCase())}</span>
}

function Workspace({ username, token, role, permissions, theme, onThemeChange, onLogout }) {
  const { t } = useTranslation()
  const can = (permission) => Array.isArray(permissions) && permissions.includes(permission)
  const language = i18n.resolvedLanguage || i18n.language
  const translate = (value, activeLanguage = language) => t(value, { lng: activeLanguage })
  const roleNavigation = (NAVIGATION[role] || NAVIGATION.DRIVER).map(([key, label, icon]) => (
    [key, translate(label, language), icon]
  ))
  const todayLabel = new Intl.DateTimeFormat(language === 'vi' ? 'vi-VN' : 'en-US', {
    weekday: 'long',
    month: 'long',
    day: 'numeric',
  }).format(NOW).toLocaleUpperCase(language === 'vi' ? 'vi-VN' : 'en-US')
  const [page, setPage] = useState('overview')
  const [records, setRecords] = useState([])
  const [support, setSupport] = useState({})
  const [loading, setLoading] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [notifications, setNotifications] = useState([])
  const [notificationsOpen, setNotificationsOpen] = useState(false)
  const [notificationsUnread, setNotificationsUnread] = useState(false)
  const [notificationToast, setNotificationToast] = useState(null)
  const [notificationPopupEnabled, setNotificationPopupEnabled] = useState(true)
  const [notificationPopupSaving, setNotificationPopupSaving] = useState(false)
  const [languageSaving, setLanguageSaving] = useState(false)
  const [themeSaving, setThemeSaving] = useState(false)
  const [refreshKey, setRefreshKey] = useState(0)
  const [search, setSearch] = useState('')
  const [searchInput, setSearchInput] = useState('')
  const [editing, setEditing] = useState(null)
  const [formValues, setFormValues] = useState({})
  const [scheduleSalarySelections, setScheduleSalarySelections] = useState({})
  const [userSalarySelections, setUserSalarySelections] = useState({})
  const [profileValues, setProfileValues] = useState(null)
  const [truckDriverSelections, setTruckDriverSelections] = useState({})
  const [reportKind, setReportKind] = useState('transportation')
  const [reportData, setReportData] = useState(null)
  const [reportFilters, setReportFilters] = useState({
    from: START_OF_MONTH,
    to: TODAY,
    truckId: '',
    userId: '',
  })
  const [advanceFilters, setAdvanceFilters] = useState({
    from: START_OF_MONTH,
    to: TODAY,
    userId: '',
  })
  const [appliedAdvanceFilters, setAppliedAdvanceFilters] = useState({
    from: START_OF_MONTH,
    to: TODAY,
    userId: '',
  })
  const [scheduleOrderSelections, setScheduleOrderSelections] = useState({})
  const requestId = useRef(0)
  const loadingRef = useRef(false)
  const knownNotificationIdsRef = useRef(new Set())
  const notificationInitializedRef = useRef(false)
  const notificationPopupEnabledRef = useRef(true)
  const notificationsOpenRef = useRef(false)

  useEffect(() => {
    notificationPopupEnabledRef.current = notificationPopupEnabled
  }, [notificationPopupEnabled])

  useEffect(() => {
    notificationsOpenRef.current = notificationsOpen
  }, [notificationsOpen])

  useEffect(() => {
    let active = true
    apiRequest('/settings', token)
      .then(async (settings) => {
        if (active) {
          if (['en', 'vi'].includes(settings?.language)) {
            await i18n.changeLanguage(settings.language)
          }
          if (['light', 'dark'].includes(settings?.theme)) {
            onThemeChange(settings.theme)
          }
          setNotificationPopupEnabled(settings?.notificationPopup !== 'false')
        }
        return undefined
      })
      .catch((settingsError) => {
        if (active) {
          setError(i18n.t(settingsError instanceof Error ? settingsError.message : 'Unable to load settings.'))
        }
      })
    return () => {
      active = false
    }
  }, [onThemeChange, token, username])

  useEffect(() => {
    let active = true
    async function refreshNotifications() {
      try {
        const scheduleRequest = role === 'DRIVER'
          ? apiRequest(`/schedules/me?${pageQuery()}`, token)
          : permissions.includes('SCHEDULE_APPROVE')
            ? apiRequest(`/schedules?${pageQuery()}`, token)
            : Promise.resolve([])
        const expenseRequest = permissions.includes('EXPENSE_APPROVE') || permissions.includes('EXPENSE_SUBMIT')
          ? apiRequest(`/expenses?${pageQuery()}`, token)
          : Promise.resolve([])
        const [scheduleResult, expenseResult] = await Promise.all([scheduleRequest, expenseRequest])
        if (!active) return

        const nextNotifications = buildNotifications(
          role,
          permissions,
          rowsOf(scheduleResult),
          rowsOf(expenseResult),
        )
        const nextIds = new Set(nextNotifications.map((item) => item.id))
        if (notificationInitializedRef.current) {
          const newlyReceived = nextNotifications.filter((item) => !knownNotificationIdsRef.current.has(item.id))
          if (newlyReceived.length && !notificationsOpenRef.current) {
            setNotificationsUnread(true)
            if (notificationPopupEnabledRef.current) setNotificationToast(newlyReceived[0])
          }
        } else {
          notificationInitializedRef.current = true
          setNotificationsUnread(nextNotifications.length > 0)
        }
        knownNotificationIdsRef.current = nextIds
        setNotifications(nextNotifications)
      } catch (notificationError) {
        if (active) {
          setError(i18n.t(notificationError instanceof Error ? notificationError.message : 'Unable to load notifications.'))
        }
      }
    }

    refreshNotifications()
    const intervalId = window.setInterval(() => {
      if (document.visibilityState === 'visible') refreshNotifications()
    }, DATA_REFRESH_INTERVAL_MS)
    return () => {
      active = false
      window.clearInterval(intervalId)
    }
  }, [permissions, role, token])

  useEffect(() => {
    if (!notificationToast) return undefined
    const timeoutId = window.setTimeout(() => setNotificationToast(null), 7000)
    return () => window.clearTimeout(timeoutId)
  }, [notificationToast])

  async function handleLanguageChange(nextLanguage) {
    setLanguageSaving(true)
    setError('')
    setNotice('')
    try {
      await apiRequest('/settings/language', token, {
        method: 'PUT',
        body: JSON.stringify({ value: nextLanguage }),
      })
      await i18n.changeLanguage(nextLanguage)
      setNotice(t('Language preference saved.'))
    } catch (saveError) {
      setError(saveError instanceof Error ? saveError.message : 'Unable to save the language preference.')
    } finally {
      setLanguageSaving(false)
    }
  }

  async function handleThemeChange(nextTheme) {
    setThemeSaving(true)
    setError('')
    setNotice('')
    try {
      await apiRequest('/settings', token, {
        method: 'PUT',
        body: JSON.stringify({ key: 'theme', value: nextTheme }),
      })
      onThemeChange(nextTheme)
      setNotice(t('Theme preference saved.'))
    } catch (saveError) {
      setError(saveError instanceof Error ? saveError.message : 'Unable to save the theme preference.')
    } finally {
      setThemeSaving(false)
    }
  }

  async function handleNotificationPopupChange(nextEnabled) {
    setNotificationPopupEnabled(nextEnabled)
    setNotificationPopupSaving(true)
    setError('')
    setNotice('')
    try {
      await apiRequest('/settings', token, {
        method: 'PUT',
        body: JSON.stringify({ key: 'notificationPopup', value: String(nextEnabled) }),
      })
      setNotice(t('Notification preference saved.'))
    } catch (saveError) {
      setNotificationPopupEnabled(!nextEnabled)
      setError(saveError instanceof Error ? saveError.message : 'Unable to save the notification preference.')
    } finally {
      setNotificationPopupSaving(false)
    }
  }

  const canManage = can('USER_WRITE')
  const canReadUserSalaries = can('USER_SALARY_READ')
  const canWriteUserSalaries = can('USER_SALARY_WRITE')
  const canAssignTrucks = can('TRUCK_ASSIGN') && can('USER_READ')
  const canWriteInventory = can('INVENTORY_WRITE')
  const canReadInventory = can('INVENTORY_READ')
  const isDriver = role === 'DRIVER'
  const isAccountant = role === 'ACCOUNTANT'
  const isManager = role === 'MANAGER'
  const canManageScheduleInventory = role === 'ADMIN' || isManager
  const canWriteScheduleSalary = can('SCHEDULE_SALARY_WRITE')

  const loadPage = useCallback(async ({ silent = false } = {}) => {
    if (silent && loadingRef.current) return
    const currentRequest = ++requestId.current
    loadingRef.current = true
    if (!silent) {
      setLoading(true)
      setError('')
    }
    try {
      let result = []
      let extra = {}
      if (page === 'overview') {
        const [pending, trucks, schedules, expenses, advances, users, profile] = await Promise.all([
          isDriver ? Promise.resolve(null) : apiRequest('/notifications/pending-approvals', token),
          isDriver
            ? apiRequest(`/trucks/me?${pageQuery()}`, token)
            : isAccountant ? Promise.resolve(null) : apiRequest(`/trucks?${pageQuery()}`, token),
          apiRequest(`${isDriver ? '/schedules/me' : '/schedules'}?${pageQuery()}`, token),
          apiRequest(`${isDriver ? '/expenses/me' : '/expenses'}?${pageQuery()}`, token),
          isAccountant ? apiRequest('/payroll/advances', token) : Promise.resolve(null),
          isAccountant ? apiRequest(`/users?${pageQuery()}`, token) : Promise.resolve(null),
          isDriver ? apiRequest('/users/me', token) : Promise.resolve(null),
        ])
        result = []
        extra = {
          pending,
          trucks: rowsOf(trucks),
          schedules: rowsOf(schedules),
          expenses: rowsOf(expenses),
          advances: rowsOf(advances),
          users: rowsOf(users),
          profile,
        }
      } else if (page === 'trucks') {
        result = rowsOf(await apiRequest(`${isDriver ? '/trucks/me' : '/trucks'}?${pageQuery()}`, token))
        extra.users = canAssignTrucks ? rowsOf(await apiRequest(`/users?${pageQuery()}`, token)) : []
      } else if (page === 'inventory') {
        const [orders, balances, events, goods, locations] = await Promise.all([
          apiRequest(`/transport-orders?${pageQuery()}`, token),
          apiRequest(`/inventory/warehouse-balances?${pageQuery()}`, token),
          apiRequest(`/inventory/events?${pageQuery()}`, token),
          apiRequest(`/inventory/goods?${pageQuery()}`, token),
          canWriteInventory ? apiRequest(`/locations?${pageQuery()}`, token) : Promise.resolve([]),
        ])
        result = rowsOf(orders)
        extra = {
          transportOrders: rowsOf(orders),
          balances: rowsOf(balances),
          events: rowsOf(events),
          goods: rowsOf(goods),
          locations: rowsOf(locations),
        }
      } else if (page === 'inventory-goods') {
        result = rowsOf(await apiRequest(`/inventory/goods?${pageQuery()}`, token))
      } else if (page === 'expenses') {
        result = rowsOf(await apiRequest(`${isDriver ? '/expenses/me' : '/expenses'}?${pageQuery()}`, token))
        const [trucks, schedules, types, users] = await Promise.all([
          apiRequest(`${isDriver ? '/trucks/me' : '/trucks'}?${pageQuery()}`, token),
          apiRequest(`${isDriver ? '/schedules/me' : '/schedules'}?${pageQuery()}`, token),
          apiRequest(`/config/expense-types?${pageQuery()}`, token),
          isDriver ? Promise.resolve([]) : apiRequest(`/users?${pageQuery()}`, token),
        ])
        extra = { trucks: rowsOf(trucks), schedules: rowsOf(schedules), expenseTypes: rowsOf(types), users: rowsOf(users) }
      } else if (page === 'schedules') {
        result = rowsOf(await apiRequest(`${isDriver ? '/schedules/me' : '/schedules'}?${pageQuery()}`, token))
        const [routes, trucks, users, transportOrders] = await Promise.all([
          apiRequest(`/routes?${pageQuery()}`, token),
          apiRequest(`${isDriver ? '/trucks/me' : '/trucks'}?${pageQuery()}`, token),
          isDriver ? Promise.resolve([]) : apiRequest(`/users?${pageQuery()}`, token),
          canReadInventory ? apiRequest(`/transport-orders?${pageQuery()}`, token) : Promise.resolve([]),
        ])
        const orderRows = rowsOf(transportOrders)
        const scheduleOrderRows = orderRows.filter((order) => result.some((schedule) => schedule.id === order.scheduleId))
        const events = isDriver
          ? (await Promise.all(scheduleOrderRows.map((order) =>
            apiRequest(`/transport-orders/${order.id}/inventory-events`, token),
          ))).flat()
          : []
        extra = {
          routes: rowsOf(routes),
          trucks: rowsOf(trucks),
          users: rowsOf(users),
          transportOrders: orderRows,
          events,
        }
      } else if (page === 'routes') {
        result = rowsOf(await apiRequest(`/routes?${pageQuery()}`, token))
        extra.locations = rowsOf(await apiRequest(`/locations?${pageQuery()}`, token))
      } else if (page === 'locations') {
        result = rowsOf(await apiRequest(`/locations?${pageQuery()}`, token))
      } else if (page === 'users') {
        const [users, salaries] = await Promise.all([
          apiRequest(`/users?${pageQuery()}`, token),
          canReadUserSalaries ? apiRequest(`/users/salaries?${pageQuery()}`, token) : Promise.resolve([]),
        ])
        const salaryByUserId = new Map(rowsOf(salaries).map((salary) => [salary.userId, salary.baseSalary]))
        result = rowsOf(users).map((user) => ({
          ...user,
          ...(salaryByUserId.has(user.id) ? { baseSalary: salaryByUserId.get(user.id) } : {}),
        }))
      } else if (page === 'expense-types') {
        result = rowsOf(await apiRequest(`/config/expense-types?${pageQuery()}`, token))
      } else if (page === 'payroll' && (isDriver || isAccountant)) {
        if (isDriver) {
          result = rowsOf(await apiRequest('/payroll/advances/me', token))
        } else {
          const [advances, users] = await Promise.all([
            apiRequest(`/payroll/advances?${queryString(appliedAdvanceFilters)}`, token),
            apiRequest(`/users?${pageQuery()}`, token),
          ])
          result = rowsOf(advances)
          extra.users = rowsOf(users)
        }
      } else if (page === 'reports' || page === 'payroll') {
        const [trucks, users] = await Promise.all([
          apiRequest(`/trucks?${pageQuery()}`, token),
          apiRequest(`/users?${pageQuery()}`, token),
        ])
        extra = { trucks: rowsOf(trucks), users: rowsOf(users) }
        result = []
      } else if (page === 'settings') {
        extra.profile = await apiRequest('/users/me', token)
      }
      if (currentRequest === requestId.current) {
        setRecords(result)
        setSupport(extra)
        setError('')
      }
    } catch (loadError) {
      if (currentRequest === requestId.current) {
        if (!silent) {
          setRecords([])
          setSupport({})
        }
        setError(i18n.t(loadError instanceof Error ? loadError.message : 'Unable to load this section.'))
      }
    } finally {
      if (currentRequest === requestId.current) {
        loadingRef.current = false
        if (!silent) setLoading(false)
      }
    }
  }, [appliedAdvanceFilters, canAssignTrucks, canReadInventory, canReadUserSalaries, canWriteInventory, isAccountant, isDriver, page, token])

  useEffect(() => {
    let active = true
    Promise.resolve().then(() => {
      if (active) loadPage()
    })
    return () => {
      active = false
    }
  }, [loadPage, refreshKey])

  useEffect(() => {
    const intervalId = window.setInterval(() => {
      if (document.visibilityState === 'visible') loadPage({ silent: true })
    }, DATA_REFRESH_INTERVAL_MS)
    return () => window.clearInterval(intervalId)
  }, [loadPage])

  const refresh = () => setRefreshKey((value) => value + 1)

  function navigatePage(nextPage) {
    setPage(nextPage)
    setFormValues({})
    setProfileValues(null)
    setEditing(null)
    setReportData(null)
    setNotice('')
    setError('')
  }

  async function mutate(action, successMessage) {
    setBusy(true)
    setError('')
    setNotice('')
    try {
      await action()
      setNotice(t(successMessage))
      setEditing(null)
      setFormValues({})
      refresh()
      return true
    } catch (actionError) {
      setError(t(actionError instanceof Error ? actionError.message : 'The request could not be completed.'))
      return false
    } finally {
      setBusy(false)
    }
  }

  async function changeDriverAvailability() {
    const nextOnline = !support.profile?.online
    await mutate(() => apiRequest('/users/me/availability', token, {
      method: 'PATCH',
      body: JSON.stringify({ online: nextOnline }),
    }), nextOnline ? 'You are now online.' : 'You are now offline.')
  }

  async function saveProfile(event) {
    event.preventDefault()
    const values = profileValues || {
      fullName: support.profile?.fullName || '',
      email: support.profile?.email || '',
    }
    const saved = await mutate(() => apiRequest('/users/me', token, {
      method: 'PATCH',
      body: JSON.stringify({
        fullName: values.fullName.trim(),
        email: values.email.trim(),
      }),
    }), 'Account details saved.')
    if (saved) setProfileValues(null)
  }

  function setField(name, value) {
    if (name === 'scheduleSelection') {
      setFormValues((current) => ({ ...current, scheduleSelection: value, scheduleId: value }))
      return
    }
    setFormValues((current) => ({
      ...current,
      [name]: value,
      ...(name === 'driverId' ? { truckId: '' } : {}),
    }))
  }

  function beginEdit(record, fields) {
    setEditing(record.id)
    setFormValues(Object.fromEntries(fields.map((field) => {
      const value = record[field.name] ?? ''
      return [field.name, typeof value === 'boolean' ? String(value) : value]
    })))
    setNotice('')
  }

  function formFields() {
    if (page === 'trucks') return [
      { name: 'licensePlate', label: 'License plate', defaultValue: '' },
      { name: 'capacity', label: 'Capacity', type: 'number', min: '0', step: 'any' },
      { name: 'status', label: 'Status', defaultValue: 'AVAILABLE', options: ['AVAILABLE', 'IN_USE', 'UNDER_MAINTENANCE'].map((item) => ({ value: item, label: item.replaceAll('_', ' ') })) },
    ]
    if (page === 'routes') return [
      { name: 'originLocationId', label: 'Origin', placeholder: 'Select an origin', options: (support.locations || []).filter((location) => location.status === 'ACTIVE').map((location) => ({ value: location.id, label: `${location.locationName} · ${location.province}` })) },
      { name: 'destinationLocationId', label: 'Destination', placeholder: 'Select a destination', options: (support.locations || []).filter((location) => location.status === 'ACTIVE').map((location) => ({ value: location.id, label: `${location.locationName} · ${location.province}` })) },
      { name: 'active', label: 'Status', defaultValue: 'true', options: [{ value: 'true', label: 'Active' }, { value: 'false', label: 'Inactive' }] },
    ]
    if (page === 'locations') return [
      { name: 'locationName', label: 'Location name' },
      { name: 'province', label: 'Province' },
      { name: 'status', label: 'Status', defaultValue: 'ACTIVE', options: ['ACTIVE', 'INACTIVE'].map((item) => ({ value: item, label: item })) },
      { name: 'address', label: 'Address' },
      { name: 'locationType', label: 'Location type', placeholder: 'Select a location type', options: ['SUPPLIER', 'WAREHOUSE', 'CUSTOMER', 'OTHER'].map((item) => ({ value: item, label: item })) },
    ]
    if (page === 'expense-types') return [
      { name: 'name', label: 'Expense type' },
      { name: 'active', label: 'Status', defaultValue: 'true', options: [{ value: 'true', label: 'Active' }, { value: 'false', label: 'Inactive' }] },
    ]
    if (page === 'inventory-goods') return [
      { name: 'name', label: 'Goods name' },
      { name: 'goodCode', label: 'Goods code' },
      { name: 'description', label: 'Description', type: 'textarea', required: false },
    ]
    if (page === 'users') return [
      { name: 'username', label: 'Username' }, { name: 'fullName', label: 'Full name' },
      { name: 'email', label: 'Gmail', type: 'email', required: false },
      { name: 'password', label: 'Temporary password', type: 'password', minLength: 8 },
      { name: 'role', label: 'Role', options: CREATE_USER_ROLES.map((item) => ({ value: item, label: item })) },
    ]
    if (page === 'expenses') return [
      ...(!isDriver ? [
        { name: 'truckId', label: 'Truck', placeholder: 'Select a truck', options: (support.trucks || []).map((truck) => ({ value: truck.id, label: truck.licensePlate })) },
        { name: 'scheduleId', label: 'Schedule (optional)', required: false, options: [{ value: '', label: 'Not linked to a schedule' }, ...(support.schedules || []).map((schedule) => ({ value: schedule.id, label: `${schedule.routeName || schedule.routeId} · ${dateTime(schedule.scheduledAt)}` }))] },
      ] : []),
      { name: 'typeId', label: 'Expense type', placeholder: 'Select an expense type', options: (support.expenseTypes || []).filter((type) => type.active).map((type) => ({ value: type.id, label: type.name })) },
      { name: 'amount', label: 'Amount', type: 'number', min: '0.01', step: '0.01' },
      { name: 'description', label: 'Description', type: 'textarea', required: false },
    ]
    if (page === 'schedules') {
      const driverField = {
        name: 'driverId',
        label: 'Driver',
        placeholder: 'Select a driver',
        options: (support.users || [])
          .filter((user) => user.role === 'DRIVER' && user.enabled && user.online)
          .map((user) => ({ value: user.id, label: user.fullName || user.username })),
      }
      if (isDriver) return []
      const truckField = {
        name: 'truckId',
        label: 'Truck',
        placeholder: !formValues.driverId ? 'Select a driver first' : 'Select a truck',
        disabled: !formValues.driverId,
        options: (support.trucks || [])
          .filter((truck) => formValues.driverId && truck.driverId === formValues.driverId)
          .map((truck) => ({ value: truck.id, label: truck.licensePlate })),
      }
      return [
        driverField,
        truckField,
      ]
    }
    return []
  }

  async function submitRecord(event) {
    event.preventDefault()
    const values = { ...formValues }
    if (page === 'trucks') {
      const capacity = Number(values.capacity)
      if (!values.licensePlate?.trim()) {
        setError(t('Enter a license plate.'))
        return
      }
      if (!Number.isFinite(capacity) || capacity <= 0) {
        setError(t('Capacity must be greater than zero.'))
        return
      }
      const payload = {
        ...values,
        licensePlate: values.licensePlate.trim(),
        capacity,
        status: values.status || 'AVAILABLE',
        ...(editing ? {} : { driverId: null }),
      }
      await mutate(() => apiRequest(editing ? `/trucks/${editing}` : '/trucks', token, {
        method: editing ? 'PUT' : 'POST', body: JSON.stringify(payload),
      }), editing ? 'Truck updated.' : 'Truck created.')
    } else if (page === 'routes') {
      const payload = { ...values, active: values.active !== 'false' }
      await mutate(() => apiRequest(editing ? `/routes/${editing}` : '/routes', token, {
        method: editing ? 'PUT' : 'POST', body: JSON.stringify(payload),
      }), editing ? 'Route updated.' : 'Route created.')
    } else if (page === 'locations') {
      await mutate(() => apiRequest(editing ? `/locations/${editing}` : '/locations', token, {
        method: editing ? 'PUT' : 'POST', body: JSON.stringify(values),
      }), editing ? 'Location updated.' : 'Location created.')
    } else if (page === 'expense-types') {
      const payload = { ...values, active: values.active !== 'false' }
      await mutate(() => apiRequest(editing ? `/config/expense-types/${editing}` : '/config/expense-types', token, {
        method: editing ? 'PUT' : 'POST', body: JSON.stringify(payload),
      }), editing ? 'Expense type updated.' : 'Expense type created.')
    } else if (page === 'inventory-goods') {
      const payload = {
        name: values.name?.trim(),
        goodCode: values.goodCode?.trim(),
        description: values.description?.trim() || null,
      }
      if (!payload.name || !payload.goodCode) {
        setError(t('Goods name and code are required.'))
        return
      }
      await mutate(() => apiRequest(editing ? `/inventory/goods/${editing}` : '/inventory/goods', token, {
        method: editing ? 'PUT' : 'POST',
        body: JSON.stringify(payload),
      }), editing ? 'Goods updated.' : 'Goods created.')
    } else if (page === 'users') {
      const { password, ...user } = values
      await mutate(() => apiRequest('/users', token, {
        method: 'POST', body: JSON.stringify({ ...user, password }),
      }), 'User account created.')
    } else if (page === 'expenses') {
      const amount = Number(values.amount)
      const currentTruck = isDriver
        ? (support.trucks || []).find((truck) => truck.driverId)
        : null
      const currentSchedule = isDriver
        ? (support.schedules || []).find((schedule) => schedule.startAt && !schedule.endAt)
        : null
      const truckId = isDriver ? currentTruck?.id : values.truckId
      const scheduleId = isDriver ? currentSchedule?.id : values.scheduleId
      if (!truckId) {
        setError(t(isDriver ? 'No truck is assigned to your account.' : 'Select a truck for this expense.'))
        return
      }
      if (!values.typeId) {
        setError(t('Select an expense type.'))
        return
      }
      if (!Number.isFinite(amount) || amount <= 0) {
        setError(t('Amount must be greater than zero.'))
        return
      }
      await mutate(() => apiRequest('/expenses', token, {
        method: 'POST',
        body: JSON.stringify({
          truckId,
          ...(scheduleId ? { scheduleId } : {}),
          typeId: values.typeId,
          amount,
          description: values.description?.trim() || null,
        }),
      }), 'Expense saved as a draft.')
    } else if (page === 'schedules') {
      if (!values.driverId) {
        setError(t('Select a driver for this schedule.'))
        return
      }
      if (!values.truckId) {
        setError(t('Select a truck for this schedule.'))
        return
      }
      const payload = {
        truckId: values.truckId,
        driverId: values.driverId,
        documentUrls: null,
      }
      await mutate(() => apiRequest('/schedules', token, {
        method: 'POST', body: JSON.stringify(payload),
      }), 'Schedule created.')
    }
  }

  async function uploadScheduleDocument(scheduleId, file) {
    const body = new FormData()
    body.append('file', file)
    await mutate(
      () => apiRequest(`/documents/schedules/${scheduleId}`, token, { method: 'PUT', body }),
      'Schedule document replaced.',
    )
  }

  async function updateScheduleSalary(schedule) {
    const scheduleSalary = Number(scheduleSalarySelections[schedule.id] ?? schedule.scheduleSalary ?? 0)
    if (!Number.isFinite(scheduleSalary) || scheduleSalary < 0) {
      setError(t('Schedule salary must be zero or greater.'))
      return
    }
    if (await mutate(() => apiRequest(`/schedules/${schedule.id}/salary`, token, {
      method: 'PATCH',
      body: JSON.stringify({ scheduleSalary }),
    }), 'Schedule salary updated.')) {
      setScheduleSalarySelections((current) => {
        const next = { ...current }
        delete next[schedule.id]
        return next
      })
    }
  }

  async function changeStatus(kind, id, status) {
    await mutate(
      () => apiRequest(`/${kind}/${id}/status?${queryString({ status })}`, token, { method: 'PATCH' }),
      t('{{item}} marked {{status}}.', {
        item: t(kind === 'expenses' ? 'Expense' : 'Schedule'),
        status: t(status.toLowerCase()),
      }),
    )
  }

  async function submitForApproval(kind, id) {
    await mutate(() => apiRequest(`/${kind}/${id}/submit`, token, { method: 'POST' }), 'Submitted for approval.')
  }

  async function updateAdvanceStatus(id, status) {
    await mutate(
      () => apiRequest(`/payroll/advances/${id}/status`, token, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      }),
      status === 'APPROVED' ? 'Payroll advance approved.' : 'Payroll advance rejected.',
    )
  }

  async function unsubmitDraft(kind, id) {
    if (!window.confirm(t('Unsubmit {{item}}? This will delete the draft.', {
      item: t(kind === 'expenses' ? 'Expense' : 'Schedule'),
    }))) return
    await mutate(
      () => apiRequest(`/${kind}/${id}/unsubmit`, token, { method: 'DELETE' }),
      'Draft deleted.',
    )
  }

  async function assignTruck(truckId) {
    const driverId = truckDriverSelections[truckId]
    if (!driverId) return
    if (await mutate(() => apiRequest(`/trucks/${truckId}/assign`, token, {
      method: 'PUT',
      body: JSON.stringify({ driverId }),
    }), 'Driver assigned to truck.')) {
      setTruckDriverSelections((current) => ({ ...current, [truckId]: '' }))
    }
  }

  async function maintainTruck(truckId) {
    await mutate(
      () => apiRequest(`/trucks/${truckId}/maintain`, token, { method: 'POST' }),
      'Truck marked for maintenance.',
    )
  }

  async function completeTruckMaintenance(truckId) {
    await mutate(
      () => apiRequest(`/trucks/${truckId}/complete-maintain`, token, { method: 'POST' }),
      'Truck maintenance completed.',
    )
  }

  async function endJourney(id) {
    await mutate(
      () => apiRequest(`/schedules/${id}/end-journey`, token, { method: 'POST' }),
      'Journey ended.',
    )
  }

  async function startJourney(id) {
    await mutate(
      () => apiRequest(`/schedules/${id}/start-journey`, token, { method: 'POST' }),
      'Journey started.',
    )
  }

  function orderEvents(orderId) {
    return (support.events || []).filter((event) => event.transportOrderId === orderId)
  }

  function nextJourneyStep(order) {
    const recorded = new Set(orderEvents(order.id).map((event) => event.transactionType))
    return (TRANSACTION_TYPES_BY_DIRECTION[order.direction] || []).find((type) => !recorded.has(type))
  }

  function scheduleTransactionsComplete(schedule) {
    return (support.transportOrders || [])
      .filter((order) => order.scheduleId === schedule.id)
      .every((order) => !nextJourneyStep(order))
  }

  async function recordJourneyEvent(scheduleId, orderId, transactionType) {
    await mutate(
      () => apiRequest(`/schedules/${scheduleId}/transport-orders/${orderId}/inventory-events`, token, {
        method: 'POST',
        body: JSON.stringify({ transactionType }),
      }),
      'Inventory transaction recorded.',
    )
  }

  async function assignTransportOrder(scheduleId) {
    const transportOrderId = scheduleOrderSelections[scheduleId]
    if (!transportOrderId) return
    if (await mutate(
      () => apiRequest('/schedule-goods', token, {
        method: 'POST',
        body: JSON.stringify({ scheduleId, transportOrderId }),
      }),
      'Transport order assigned to schedule.',
    )) {
      setScheduleOrderSelections((current) => ({ ...current, [scheduleId]: '' }))
    }
  }

  async function updateUser(user, patch) {
    await mutate(() => apiRequest(`/users/${user.id}`, token, {
      method: 'PATCH',
      body: JSON.stringify({ role: patch.role || user.role, enabled: patch.enabled ?? user.enabled, fullName: user.fullName }),
    }), 'User updated.')
  }

  async function updateUserSalary(user) {
    const baseSalary = Number(userSalarySelections[user.id] ?? user.baseSalary ?? 0)
    if (!Number.isFinite(baseSalary) || baseSalary < 0) {
      setError(t('Salary must be zero or greater.'))
      return
    }
    if (await mutate(() => apiRequest(`/users/${user.id}/salary`, token, {
      method: 'PATCH',
      body: JSON.stringify({ baseSalary }),
    }), 'Salary updated.')) {
      setUserSalarySelections((current) => {
        const next = { ...current }
        delete next[user.id]
        return next
      })
    }
  }

  async function deleteRecord(path, label) {
    if (!window.confirm(t('Delete this {{item}}? This action cannot be undone.', { item: t(label) }))) return
    await mutate(
      () => apiRequest(path, token, { method: 'DELETE' }),
      t('{{item}} deleted.', { item: t(label) }),
    )
  }

  async function downloadFile(path, filename) {
    setError('')
    try {
      const blob = await apiRequest(path, token, { responseType: 'blob' })
      const href = URL.createObjectURL(blob)
      const anchor = document.createElement('a')
      anchor.href = href
      anchor.download = filename
      anchor.click()
      window.setTimeout(() => URL.revokeObjectURL(href), 1000)
    } catch (downloadError) {
      setError(t(downloadError instanceof Error ? downloadError.message : 'Download failed.'))
    }
  }

  async function runReport(event) {
    event.preventDefault()
    setError('')
    setNotice('')
    setBusy(true)
    try {
      const from = reportFilters.from
      const to = reportFilters.to
      const fromDateTime = localDateTime(from)
      const toDateTime = localDateTime(to, true)
      let result
      if (page === 'payroll' || reportKind === 'payroll') {
        if (!reportFilters.userId) throw new Error(t('Select an employee to view payroll.'))
        result = await apiRequest(`/payroll/${reportFilters.userId}?${queryString({ from, to })}`, token)
      } else if (reportKind === 'truck-expenses') {
        if (!reportFilters.truckId) throw new Error(t('Select a truck to view its expenses.'))
        result = await apiRequest(`/reports/truck-expenses/${reportFilters.truckId}?${pageQuery()}`, token)
      } else if (reportKind === 'truck-schedules') {
        if (!reportFilters.truckId) throw new Error(t('Select a truck to view its schedules.'))
        result = await apiRequest(`/reports/schedules/${reportFilters.truckId}?${pageQuery({ from: fromDateTime, to: toDateTime })}`, token)
      } else if (reportKind === 'schedules') {
        result = await apiRequest(`/reports/schedules?${pageQuery({ from: fromDateTime, to: toDateTime })}`, token)
      } else {
        result = await apiRequest('/reports/transportation-expenses', token)
      }
      setReportData(result)
    } catch (reportError) {
      setError(t(reportError instanceof Error ? reportError.message : 'Unable to generate the report.'))
    } finally {
      setBusy(false)
    }
  }

  const pageName = translate(
    page === 'payroll' && isDriver ? 'My advances'
      : page === 'payroll' && isAccountant ? 'Payroll advances'
        : TITLES[page]?.[0] || 'Workspace',
    language,
  )
  const pageDescription = translate(
    page === 'payroll' && (isDriver || isAccountant)
      ? 'Submit and review payroll advances.'
      : page === 'overview' && isDriver
        ? 'Your vehicle, journeys, and expenses at a glance.'
        : page === 'overview' && isAccountant
          ? 'Review schedule approvals and payroll advances.'
      : TITLES[page]?.[1] || '',
    language,
  )
  const fields = formFields()
  const showCreate =
    (page === 'expenses' && can('EXPENSE_CREATE')) ||
    (page === 'schedules' && can('SCHEDULE_CREATE')) ||
    (page === 'trucks' && can('TRUCK_CREATE')) ||
    (page === 'routes' && can('ROUTE_WRITE')) ||
    (page === 'locations' && can('LOCATION_WRITE')) ||
    (page === 'users' && can('USER_WRITE')) ||
    (page === 'expense-types' && can('EXPENSE_TYPE_WRITE')) ||
    (page === 'inventory-goods' && can('INVENTORY_WRITE'))

  const columns = (() => {
    const actionsColumn = (render) => ({ key: 'actions', label: t('Actions'), render })
    if (page === 'trucks') return [
      { key: 'licensePlate', label: 'License plate' }, { key: 'capacity', label: 'Capacity' },
      { key: 'status', label: 'Status', render: (row) => <StatusPill status={row.status} label={row.statusLabel} /> },
      { key: 'driverName', label: 'Driver' },
      ...((canManage || canAssignTrucks || isDriver) ? [actionsColumn((row) => <div className="row-actions">
        {canManage && <><button className="small-button" onClick={() => beginEdit(row, formFields())}>{t('Edit')}</button><button className="small-button danger-button" onClick={() => deleteRecord(`/trucks/${row.id}`, 'truck')}>{t('Delete')}</button></>}
        {canAssignTrucks && row.status === 'AVAILABLE' && !row.driverId && <>
          <select
            className="role-select"
            aria-label={`Driver for truck ${row.licensePlate}`}
            value={truckDriverSelections[row.id] || ''}
            onChange={(event) => setTruckDriverSelections((current) => ({ ...current, [row.id]: event.target.value }))}
          >
            <option value="">{t('Select driver')}</option>
            {(support.users || []).filter((user) => user.role === 'DRIVER').map((user) => <option value={user.id} key={user.id}>{user.fullName || user.username}</option>)}
          </select>
          <button className="small-button" disabled={!truckDriverSelections[row.id] || busy} onClick={() => assignTruck(row.id)}>{t('Assign')}</button>
        </>}
        {can('TRUCK_MAINTAIN') && row.status === 'AVAILABLE' && <button className="small-button" disabled={busy} onClick={() => maintainTruck(row.id)}>{t('Maintain')}</button>}
        {can('TRUCK_MAINTAIN') && row.status === 'UNDER_MAINTENANCE' && <button className="small-button" disabled={busy} onClick={() => completeTruckMaintenance(row.id)}>{t('Complete maintenance')}</button>}
      </div>)] : []),
    ]
    if (page === 'inventory') return [
      { key: 'goodsName', label: 'Goods' },
      { key: 'direction', label: 'Direction', render: (row) => <StatusPill status={row.direction} /> },
      { key: 'quantity', label: 'Quantity' },
      { key: 'originLocationName', label: 'Origin', render: (row) => `${row.originLocationName} · ${row.originProvince}` },
      { key: 'destinationLocationName', label: 'Destination', render: (row) => `${row.destinationLocationName} · ${row.destinationProvince}` },
      { key: 'scheduleStatus', label: 'Shipment status', render: (row) => <StatusPill status={row.scheduleStatus || 'UNASSIGNED'} /> },
    ]
    if (page === 'inventory-goods') return [
      { key: 'id', label: 'ID' },
      { key: 'name', label: 'Goods name' },
      { key: 'goodCode', label: 'Goods code' },
      { key: 'description', label: 'Description' },
      ...(can('INVENTORY_WRITE') ? [actionsColumn((row) => <div className="row-actions">
        <button className="small-button" onClick={() => beginEdit(row, formFields())}>{t('Edit')}</button>
        <button className="small-button danger-button" disabled={busy} onClick={() => deleteRecord(`/inventory/goods/${row.id}`, 'goods')}>{t('Delete')}</button>
      </div>)] : []),
    ]
    if (page === 'expenses') return [
      { key: 'type', label: 'Type' }, { key: 'description', label: 'Description' },
      { key: 'requesterId', label: 'Requested by', render: (row) => {
        const user = support.users?.find((item) => item.id === row.requesterId)
        return user?.fullName || user?.username || (isDriver ? username : row.requesterId) || '—'
      } },
      { key: 'truckId', label: 'Truck', render: (row) => support.trucks?.find((truck) => truck.id === row.truckId)?.licensePlate || '—' },
      { key: 'scheduleId', label: 'Schedule', render: (row) => support.schedules?.find((schedule) => schedule.id === row.scheduleId)?.routeName || '—' },
      { key: 'amount', label: 'Amount', render: (row) => money(row.amount) },
      { key: 'status', label: 'Status', render: (row) => <StatusPill status={row.status} label={row.statusLabel} /> },
      actionsColumn((row) => (
        <div className="row-actions">
          {can('EXPENSE_SUBMIT') && row.status === 'DRAFT' && <button className="small-button" disabled={busy} onClick={() => submitForApproval('expenses', row.id)}>{t('Submit')}</button>}
          {can('EXPENSE_CREATE') && row.status === 'DRAFT' && <button className="small-button danger-button" disabled={busy} onClick={() => unsubmitDraft('expenses', row.id)}>{t('Unsubmit')}</button>}
          {can('EXPENSE_APPROVE') && row.status === 'PENDING' && <>
            <button className="small-button" onClick={() => changeStatus('expenses', row.id, 'APPROVED')}>{t('Approve')}</button>
            <button className="small-button danger-button" onClick={() => changeStatus('expenses', row.id, 'REJECTED')}>{t('Reject')}</button>
          </>}
        </div>
      )),
    ]
    if (page === 'schedules') return [
      { key: 'routeName', label: 'Route' }, { key: 'scheduledAt', label: 'Scheduled at', render: (row) => dateTime(row.scheduledAt) },
      { key: 'startAt', label: 'Start', render: (row) => dateTime(row.startAt) },
      { key: 'endAt', label: 'End', render: (row) => dateTime(row.endAt) },
      { key: 'truckId', label: 'Truck', render: (row) => support.trucks?.find((truck) => truck.id === row.truckId)?.licensePlate || row.truckId || '—' },
      { key: 'driverId', label: 'Driver', render: (row) => support.users?.find((user) => user.id === row.driverId)?.fullName || (isDriver ? username : row.driverId) || '—' },
      { key: 'scheduledGoods', label: 'Scheduled goods', render: (row) => {
        const assignedOrders = (support.transportOrders || []).filter((order) => order.scheduleId === row.id)
        return assignedOrders.length
          ? <div className="journey-order-list">{assignedOrders.map((order) => <div className="journey-order" key={order.id}>
            <strong>{order.goodsName} × {order.quantity} ({t(order.direction)})</strong>
            <span>{order.originLocationName} → {order.destinationLocationName}</span>
            {isDriver && <div className="journey-event-history">
              {orderEvents(order.id).length
                ? orderEvents(order.id).map((event) => (
                  <span key={event.id}>{t(event.transactionType)} · {dateTime(event.createAt)}</span>
                ))
                : <span>{t('No transactions recorded yet.')}</span>}
            </div>}
          </div>)}</div>
          : '—'
      } },
      { key: 'scheduleSalary', label: 'Salary', render: (row) => (
        <div className="row-actions">
          <strong>{money(row.scheduleSalary)}</strong>
          {canWriteScheduleSalary && ['DRAFT', 'PENDING'].includes(row.status) && <>
            <input
              className="role-select"
              type="number"
              min="0"
              step="0.01"
              aria-label={`${t('Schedule salary')} ${row.id}`}
              value={scheduleSalarySelections[row.id] ?? row.scheduleSalary ?? 0}
              onChange={(event) => setScheduleSalarySelections((current) => ({
                ...current,
                [row.id]: event.target.value,
              }))}
            />
            <button className="small-button" disabled={busy} onClick={() => updateScheduleSalary(row)}>
              {t('Save salary')}
            </button>
          </>}
        </div>
      ) },
      { key: 'status', label: 'Status', render: (row) => <StatusPill status={row.status} label={row.statusLabel} /> },
      { key: 'documentUrls', label: 'Documents', render: (row) => row.documentUrls ? String(row.documentUrls).split(/[,\n]/).filter(Boolean).map((file) => {
        const document = file.trim()
        return <button key={document} className="inline-link" onClick={() => downloadFile(documentDownloadPath(document), document.split('/').pop())}>{document.split('/').pop()}</button>
      }) : '—' },
      actionsColumn((row) => <div className="row-actions">
        {canManageScheduleInventory && <label className="small-button upload-document-button">
          {t('Upload/replace document')}
          <input
            type="file"
            hidden
            disabled={busy}
            onChange={(event) => {
              const file = event.target.files?.[0]
              event.target.value = ''
              if (file) uploadScheduleDocument(row.id, file)
            }}
          />
        </label>}
        {isDriver && row.status === 'DRAFT' && <>
          <button className="small-button" disabled={busy} onClick={() => submitForApproval('schedules', row.id)}>{t('Submit')}</button>
          <button className="small-button danger-button" disabled={busy} onClick={() => unsubmitDraft('schedules', row.id)}>{t('Unsubmit')}</button>
        </>}
        {isDriver && row.status === 'APPROVED' && !row.startAt && <button className="small-button" disabled={busy} onClick={() => startJourney(row.id)}>{t('Start journey')}</button>}
        {isDriver && row.startAt && !row.endAt && (support.transportOrders || [])
          .filter((order) => order.scheduleId === row.id)
          .map((order) => {
            const nextStep = nextJourneyStep(order)
            return nextStep
              ? <button className="small-button" key={order.id} disabled={busy} onClick={() => recordJourneyEvent(row.id, order.id, nextStep)}>
                {t('Record')} {t(nextStep)}
              </button>
              : null
          })}
        {isDriver && row.startAt && !row.endAt && <button className="small-button" disabled={busy || !scheduleTransactionsComplete(row)} onClick={() => endJourney(row.id)}>{t('End journey')}</button>}
        {canManageScheduleInventory && row.status === 'PENDING' && canWriteInventory
          && !(support.transportOrders || []).some((order) => order.scheduleId === row.id)
          && <div className="row-actions">
          <select
            className="role-select"
            aria-label={`${t('Transport order')} ${row.id}`}
            value={scheduleOrderSelections[row.id] || ''}
            onChange={(event) => setScheduleOrderSelections((current) => ({ ...current, [row.id]: event.target.value }))}
          >
            <option value="">{t('Select transport order')}</option>
            {(support.transportOrders || []).filter((order) => {
              if (order.scheduleId) return false
              if (!row.routeId) return true
              const route = (support.routes || []).find((item) => item.id === row.routeId)
              return route
                && route.originLocationId === order.originLocationId
                && route.destinationLocationId === order.destinationLocationId
            }).map((order) => (
              <option key={order.id} value={order.id}>
                {order.goodsName} × {order.quantity} · {order.originLocationName} → {order.destinationLocationName}
              </option>
            ))}
          </select>
          <button className="small-button" disabled={busy || !scheduleOrderSelections[row.id]} onClick={() => assignTransportOrder(row.id)}>{t('Assign goods')}</button>
        </div>}
        {can('SCHEDULE_APPROVE') && row.status === 'PENDING' && <>
          <button
            className="small-button"
            disabled={busy || Number(row.scheduleSalary) === 0}
            title={Number(row.scheduleSalary) === 0 ? t('Schedule salary must be greater than zero before approval.') : undefined}
            onClick={() => changeStatus('schedules', row.id, 'APPROVED')}
          >{t('Approve')}</button>
          <button className="small-button danger-button" onClick={() => changeStatus('schedules', row.id, 'REJECTED')}>{t('Reject')}</button>
        </>}
      </div>),
    ]
    if (page === 'routes') return [
      { key: 'name', label: 'Route' },
      { key: 'originLocationName', label: 'Origin', render: (row) => `${row.originLocationName} · ${row.originProvince}` },
      { key: 'destinationLocationName', label: 'Destination', render: (row) => `${row.destinationLocationName} · ${row.destinationProvince}` },
      { key: 'active', label: 'Status', render: (row) => t(row.active ? 'Active' : 'Inactive') },
      ...(canManage ? [actionsColumn((row) => <div className="row-actions"><button className="small-button" onClick={() => beginEdit(row, formFields())}>{t('Edit')}</button><button className="small-button danger-button" onClick={() => deleteRecord(`/routes/${row.id}`, 'route')}>{t('Delete')}</button></div>)] : []),
    ]
    if (page === 'locations') return [
      { key: 'locationName', label: 'Location name' },
      { key: 'province', label: 'Province' },
      { key: 'locationType', label: 'Location type' },
      { key: 'address', label: 'Address' },
      { key: 'status', label: 'Status', render: (row) => <StatusPill status={row.status} /> },
      ...(can('LOCATION_WRITE') ? [actionsColumn((row) => <div className="row-actions">
        <button className="small-button" onClick={() => beginEdit(row, formFields())}>{t('Edit')}</button>
        <button className="small-button danger-button" onClick={() => deleteRecord(`/locations/${row.id}`, 'location')}>{t('Delete')}</button>
      </div>)] : []),
    ]
    if (page === 'users') return [
      { key: 'fullName', label: 'Name' }, { key: 'username', label: 'Username' }, { key: 'email', label: 'Gmail' }, { key: 'role', label: 'Role', render: (row) => row.roleLabel || t(row.role) },
      { key: 'online', label: 'Availability', render: (row) => row.role === 'DRIVER' ? t(row.online ? 'Online' : 'Offline') : '—' },
      { key: 'enabled', label: 'Access', render: (row) => t(row.enabled ? 'Enabled' : 'Disabled') },
      ...(canReadUserSalaries ? [{
        key: 'baseSalary',
        label: 'Base salary',
        render: (row) => <div className="row-actions">
          <strong>{money(row.baseSalary)}</strong>
          {canWriteUserSalaries && <>
            <input
              className="role-select"
              type="number"
              min="0"
              step="0.01"
              aria-label={`${t('Salary')} ${row.username}`}
              value={userSalarySelections[row.id] ?? row.baseSalary ?? 0}
              onChange={(event) => setUserSalarySelections((current) => ({ ...current, [row.id]: event.target.value }))}
            />
            <button className="small-button" disabled={busy} onClick={() => updateUserSalary(row)}>{t('Save salary')}</button>
          </>}
        </div>,
      }] : []),
      ...(canManage ? [actionsColumn((row) => <div className="row-actions">
        <select className="role-select" aria-label={`${t('Role')} ${row.username}`} value={row.role} onChange={(event) => updateUser(row, { role: event.target.value })}>{ROLES.map((item) => <option key={item} value={item}>{t(item)}</option>)}</select>
        <button className="small-button" onClick={() => updateUser(row, { enabled: !row.enabled })}>{t(row.enabled ? 'Disable' : 'Enable')}</button>
      </div>)] : []),
    ]
    if (page === 'expense-types') return [
      { key: 'name', label: 'Expense type' }, { key: 'active', label: 'Status', render: (row) => t(row.active ? 'Active' : 'Inactive') },
      actionsColumn((row) => <div className="row-actions"><button className="small-button" onClick={() => beginEdit(row, formFields())}>{t('Edit')}</button></div>),
    ]
    return []
  })()

  function renderOverview() {
    const pending = support.pending || {}
    if (isDriver) {
      const driverTruck = (support.trucks || []).find((truck) => truck.driverId) || support.trucks?.[0]
      const activeSchedule = (support.schedules || []).find((schedule) => schedule.startAt && !schedule.endAt)
      const pendingSchedules = (support.schedules || []).filter((schedule) => schedule.status === 'PENDING').length
      const pendingExpenses = (support.expenses || []).filter((expense) => expense.status === 'PENDING').length
      const metricItems = [
        { label: 'MY TRUCK', value: driverTruck?.licensePlate || '—', description: driverTruck ? t(driverTruck.status) : t('No truck is assigned to your account.'), icon: '▰' },
        { label: 'ACTIVE JOURNEY', value: activeSchedule ? t('In progress') : t('None'), description: activeSchedule?.routeName || t('No schedules are happening now.'), icon: '⌁' },
        { label: 'PENDING SCHEDULES', value: pendingSchedules, description: t('Awaiting review'), icon: '◷' },
        { label: 'AVAILABILITY', value: support.profile?.online ? t('On') : t('Off'), description: t('Driver status'), icon: '●' },
      ]
      return <>
        <div className="metric-grid workspace-metrics">
          {metricItems.map((item, index) => <article className="metric-card" key={item.label}>
            <div className="metric-top"><span>{translate(item.label, language)}</span><span className={`metric-icon ${['blue', 'green', 'amber'][index]}`}>{item.icon}</span></div>
            <strong>{item.value}</strong><p>{item.description}</p>
          </article>)}
        </div>
        <div className="workspace-overview-grid">
          <section className="panel-card workspace-section">
            <div className="panel-heading"><div><h2>{t('My current journey')}</h2><p>{t('Your active schedule and assigned vehicle.')}</p></div></div>
            {activeSchedule ? <>
              <p><strong>{t('Route')}:</strong> {activeSchedule.routeName || '—'}</p>
              <p><strong>{t('Truck')}:</strong> {driverTruck?.licensePlate || '—'}</p>
              <p><strong>{t('Started at')}:</strong> {dateTime(activeSchedule.startAt)}</p>
            </> : <p>{t('No schedules are happening now.')}</p>}
            <div className="inventory-actions">
              <button className="workspace-button secondary-button" type="button" onClick={() => navigatePage('schedules')}>{t('My schedules')}</button>
              <button className="workspace-button secondary-button" type="button" onClick={() => navigatePage('expenses')}>{t('My expenses')} ({pendingExpenses} {t('pending')})</button>
            </div>
          </section>
          <section className="panel-card workspace-section">
            <div className="panel-heading"><div><h2>{t('Quick actions')}</h2><p>{t('Submit an expense or payroll advance.')}</p></div></div>
            <div className="inventory-actions">
              <button className="workspace-button secondary-button" type="button" onClick={() => navigatePage('expenses')}>{t('Create expense')}</button>
              <button className="workspace-button secondary-button" type="button" onClick={() => navigatePage('payroll')}>{t('Submit advance')}</button>
            </div>
          </section>
        </div>
        <div className="workspace-overview-grid">
          <section className="panel-card workspace-section">
            <div className="panel-heading"><div><h2>{t('My recent schedules')}</h2><p>{t('Your latest transport schedules.')}</p></div></div>
            <DataTable columns={[
              { key: 'routeName', label: 'Route' },
              { key: 'scheduledAt', label: 'Scheduled at', render: (row) => dateTime(row.scheduledAt) },
              { key: 'status', label: 'Status', render: (row) => <StatusPill status={row.status} /> },
            ]} rows={(support.schedules || []).slice(0, 5)} />
          </section>
          <section className="panel-card workspace-section">
            <div className="panel-heading"><div><h2>{t('My recent expenses')}</h2><p>{t('Track the approval status of your expense requests.')}</p></div></div>
            <DataTable columns={[
              { key: 'type', label: 'Type' },
              { key: 'amount', label: 'Amount', render: (row) => money(row.amount) },
              { key: 'status', label: 'Status', render: (row) => <StatusPill status={row.status} label={row.statusLabel} /> },
            ]} rows={(support.expenses || []).slice(0, 5)} />
          </section>
        </div>
      </>
    }

    if (isAccountant) {
      const advances = support.advances || []
      const pendingAdvances = advances.filter((advance) => advance.status === 'PENDING')
      const pendingSchedules = (support.schedules || []).filter((schedule) => schedule.status === 'PENDING')
      const pendingAdvanceTotal = pendingAdvances.reduce((total, advance) => total + Number(advance.amount || 0), 0)
      const accountantMetrics = [
        { label: 'SCHEDULES AWAITING APPROVAL', value: pending.pendingSchedules ?? pendingSchedules.length, description: t('Review schedules with a salary set.'), icon: '⌁' },
        { label: 'ADVANCES AWAITING REVIEW', value: pendingAdvances.length, description: t('Driver and employee requests.') , icon: '$' },
        { label: 'ADVANCE AMOUNT TO REVIEW', value: money(pendingAdvanceTotal), description: t('Total pending advance amount.'), icon: '◷' },
      ]
      return <>
        <div className="metric-grid workspace-metrics">
          {accountantMetrics.map((item, index) => <article className="metric-card" key={item.label}>
            <div className="metric-top"><span>{translate(item.label, language)}</span><span className={`metric-icon ${['blue', 'green', 'amber'][index]}`}>{item.icon}</span></div>
            <strong>{item.value}</strong><p>{item.description}</p>
          </article>)}
        </div>
        <div className="workspace-overview-grid">
          <section className="panel-card workspace-section">
            <div className="panel-heading"><div><h2>{t('Schedules awaiting approval')}</h2><p>{t('Approve only after the schedule salary has been set.')}</p></div></div>
            <DataTable columns={[
              { key: 'routeName', label: 'Route' },
              { key: 'driverId', label: 'Driver', render: (row) => {
                const driver = (support.users || []).find((user) => user.id === row.driverId)
                return driver?.fullName || driver?.username || '—'
              } },
              { key: 'scheduledAt', label: 'Scheduled at', render: (row) => dateTime(row.scheduledAt) },
              { key: 'scheduleSalary', label: 'Salary', render: (row) => money(row.scheduleSalary) },
              { key: 'actions', label: 'Actions', render: (row) => <div className="row-actions">
                <button className="small-button" disabled={busy || Number(row.scheduleSalary) === 0} title={Number(row.scheduleSalary) === 0 ? t('Schedule salary must be greater than zero before approval.') : undefined} onClick={() => changeStatus('schedules', row.id, 'APPROVED')}>{t('Approve')}</button>
                <button className="small-button danger-button" disabled={busy} onClick={() => changeStatus('schedules', row.id, 'REJECTED')}>{t('Reject')}</button>
              </div> },
            ]} rows={pendingSchedules.slice(0, 5)} />
            <button className="workspace-button secondary-button" type="button" onClick={() => navigatePage('schedules')}>{t('View schedules')}</button>
          </section>
          <section className="panel-card workspace-section">
            <div className="panel-heading"><div><h2>{t('Payroll advances awaiting review')}</h2><p>{t('Review and decide on submitted advance requests.')}</p></div></div>
            <DataTable columns={[
              { key: 'fullName', label: 'Employee', render: (row) => row.fullName || row.username },
              { key: 'amount', label: 'Amount', render: (row) => money(row.amount) },
              { key: 'submittedAt', label: 'Submitted at', render: (row) => dateTime(row.submittedAt) },
              { key: 'actions', label: 'Actions', render: (row) => <div className="row-actions">
                <button className="small-button" disabled={busy} onClick={() => updateAdvanceStatus(row.id, 'APPROVED')}>{t('Approve')}</button>
                <button className="small-button danger-button" disabled={busy} onClick={() => updateAdvanceStatus(row.id, 'REJECTED')}>{t('Reject')}</button>
              </div> },
            ]} rows={pendingAdvances.slice(0, 5)} />
            <button className="workspace-button secondary-button" type="button" onClick={() => navigatePage('payroll')}>{t('View all advances')}</button>
          </section>
        </div>
      </>
    }

    const metricItems = [
      { label: 'FLEET VEHICLES', value: support.trucks?.length || 0, description: 'Registered trucks', icon: '▰' },
      { label: 'PENDING SCHEDULES', value: pending.pendingSchedules ?? '—', description: 'Awaiting review', icon: '⌁' },
      { label: 'PENDING EXPENSES', value: pending.pendingExpenses ?? '—', description: 'Awaiting review', icon: '↗' },
    ]
    return <>
      <div className="metric-grid workspace-metrics">
        {metricItems.map((item, index) => <article className="metric-card" key={item.label}>
          <div className="metric-top"><span>{translate(item.label, language)}</span><span className={`metric-icon ${['blue', 'green', 'amber'][index]}`}>{item.icon}</span></div>
          <strong>{item.value}</strong><p>{translate(item.description, language)}</p>
        </article>)}
      </div>
      <div className="workspace-overview-grid">
        <section className="panel-card"><div className="panel-heading"><div><h2>{translate('Recent schedules', language)}</h2><p>{translate('Latest planned transport runs', language)}</p></div></div>
          <DataTable columns={[
            { key: 'routeName', label: translate('Route', language) }, { key: 'scheduledAt', label: translate('Date', language), render: (row) => dateTime(row.scheduledAt) },
            { key: 'status', label: translate('Status', language), render: (row) => <StatusPill status={row.status} label={row.statusLabel} /> },
          ]} rows={support.schedules?.slice(0, 5) || []} />
        </section>
        <section className="panel-card"><div className="panel-heading"><div><h2>{translate('Recent expenses', language)}</h2><p>{translate('Latest submitted costs', language)}</p></div></div>
          <DataTable columns={[
            { key: 'type', label: translate('Type', language) }, { key: 'amount', label: translate('Amount', language), render: (row) => money(row.amount) },
            { key: 'status', label: translate('Status', language), render: (row) => <StatusPill status={row.status} label={row.statusLabel} /> },
          ]} rows={support.expenses?.slice(0, 5) || []} />
        </section>
      </div>
      <div className="dashboard-note"><span>✦</span> {translate('Data on this page is loaded directly from the operations API.', language)}</div>
    </>
  }

  function renderInventory() {
    const activeLocations = (support.locations || []).filter((location) => location.status === 'ACTIVE')
    const visibleOrders = records.filter((row) => {
      if (!search) return true
      const searchable = [
        row.goodsName, row.direction, row.originLocationName, row.destinationLocationName,
        row.scheduleStatus,
      ].join(' ').toLowerCase()
      return searchable.includes(search.toLowerCase())
    })

    return <>
      <section className="workspace-card inventory-tools">
        <form className="inventory-search" onSubmit={(event) => { event.preventDefault(); setSearch(searchInput.trim()) }}>
          <input aria-label={t('Search inventory')} placeholder={t('Search goods or transactions')} value={searchInput} onChange={(event) => setSearchInput(event.target.value)} />
          <button className="workspace-button" type="submit">{t('Search')}</button>
          {search && <button className="workspace-button secondary-button" type="button" onClick={() => { setSearch(''); setSearchInput('') }}>{t('Clear')}</button>}
        </form>
        <div className="inventory-actions">
          {can('INVENTORY_EXPORT') && <button className="workspace-button secondary-button" type="button" onClick={() => downloadFile(`/inventory/export?${queryString({ search })}`, 'inventory.xlsx')}>{t('Export Excel')}</button>}
          {canWriteInventory && <button className="workspace-button secondary-button" type="button" onClick={() => navigatePage('inventory-goods')}>{t('Manage goods catalog')}</button>}
        </div>
      </section>
      {can('INVENTORY_WRITE') && <CreateForm
        title="Create transport order"
        fields={[
          { name: 'direction', label: 'Direction', defaultValue: 'INBOUND', options: [
            { value: 'INBOUND', label: 'Inbound' },
            { value: 'OUTBOUND', label: 'Outbound' },
            { value: 'TRANSFER', label: 'Transfer' },
            { value: 'DELIVERY', label: 'Delivery' },
          ] },
          { name: 'goodsId', label: 'Goods', placeholder: 'Select goods', options: (support.goods || []).map((goods) => ({ value: goods.id, label: goods.name })) },
          { name: 'quantity', label: 'Quantity', type: 'number', min: '0.01', step: 'any' },
          { name: 'originLocationId', label: 'Origin', placeholder: 'Select an origin', options: activeLocations.map((location) => ({ value: location.id, label: `${location.locationName} · ${location.locationType}` })) },
          { name: 'destinationLocationId', label: 'Destination', placeholder: 'Select a destination', options: activeLocations.map((location) => ({ value: location.id, label: `${location.locationName} · ${location.locationType}` })) },
        ]}
        values={formValues}
        onFieldChange={setField}
        onSubmit={(event) => {
          event.preventDefault()
          if (!formValues.goodsId || !formValues.originLocationId || !formValues.destinationLocationId) {
            setError(t('Select goods, origin, and destination.'))
            return
          }
          const quantity = Number(formValues.quantity)
          if (!Number.isFinite(quantity) || quantity <= 0) {
            setError(t('Quantity must be greater than zero.'))
            return
          }
          const payload = {
            direction: formValues.direction || 'INBOUND',
            goodsId: formValues.goodsId,
            quantity,
            originLocationId: formValues.originLocationId,
            destinationLocationId: formValues.destinationLocationId,
          }
          mutate(
            () => apiRequest('/transport-orders', token, { method: 'POST', body: JSON.stringify(payload) }),
            'Transport order created.',
          )
        }}
        busy={busy}
        submitLabel="Create transport order"
      />}
      <section className="panel-card workspace-section">
        <div className="panel-heading"><div><h2>{t('Transport orders')}</h2><p>{t('{{count}} record shown', { count: visibleOrders.length })}</p></div></div>
        <DataTable columns={columns} rows={visibleOrders} emptyText={loading ? 'Loading records…' : undefined} />
      </section>
      <section className="panel-card workspace-section">
        <div className="panel-heading"><div><h2>{t('Warehouse stock')}</h2><p>{t('Completed inbound and outbound orders update stock; transfers move stock between warehouses and delivery is excluded.')}</p></div></div>
        <DataTable columns={[
          { key: 'goodsName', label: 'Goods' },
          { key: 'locationName', label: 'Warehouse' },
          { key: 'quantity', label: 'Quantity' },
        ]} rows={support.balances || []} />
      </section>
      <section className="panel-card workspace-section">
        <div className="panel-heading"><div><h2>{t('Inventory transaction history')}</h2><p>{t('Receipts, issues, transfers, loading, unloading, and delivery events.')}</p></div></div>
        <DataTable columns={[
          { key: 'goodsName', label: 'Goods' },
          { key: 'transportOrderId', label: 'Transport order' },
          { key: 'transactionType', label: 'Transaction type', render: (row) => <StatusPill status={row.transactionType} /> },
          { key: 'originLocationName', label: 'Origin' },
          { key: 'destinationLocationName', label: 'Destination' },
          { key: 'createAt', label: 'Recorded at', render: (row) => dateTime(row.createAt) },
        ]} rows={support.events || []} />
      </section>
    </>
  }

  function renderReports() {
    const isPayroll = page === 'payroll'
    const resultRows = Array.isArray(reportData) ? reportData : reportData?.content || reportData?.expenses?.content
    return <>
      <form className="workspace-card report-filters" onSubmit={runReport}>
        {page === 'reports' && <FieldControl field={{ name: 'kind', label: 'Report', options: [
          { value: 'transportation', label: 'All truck transportation expenses' },
          { value: 'truck-expenses', label: 'Expenses for one truck' },
          { value: 'schedules', label: 'Schedules for all trucks' },
          { value: 'truck-schedules', label: 'Schedules for one truck' },
        ] }} value={reportKind} onChange={(_, value) => { setReportKind(value); setReportData(null) }} />}
        {isPayroll && <FieldControl field={{ name: 'userId', label: 'Employee', placeholder: 'Select an employee', options: (support.users || []).map((user) => ({ value: user.id, label: user.fullName || user.username })) }} value={reportFilters.userId} onChange={(_, value) => setReportFilters((current) => ({ ...current, userId: value }))} />}
        {['truck-expenses', 'truck-schedules'].includes(reportKind) && <FieldControl field={{ name: 'truckId', label: 'Truck', placeholder: 'Select a truck', options: (support.trucks || []).map((truck) => ({ value: truck.id, label: truck.licensePlate })) }} value={reportFilters.truckId} onChange={(_, value) => setReportFilters((current) => ({ ...current, truckId: value }))} />}
        {(isPayroll || reportKind === 'schedules' || reportKind === 'truck-schedules') && <>
          <FieldControl field={{ name: 'from', label: 'From', type: 'date' }} value={reportFilters.from} onChange={(_, value) => setReportFilters((current) => ({ ...current, from: value }))} />
          <FieldControl field={{ name: 'to', label: 'To', type: 'date' }} value={reportFilters.to} onChange={(_, value) => setReportFilters((current) => ({ ...current, to: value }))} />
        </>}
        <button className="workspace-button" type="submit" disabled={busy}>{busy ? t('Loading…') : t('Generate report')}</button>
      </form>
      {reportData && <section className="panel-card workspace-section">
        <div className="panel-heading"><div><h2>{t('Report results')}</h2><p>{t('Values returned by the API')}</p></div></div>
        {reportData.netPayroll !== undefined ? <div className="payroll-summary">
          {[['Base salary', reportData.baseSalary], ['Schedule salary', reportData.scheduleSalary], ['Approved expenses', reportData.approvedExpenses], ['Advances', reportData.advances], ['Net payroll', reportData.netPayroll]].map(([label, value]) => <div key={label}><span>{t(label)}</span><strong>{money(value)}</strong></div>)}
          <p>{t('Net payroll = base salary + schedule salary + approved expenses − advances.')}</p>
          </div> : reportData.totalExpenses !== undefined ? <div className="report-summary"><strong>{money(reportData.totalExpenses)}</strong><span>{t('Total transportation expenses')}</span><strong>{reportData.trips ?? '—'}</strong><span>{t('Trips')}</span></div> : reportData.total !== undefined ? <>
            <div className="report-summary"><strong>{money(reportData.total)}</strong><span>{t('Total expenses for {{truck}}', { truck: reportData.licensePlate || t('selected truck') })}</span></div>
            <DataTable columns={[
              { key: 'type', label: 'Expense type' }, { key: 'amount', label: 'Amount', render: (row) => money(row.amount) },
              { key: 'status', label: 'Status', render: (row) => <StatusPill status={row.status} label={row.statusLabel} /> },
            ]} rows={resultRows || []} />
          </> : resultRows ? <DataTable columns={reportKind.includes('expense') ? [
          { key: 'licensePlate', label: 'Truck' }, { key: 'total', label: 'Total expenses', render: (row) => money(row.total) },
          { key: 'route', label: 'Route' }, { key: 'driver', label: 'Driver' }, { key: 'scheduledAt', label: 'Date', render: (row) => dateTime(row.scheduledAt) },
          { key: 'status', label: 'Status', render: (row) => <StatusPill status={row.status} label={row.statusLabel} /> },
        ] : [
          { key: 'route', label: 'Route' }, { key: 'truck', label: 'Truck' }, { key: 'driver', label: 'Driver' },
          { key: 'scheduledAt', label: 'Date', render: (row) => dateTime(row.scheduledAt) },
          { key: 'scheduleSalary', label: 'Salary', render: (row) => money(row.scheduleSalary) },
          { key: 'status', label: 'Status', render: (row) => <StatusPill status={row.status} label={row.statusLabel} /> },
          { key: 'documents', label: 'Documents', render: (row) => row.documents ? String(row.documents).split(/[,\n]/).filter(Boolean).map((file) => {
            const document = file.trim()
            return <button key={document} className="inline-link" onClick={() => downloadFile(documentDownloadPath(document), document.split('/').pop())}>{document.split('/').pop()}</button>
          }) : '—' },
        ]} rows={resultRows} /> : <pre className="report-json">{JSON.stringify(reportData, null, 2)}</pre>}
      </section>}
    </>
  }

  function renderPayrollAdvances() {
    const groupedAdvances = Object.values(records.reduce((groups, advance) => {
      const key = advance.userId
      const current = groups[key] || {
        id: key,
        userName: advance.fullName || advance.username,
        count: 0,
        total: 0,
      }
      current.count += 1
      current.total += Number(advance.amount || 0)
      groups[key] = current
      return groups
    }, {})).sort((first, second) => first.userName.localeCompare(second.userName))
    const advanceColumns = [
      ...(isAccountant ? [{ key: 'userName', label: 'Employee', render: (row) => row.userName }] : []),
      { key: 'amount', label: 'Amount', render: (row) => money(row.amount) },
      { key: 'advanceDate', label: 'Advance date' },
      { key: 'note', label: 'Note' },
      { key: 'submittedAt', label: 'Submitted at', render: (row) => dateTime(row.submittedAt) },
      { key: 'status', label: 'Status', render: (row) => <StatusPill status={row.status} /> },
      { key: 'approvedAt', label: 'Approved at', render: (row) => dateTime(row.approvedAt) },
      ...(isAccountant ? [{
        key: 'actions',
        label: 'Actions',
        render: (row) => row.status === 'PENDING' ? <div className="row-actions">
          <button className="small-button" disabled={busy} onClick={() => updateAdvanceStatus(row.id, 'APPROVED')}>{t('Approve')}</button>
          <button className="small-button danger-button" disabled={busy} onClick={() => updateAdvanceStatus(row.id, 'REJECTED')}>{t('Reject')}</button>
        </div> : '—',
      }] : []),
    ]

    return <>
      {isAccountant && <>
        <form
          className="workspace-card report-filters"
          onSubmit={(event) => {
            event.preventDefault()
            if (advanceFilters.from && advanceFilters.to && advanceFilters.from > advanceFilters.to) {
              setError(t('The start date must be on or before the end date.'))
              return
            }
            setAppliedAdvanceFilters({ ...advanceFilters })
          }}
        >
          <FieldControl
            field={{
              name: 'userId',
              label: 'Employee',
              options: [
                { value: '', label: 'All employees' },
                ...(support.users || []).map((user) => ({
                  value: user.id,
                  label: user.fullName || user.username,
                })),
              ],
            }}
            value={advanceFilters.userId}
            onChange={(_, value) => setAdvanceFilters((current) => ({ ...current, userId: value }))}
          />
          <FieldControl
            field={{ name: 'from', label: 'From', type: 'date', required: false }}
            value={advanceFilters.from}
            onChange={(_, value) => setAdvanceFilters((current) => ({ ...current, from: value }))}
          />
          <FieldControl
            field={{ name: 'to', label: 'To', type: 'date', required: false }}
            value={advanceFilters.to}
            onChange={(_, value) => setAdvanceFilters((current) => ({ ...current, to: value }))}
          />
          <button className="workspace-button" type="submit" disabled={busy}>{t('Filter advances')}</button>
        </form>
        <section className="panel-card workspace-section">
          <div className="panel-heading"><div><h2>{t('Advances by employee')}</h2><p>{t('{{count}} advance(s) in this period', { count: records.length })}</p></div></div>
          <DataTable columns={[
            { key: 'userName', label: 'Employee' },
            { key: 'count', label: 'Advance count' },
            { key: 'total', label: 'Total amount', render: (row) => money(row.total) },
          ]} rows={groupedAdvances} />
        </section>
      </>}
      {isDriver && <PayrollAdvanceForm
        token={token}
        onDone={() => {
          setNotice(t('Payroll advance submitted for approval.'))
          refresh()
        }}
        onError={(message) => setError(t(message))}
      />}
      <section className="panel-card workspace-section">
        <div className="panel-heading"><div><h2>{t('Payroll advances')}</h2><p>{t('{{count}} record shown', { count: records.length })}</p></div></div>
        <DataTable columns={advanceColumns} rows={records} emptyText={loading ? 'Loading records…' : undefined} />
      </section>
    </>
  }

  function renderSettings() {
    const profile = profileValues || {
      fullName: support.profile?.fullName || '',
      email: support.profile?.email || '',
    }
    return (
      <section className="workspace-card settings-card">
        <div className="panel-heading">
          <div>
            <h2>{translate('Settings', language)}</h2>
            <p>{translate('Manage your language and appearance preferences.', language)}</p>
          </div>
        </div>
        <div className="settings-options">
          <section className="settings-account">
            <h3>{translate('Account details', language)}</h3>
            <p>{translate('View and update the name and Gmail address on your account.', language)}</p>
            <form className="workspace-form" onSubmit={saveProfile}>
              <FieldControl
                field={{ name: 'fullName', label: 'Full name' }}
                value={profile.fullName}
                onChange={(_, value) => setProfileValues((current) => ({ ...(current || profile), fullName: value }))}
              />
              <FieldControl
                field={{ name: 'email', label: 'Gmail', type: 'email', required: false }}
                value={profile.email}
                onChange={(_, value) => setProfileValues((current) => ({ ...(current || profile), email: value }))}
              />
              <div className="workspace-form-actions">
                <button className="workspace-button" type="submit" disabled={busy || loading}>
                  {busy ? translate('Saving…', language) : translate('Save account details', language)}
                </button>
              </div>
            </form>
            {isDriver && <div className="settings-driver-availability">
              <div>
                <span>{translate('Status', language)}:</span>
                <strong className={support.profile?.online ? '' : 'offline'}>
                  {translate(support.profile?.online ? 'On' : 'Off', language)}
                </strong>
              </div>
              <button
                className={`availability-toggle ${support.profile?.online ? 'online' : ''}`}
                type="button"
                aria-label={translate(support.profile?.online ? 'Switch status Off' : 'Switch status On', language)}
                aria-pressed={Boolean(support.profile?.online)}
                disabled={busy || loading || !support.profile}
                onClick={changeDriverAvailability}
              >
                {translate(support.profile?.online ? 'Switch to Off' : 'Switch to On', language)}
              </button>
            </div>}
          </section>
        </div>
        <div className="settings-options">
          <label className="workspace-field settings-language" htmlFor="workspace-language">
            <span>{translate('Language', language)}</span>
            <select
              id="workspace-language"
              value={language}
              disabled={languageSaving}
              onChange={(event) => handleLanguageChange(event.target.value)}
            >
              <option value="en">{translate('English', language)}</option>
              <option value="vi">{translate('Vietnamese', language)}</option>
            </select>
            <small>{translate('Choose the language used in the workspace.', language)}</small>
          </label>
          <div className="settings-theme">
            <span className="settings-label">{translate('Appearance', language)}</span>
            <p>{translate('Choose how the workspace looks on this device.', language)}</p>
            <div className="settings-theme-options" role="group" aria-label={translate('Appearance', language)}>
              {['light', 'dark'].map((option) => (
                <button
                  type="button"
                  key={option}
                  className={`settings-theme-choice ${theme === option ? 'selected' : ''}`}
                  aria-pressed={theme === option}
                  disabled={themeSaving}
                  onClick={() => handleThemeChange(option)}
                >
                  <span className={`settings-theme-preview ${option}`} aria-hidden="true" />
                  {translate(option === 'light' ? 'Light' : 'Dark', language)}
                </button>
              ))}
            </div>
          </div>
        </div>
        <div className="settings-options notification-settings">
          <label className="notification-setting" htmlFor="notification-popup-enabled">
            <span>
              <strong>{translate('Notification pop-ups', language)}</strong>
              <small>{translate('Show a pop-up when a new task arrives.', language)}</small>
            </span>
            <input
              id="notification-popup-enabled"
              type="checkbox"
              checked={notificationPopupEnabled}
              disabled={notificationPopupSaving}
              onChange={(event) => handleNotificationPopupChange(event.target.checked)}
            />
          </label>
        </div>
        <p className="settings-hint">{translate('Preferences are saved automatically and restored the next time you visit.', language)}</p>
      </section>
    )
  }

  function renderMain() {
    const currentDriverTruck = (support.trucks || []).find((truck) => truck.driverId)
    const currentDriverSchedule = (support.schedules || []).find((schedule) => schedule.startAt && !schedule.endAt)
    if (page === 'settings') return renderSettings()
    if (page === 'overview') return renderOverview()
    if (page === 'inventory') return renderInventory()
    if (page === 'payroll' && (isAccountant || isDriver)) return renderPayrollAdvances()
    if (page === 'reports' || page === 'payroll') return renderReports()
    return <>
      {showCreate && fields.length > 0 && <CreateForm
        title={`${editing ? 'Edit' : 'Add'} ${({ trucks: 'truck', routes: 'route', locations: 'location', users: 'user', 'expense-types': 'expense type', 'inventory-goods': 'goods', expenses: 'expense', schedules: 'schedule' })[page]}`}
        fields={fields}
        values={formValues}
        onFieldChange={setField}
        onSubmit={submitRecord}
        busy={busy}
        submitLabel={editing ? 'Save changes' : 'Create'}
        onCancel={editing ? () => { setEditing(null); setFormValues({}) } : undefined}
      >
        {page === 'expenses' && isDriver && <>
          <FieldControl
            field={{ name: 'currentTruck', label: 'Truck (Current own)', disabled: true, required: false }}
            value={currentDriverTruck?.licensePlate || t('No truck is assigned to your account.')}
            onChange={() => {}}
          />
          <FieldControl
            field={{ name: 'currentSchedule', label: 'Schedule (Current happening)', disabled: true, required: false }}
            value={currentDriverSchedule
              ? `${currentDriverSchedule.routeName || t('Schedule')} · ${dateTime(currentDriverSchedule.startAt)}`
              : t('No schedules are happening now.')}
            onChange={() => {}}
          />
        </>}
        {page === 'routes' && <p className="workspace-note">{t('Route name')}: {
          `${support.locations?.find((location) => location.id === formValues.originLocationId)?.province || '—'} - ${support.locations?.find((location) => location.id === formValues.destinationLocationId)?.province || '—'}`
        }</p>}
      </CreateForm>}
      <section className="panel-card workspace-section">
        <div className="panel-heading"><div><h2>{pageName}</h2><p>{t('{{count}} record shown', { count: records.length })}</p></div></div>
        <DataTable columns={columns} rows={records} emptyText={loading ? 'Loading records…' : undefined} />
      </section>
    </>
  }

  async function handleLogout() {
    setBusy(true)
    setError('')
    try {
      await apiRequest('/auth/logout', token, { method: 'POST' })
      onLogout()
    } catch (logoutError) {
      setError(t(logoutError instanceof Error ? logoutError.message : 'Unable to sign out.'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <main className="dashboard" data-theme={theme}>
      <aside className="sidebar">
        <Brand />
        <div className="side-section-label">{translate('WORKSPACE', language)}</div>
        <nav aria-label={translate('Workspace', language)}>
          {roleNavigation.map(([key, label, icon]) => <button
            type="button"
            key={key}
            className={`side-link ${page === key ? 'current' : ''}`}
            onClick={() => navigatePage(key)}
          ><span>{icon}</span>{label}</button>)}
          <button
            type="button"
            className={`side-link notification-link ${notificationsOpen ? 'current' : ''}`}
            aria-label={translate('Notifications', language)}
            aria-expanded={notificationsOpen}
            onClick={() => {
              setNotificationsOpen((open) => !open)
              setNotificationsUnread(false)
              setNotificationToast(null)
            }}
          >
            <span className="notification-icon" aria-hidden="true">
              <svg viewBox="0 0 24 24" fill="none">
                <path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9ZM10 21h4" />
              </svg>
            </span>{translate('Notifications', language)}
            {notificationsUnread && <span className="notification-dot" aria-label={translate('Unread notifications', language)} />}
          </button>
        </nav>
        <div className="sidebar-bottom">
          <div className="sidebar-help"><span>?</span><div><b>{t('Haulwise workspace')}</b><small>{t('Fleet operations')}</small></div></div>
          <div className="sidebar-user"><span className="user-avatar">{username.slice(0, 2).toUpperCase()}</span><div><b>{username}</b><small>{t(role)}</small></div></div>
        </div>
      </aside>
      {notificationsOpen && <section className="notification-panel" aria-label={translate('Notifications', language)}>
        <div className="notification-panel-header">
          <div>
            <h2>{translate('Notifications', language)}</h2>
            <p>{t('{{count}} task(s) need your attention.', { count: notifications.length })}</p>
          </div>
          <button
            type="button"
            className="notification-close"
            aria-label={translate('Close notifications', language)}
            onClick={() => setNotificationsOpen(false)}
          >×</button>
        </div>
        {notifications.length ? (
          <ul className="notification-list">
            {notifications.map((item) => (
              <li key={item.id}>
                <button
                  type="button"
                  className="notification-item"
                  onClick={() => {
                    setNotificationsOpen(false)
                    navigatePage(item.page)
                  }}
                >
                  <strong>{translate(item.kind === 'newSchedule'
                    ? 'New schedule assigned'
                    : item.kind === 'scheduleApproval'
                      ? 'Schedule awaiting approval'
                      : item.kind === 'expenseApproval'
                        ? 'Expense awaiting approval'
                        : 'Expense draft needs submission', language)}</strong>
                  <span>{item.kind.includes('Schedule') || item.kind === 'scheduleApproval'
                    ? `${item.routeName || t('Schedule')} · ${dateTime(item.scheduledAt)}`
                    : `${item.type || t('Expense')} · ${money(item.amount)}${item.description ? ` · ${item.description}` : ''}`}</span>
                </button>
              </li>
            ))}
          </ul>
        ) : <p className="notification-empty">{translate('You are all caught up.', language)}</p>}
      </section>}
      {notificationToast && !notificationsOpen && <div className="notification-toast" role="status">
        <span className="notification-toast-icon" aria-hidden="true">●</span>
        <button
          type="button"
          className="notification-toast-message"
          onClick={() => {
            setNotificationToast(null)
            navigatePage(notificationToast.page)
          }}
        >
          <strong>{translate(notificationToast.kind === 'newSchedule'
            ? 'New schedule assigned'
            : notificationToast.kind === 'scheduleApproval'
              ? 'Schedule awaiting approval'
              : notificationToast.kind === 'expenseApproval'
                ? 'Expense awaiting approval'
                : 'Expense draft needs submission', language)}</strong>
          <span>{translate('Open to review this task.', language)}</span>
        </button>
        <button
          type="button"
          className="notification-toast-close"
          aria-label={translate('Dismiss notification', language)}
          onClick={() => setNotificationToast(null)}
        >×</button>
      </div>}
      <section className="dashboard-main">
        <header className="dashboard-header">
          <div className="breadcrumb">{translate('Workspace', language)} <span>/</span> {pageName}</div>
          <div className="header-actions">
            <span className="today-label">{todayLabel}</span>
            <button className="logout-button" type="button" onClick={handleLogout} disabled={busy}>{translate('Log out', language)} <span aria-hidden="true">↗</span></button>
          </div>
        </header>
        <div className="dashboard-content workspace-content">
          <div className="welcome-row">
            <div><span className="auth-kicker">{t(role)} {translate('WORKSPACE', language)}</span><h1>{pageName}</h1><p>{pageDescription}</p></div>
            <button className="date-button" type="button" onClick={refresh} disabled={loading}><span>↻</span> {loading ? translate('Refreshing…', language) : translate('Refresh data', language)}</button>
          </div>
          {error && <p className="dashboard-error" role="alert">{error}</p>}
          {notice && <p className="form-notice workspace-notice" role="status">{notice}</p>}
          {loading && page !== 'overview' && <p className="workspace-loading" role="status">{translate('Loading workspace data…', language)}</p>}
          {renderMain()}
        </div>
      </section>
    </main>
  )
}

function CreateForm({ title, fields, values, onFieldChange, onSubmit, busy, submitLabel, submitDisabled = false, onCancel, children }) {
  const { t } = useTranslation()
  return (
    <section className="workspace-card create-card">
      <div className="panel-heading"><div><h2>{t(title)}</h2><p>{t('Fields marked as required must be completed.')}</p></div></div>
      <form className="workspace-form" onSubmit={onSubmit}>
        {fields.map((field) => <FieldControl key={field.name} field={field} value={values[field.name]} onChange={onFieldChange} />)}
        {children}
        <div className="workspace-form-actions">
          <button className="workspace-button" type="submit" disabled={busy || submitDisabled}>{busy ? t('Saving…') : t(submitLabel)}</button>
          {onCancel && <button className="workspace-button secondary-button" type="button" onClick={onCancel}>{t('Cancel')}</button>}
        </div>
      </form>
    </section>
  )
}

function PayrollAdvanceForm({ token, onDone, onError }) {
  const { t } = useTranslation()
  const [values, setValues] = useState({ amount: '', note: '' })
  const [busy, setBusy] = useState(false)
  return <CreateForm
    title={t('Record a payroll advance')}
    fields={[
      { name: 'amount', label: 'Amount', type: 'number', min: '0.01', step: '0.01' },
      { name: 'note', label: 'Note', required: false },
    ]}
    values={values}
    onFieldChange={(name, value) => setValues((current) => ({ ...current, [name]: value }))}
    busy={busy}
    submitLabel="Submit advance"
    onSubmit={async (event) => {
      event.preventDefault()
      setBusy(true)
      onError('')
      try {
        await apiRequest('/payroll/advances', token, {
          method: 'POST',
          body: JSON.stringify({ ...values, amount: Number(values.amount) }),
        })
        setValues({ amount: '', note: '' })
        onDone()
      } catch (error) {
        onError(error instanceof Error ? error.message : 'Unable to record the advance.')
      } finally {
        setBusy(false)
      }
    }}
  />
}

export default Workspace
