import { useCallback, useEffect, useLayoutEffect, useRef, useState } from 'react'
import './App.css'
import Workspace from './Workspace.jsx'
import i18n from './i18n.js'
import { useTranslation } from 'react-i18next'

const API_BASE = 'http://localhost:8080/api'
const AUTH_API = `${API_BASE}/auth`
const USER_ROLES = ['ADMIN', 'ACCOUNTANT', 'MANAGER', 'DRIVER']
const TOKEN_STORAGE_KEY = 'haulwise.accessToken'
const USERNAME_STORAGE_KEY = 'haulwise.username'
const ROLE_STORAGE_KEY = 'haulwise.role'
let googleIdentityServicesPromise

function loadGoogleIdentityServices() {
  if (window.google?.accounts?.id) return Promise.resolve(window.google)
  if (!googleIdentityServicesPromise) {
    googleIdentityServicesPromise = new Promise((resolve, reject) => {
      const script = document.createElement('script')
      script.src = 'https://accounts.google.com/gsi/client'
      script.async = true
      script.onload = () => resolve(window.google)
      script.onerror = () => {
        googleIdentityServicesPromise = null
        reject(new Error('Google Sign-In failed to load.'))
      }
      document.head.appendChild(script)
    })
  }
  return googleIdentityServicesPromise
}

function Brand({ compact = false }) {
  return (
    <div className="inline-flex items-center gap-2.5">
      <span
        className="grid h-[38px] w-[38px] place-items-center rounded-[11px] bg-[#d4e5c8] text-[#182820]"
        aria-hidden="true"
      >
        <svg
          className="h-[29px] w-[29px] stroke-current stroke-[1.7] [stroke-linecap:round] [stroke-linejoin:round]"
          viewBox="0 0 34 34"
          fill="none"
        >
          <path d="M4 8.5h17v13H4zM21 13h5.5l4 4v4.5H21z" />
          <path d="M8.5 25.5a3 3 0 1 0 0-6 3 3 0 0 0 0 6ZM25 25.5a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z" />
          <path d="M8 12h8M8 16h5" />
        </svg>
      </span>
      {!compact && (
        <span className="font-[family-name:var(--display)] text-[23px] font-[650] tracking-[-1.1px] text-[#fbfcf8]">
          haul<span className="font-[450] text-[#c4d5b9]">wise</span>
        </span>
      )}
    </div>
  )
}

function Field({ label, type = 'text', value, onChange, placeholder, autoComplete, minLength }) {
  const { t } = useTranslation()
  return (
    <label className="flex flex-col gap-[7px]">
      <span className="text-[9px] font-bold tracking-[0.11em] text-[#596258]">{t(label)}</span>
      <input
        className="h-[42px] w-full rounded-[6px] border border-[#e1e4dd] bg-white px-3 text-[11px] text-[#283129] outline-none transition-[border-color,box-shadow] placeholder:text-[#abb0a8] focus:border-[#8aa17e] focus:ring-[3px] focus:ring-[#709163]/[0.12]"
        type={type}
        value={value}
        onChange={onChange}
        placeholder={t(placeholder)}
        autoComplete={autoComplete}
        minLength={minLength}
        required
      />
    </label>
  )
}

function AuthScreen({ onLogin, initialError }) {
  const { t } = useTranslation()
  const googleButtonRef = useRef(null)
  const onLoginRef = useRef(onLogin)
  const [authMode, setAuthMode] = useState('login')
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [otp, setOtp] = useState('')
  const [otpRequested, setOtpRequested] = useState(false)
  const [pending, setPending] = useState(false)
  const [error, setError] = useState(initialError)
  const [notice, setNotice] = useState('')
  const googleClientId = import.meta.env.VITE_GOOGLE_CLIENT_ID

  useEffect(() => {
    onLoginRef.current = onLogin
  }, [onLogin])

  useEffect(() => {
    if (authMode !== 'login' || !googleClientId) return undefined

    let active = true
    const googleButton = googleButtonRef.current
    loadGoogleIdentityServices()
      .then((google) => {
        if (!active || !googleButton) return
        google.accounts.id.initialize({
          client_id: googleClientId,
          callback: async ({ credential }) => {
            if (!active) return
            if (!credential) {
              setError(t('Google did not return a sign-in credential. Please try again.'))
              return
            }

            setError('')
            setPending(true)
            try {
              const response = await fetch(`${AUTH_API}/google`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                credentials: 'include',
                body: JSON.stringify({ credential }),
              })
              const responseBody = await response.json().catch(() => null)

              if (!response.ok) {
                throw new Error(t(
                  responseBody?.message ||
                    responseBody?.error ||
                    'Request failed ({{status}}). Please try again.',
                  { status: response.status },
                ))
              }
              if (!USER_ROLES.includes(responseBody?.role)) {
                throw new Error(t('Login succeeded, but the server did not return a valid user role.'))
              }
              onLoginRef.current(
                responseBody.username,
                responseBody.role,
                responseBody.permissions,
              )
            } catch (requestError) {
              setError(
                requestError instanceof Error
                  ? requestError.message
                  : t('Unable to connect. Check that the server is running and try again.'),
              )
            } finally {
              if (active) setPending(false)
            }
          },
        })
        google.accounts.id.renderButton(googleButton, {
          theme: 'outline',
          size: 'large',
          text: 'continue_with',
          shape: 'rectangular',
          width: 320,
        })
      })
      .catch(() => {
        if (active) setError(t('Unable to load Google sign-in. Please refresh and try again.'))
      })

    return () => {
      active = false
      googleButton?.replaceChildren()
    }
  }, [authMode, googleClientId, t])

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    setPending(true)

    try {
      const response = await fetch(`${AUTH_API}/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        credentials: 'include',
        body: JSON.stringify({ username, password }),
      })
      const responseBody = await response.json().catch(() => null)

      if (!response.ok) {
        throw new Error(t(
          responseBody?.message ||
            responseBody?.error ||
            'Request failed ({{status}}). Please try again.',
          { status: response.status },
        ))
      }

      if (!USER_ROLES.includes(responseBody?.role)) {
        throw new Error(t('Login succeeded, but the server did not return a valid user role.'))
      }

      onLogin(responseBody.username || username, responseBody.role, responseBody.permissions)
    } catch (requestError) {
      setError(
        requestError instanceof Error
          ? requestError.message
          : t('Unable to connect. Check that the server is running and try again.'),
      )
    } finally {
      setPending(false)
    }
  }

  async function handleRegistrationSubmit(event) {
    event.preventDefault()
    setError('')
    setNotice('')
    setPending(true)

    try {
      const requestOtp = !otpRequested
      const response = await fetch(
        `${AUTH_API}/register${requestOtp ? '/request-otp' : ''}`,
        {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          credentials: 'include',
          body: JSON.stringify(requestOtp
            ? { email }
            : { username, password, fullName, email, otp }),
        },
      )
      const responseBody = await response.json().catch(() => null)

      if (!response.ok) {
        throw new Error(t(
          responseBody?.message ||
            responseBody?.error ||
            'Request failed ({{status}}). Please try again.',
          { status: response.status },
        ))
      }

      if (requestOtp) {
        setOtpRequested(true)
        setNotice(t(
          'A verification code was sent to your email address. It expires in {{minutes}} minutes.',
          { minutes: responseBody?.expiresInMinutes ?? 10 },
        ))
        return
      }
      if (!USER_ROLES.includes(responseBody?.role)) {
        throw new Error(t('Registration succeeded, but the server did not return a valid user role.'))
      }
      onLogin(responseBody.username || username, responseBody.role, responseBody.permissions)
    } catch (requestError) {
      setError(
        requestError instanceof Error
          ? requestError.message
          : t('Unable to connect. Check that the server is running and try again.'),
      )
    } finally {
      setPending(false)
    }
  }

  function changeAuthMode(mode) {
    setAuthMode(mode)
    setError('')
    setNotice('')
    setOtpRequested(false)
    setOtp('')
  }

  return (
    <main className="grid min-h-screen grid-cols-1 bg-[#fbfbfa] md:grid-cols-[minmax(0,0.8fr)_minmax(0,1.2fr)] xl:grid-cols-[minmax(430px,0.92fr)_minmax(520px,1.08fr)]">
      <section className="relative hidden min-h-screen flex-col overflow-hidden bg-[radial-gradient(ellipse_at_82%_52%,rgba(39,81,65,0.47),transparent_40%),linear-gradient(145deg,#15251f_0%,#172a23_52%,#12221d_100%)] px-[34px] py-[34px] pb-[26px] text-[#f6f7f3] md:flex lg:px-[clamp(38px,6.2vw,96px)]">
        <div className="pointer-events-none absolute -right-[22%] bottom-[6%] h-[390px] w-[680px] rotate-[-25deg] rounded-[50%] border border-[#d4e1cc]/[0.07]" />
        <div className="pointer-events-none absolute -right-[8%] bottom-[10%] h-[235px] w-[510px] rotate-[-25deg] rounded-[50%] border border-[#d4e1cc]/[0.07]" />
        <div className="relative z-10 flex items-center justify-between">
          <Brand />
          <span className="inline-flex items-center gap-2 text-[11px] font-medium tracking-[0.02em] text-[#c2ccc4] max-lg:hidden">
            <i className="h-[7px] w-[7px] rounded-full bg-[#94c68b]" /> {t('Fleet operations, simplified')}
          </span>
        </div>

        <div className="relative z-10 my-auto w-full max-w-[520px] py-[58px]">
          <div className="flex items-center gap-[9px] text-[10px] font-bold tracking-[0.16em] text-[#b5c9a6]">
            <span className="h-px w-[18px] bg-[#b5c9a6]" /> {t('THE ROAD AHEAD, ORGANIZED')}
          </div>
          <h1 className="mb-[15px] mt-[22px] font-[family-name:var(--display)] text-[clamp(42px,5vw,61px)] font-medium leading-[1.04] tracking-[-0.055em] text-[#f5f5ef]">
            {t('Move your business')}<br />{t('forward.')}
          </h1>
          <p className="m-0 max-w-[400px] text-[14px] leading-[1.75] text-[#a9b6ac]">
            {t('One clear view of your fleet, your people, and every delivery in between.')}
          </p>
          <div
            className="mt-[45px] max-w-96 rounded-xl border border-[#d5e6cf]/[0.12] bg-[#f5faf1]/[0.055] px-[21px] pb-4 pt-[19px] shadow-[0_14px_40px_rgba(2,12,7,0.13)] backdrop-blur-lg"
            aria-label={t('Illustration of a truck on its route')}
          >
            <div className="flex items-center justify-between">
              <span className="text-[9px] font-bold tracking-[0.11em] text-[#a9b9aa]">{t("TODAY'S ROUTE")}</span>
              <span className="inline-flex items-center gap-2 text-[9px] font-bold text-[#bfe0b5]">
                <i className="h-[7px] w-[7px] rounded-full bg-[#94c68b]" /> {t('LIVE')}
              </span>
            </div>
            <div className="my-[23px] flex items-center">
              <span className="relative z-[1] h-2 w-2 shrink-0 rounded-full border-2 border-[#d6e5ca] bg-[#1a2b23]" />
              <span className="h-px flex-1 bg-[repeating-linear-gradient(90deg,rgba(204,220,192,0.44)_0_4px,transparent_4px_8px)]" />
              <span className="mx-1.5 grid h-[30px] w-9 place-items-center rounded-[7px] border border-[#cee2c0]/[0.15] bg-[#dae8cf]/10">
                <svg className="w-[27px] stroke-[#d5e6ca] stroke-[1.5]" viewBox="0 0 40 28" fill="none" aria-hidden="true">
                  <path d="M3 4h21v16H3zM24 10h7l6 6v4H24z" />
                  <circle cx="10" cy="22" r="3" />
                  <circle cx="31" cy="22" r="3" />
                </svg>
              </span>
              <span className="h-px flex-1 bg-[repeating-linear-gradient(90deg,rgba(204,220,192,0.44)_0_4px,transparent_4px_8px)]" />
              <span className="relative z-[1] h-2 w-2 shrink-0 rounded-full border-2 border-[#a6d397] bg-[#a6d397] shadow-[0_0_0_4px_rgba(166,211,151,0.13)]" />
            </div>
            <div className="mb-4 flex justify-between text-[10px] text-[#bbc7bb]">
              <span>Portland, OR</span><span>Seattle, WA</span>
            </div>
            <div className="flex justify-between border-t border-[#d5e6cf]/10 pt-3 text-[9px] text-[#849388]">
              <span><b className="font-semibold text-[#d9e3d6]">142 mi</b> {t('remaining')}</span>
              <span>{t('ETA')} <b className="font-semibold text-[#d9e3d6]">2:45 PM</b></span>
            </div>
          </div>
          <div className="mt-[29px] flex items-center gap-3 text-[10px] text-[#a4b1a6]">
            <span className="flex pl-[3px]">
              <i className="-ml-[3px] grid h-[23px] w-[23px] place-items-center rounded-full border border-[#1b2d25] bg-[#d1d8c2] text-[7px] not-italic font-bold text-[#233329]">JM</i>
              <i className="-ml-[3px] grid h-[23px] w-[23px] place-items-center rounded-full border border-[#1b2d25] bg-[#bac8b3] text-[7px] not-italic font-bold text-[#354138]">AL</i>
              <i className="-ml-[3px] grid h-[23px] w-[23px] place-items-center rounded-full border border-[#1b2d25] bg-[#405549] text-[7px] not-italic font-bold text-[#e1e9dc]">+</i>
            </span>
            <span>{t('Trusted by teams that keep things moving.')}</span>
          </div>
        </div>

        <div className="relative z-10 flex items-center justify-between text-[9px] text-[#839188]">
          <span>© 2025 Haulwise Systems</span><span>{t('Built for the long haul.')}</span>
        </div>
      </section>

      <section className="flex min-h-screen flex-col items-center justify-center bg-[#fbfbfa] px-[7vw] pb-6 pt-[42px] max-md:px-6 max-md:py-6 max-[520px]:px-[22px] max-[520px]:pb-5">
        <div className="mb-[38px] hidden w-full max-w-[404px] max-md:block max-md:mb-[38px] max-[520px]:mb-[30px]">
          <div className="inline-flex items-center gap-2.5">
            <span className="grid h-[38px] w-[38px] place-items-center rounded-[11px] bg-[#263c2d] text-[#e6eee1]" aria-hidden="true">
              <svg className="h-[29px] w-[29px]" viewBox="0 0 34 34" fill="none">
                <path d="M4 8.5h17v13H4zM21 13h5.5l4 4v4.5H21z" />
                <path d="M8.5 25.5a3 3 0 1 0 0-6 3 3 0 0 0 0 6ZM25 25.5a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z" />
                <path d="M8 12h8M8 16h5" />
              </svg>
            </span>
            <span className="font-[family-name:var(--display)] text-[23px] font-[650] tracking-[-1.1px] text-[#26342a]">
              haul<span className="font-[450] text-[#71826f]">wise</span>
            </span>
          </div>
        </div>
        <div className="m-auto w-full max-w-[404px] max-md:mt-0">
          <div className="mb-7">
            <span className="text-[10px] font-bold tracking-[0.16em] text-[#829b83]">{t(authMode === 'login' ? 'WELCOME BACK' : 'DRIVER REGISTRATION')}</span>
            <h2 className="mb-[7px] mt-[10px] font-[family-name:var(--display)] text-[27px] font-[570] tracking-[-0.045em] text-[#202820] max-[520px]:text-2xl">
              {t(authMode === 'login' ? 'Sign in to your account' : 'Create a driver account')}
            </h2>
            <p className="m-0 text-xs text-[#878b82]">
              {t(authMode === 'login'
                ? 'Enter your details to access your fleet workspace.'
                : 'Register as a driver. We will email you a one-time verification code.')}
            </p>
          </div>

          <form className="mt-[22px] flex flex-col gap-4" onSubmit={authMode === 'login' ? handleSubmit : handleRegistrationSubmit}>
            {authMode === 'register' && <>
              <Field
                label="FULL NAME"
                value={fullName}
                onChange={(event) => setFullName(event.target.value)}
                placeholder="Enter your full name"
                autoComplete="name"
              />
              <Field
                label="GMAIL"
                type="email"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                placeholder="Enter your Gmail address"
                autoComplete="email"
              />
            </>}
            <Field
              label="USERNAME"
              value={username}
              onChange={(event) => setUsername(event.target.value)}
              placeholder="Enter your username"
              autoComplete="username"
            />
            <Field
              label="PASSWORD"
              type="password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              placeholder="Enter your password"
              autoComplete={authMode === 'login' ? 'current-password' : 'new-password'}
              minLength={authMode === 'register' ? 8 : undefined}
            />
            {authMode === 'register' && otpRequested && <Field
              label="EMAIL VERIFICATION CODE"
              value={otp}
              onChange={(event) => setOtp(event.target.value)}
              placeholder="Enter the 6-digit code"
              autoComplete="one-time-code"
            />}
            {notice && <p className="form-notice" role="status">{notice}</p>}
            {error && (
              <p
                className="-mt-[3px] rounded-[5px] border border-[#f0d4d0] bg-[#fff8f6] px-[11px] py-[9px] text-[10px] leading-[1.5] text-[#9c4035]"
                role="alert"
              >
                {error}
              </p>
            )}
            <button
              className="mt-[3px] flex h-11 items-center justify-center gap-2.5 rounded-[6px] bg-[#24382b] text-[11px] font-semibold text-[#f8faf6] transition-[background,transform] enabled:hover:-translate-y-px enabled:hover:bg-[#314b38] disabled:cursor-wait disabled:opacity-[0.65]"
              type="submit"
              disabled={pending}
            >
              {pending
                ? t('Please wait…')
                : t(authMode === 'login'
                  ? 'Sign in'
                  : otpRequested ? 'Verify and create account' : 'Send verification code')}
              {!pending && <span className="text-[15px] font-normal" aria-hidden="true">→</span>}
            </button>
          </form>

          {authMode === 'login' && googleClientId && (
            <>
              <div className="my-[18px] flex items-center gap-3 text-[10px] text-[#9a9e96]">
                <span className="h-px flex-1 bg-[#e6e8e2]" />
                <span>{t('or continue with')}</span>
                <span className="h-px flex-1 bg-[#e6e8e2]" />
              </div>
              <div className="flex justify-center" ref={googleButtonRef} />
            </>
          )}

          <p className="mb-0 mt-[18px] text-center text-[11px] text-[#878b82]">
            {authMode === 'login' ? t("Don't have an account?") : t('Already have an account?')}{' '}
            <button
              className="border-0 bg-transparent p-0 font-semibold text-[#50684f] hover:underline"
              type="button"
              onClick={() => changeAuthMode(authMode === 'login' ? 'register' : 'login')}
            >
              {t(authMode === 'login' ? 'Register as a driver' : 'Sign in')}
            </button>
          </p>

          <p className="mb-0 mt-[19px] text-center text-[9px] leading-[1.7] text-[#9a9e96]">
            {t('By continuing, you agree to our')} <a className="text-[#50684f] no-underline hover:underline" href="#terms">{t('Terms of Service')}</a> {t('and')}{' '}
            <a className="text-[#50684f] no-underline hover:underline" href="#privacy">{t('Privacy Policy')}</a>.
          </p>
        </div>
        <div className="mt-0 flex w-full max-w-[600px] items-center justify-between text-[9px] text-[#92978e] max-md:mt-[34px] max-[520px]:gap-2.5 max-[520px]:text-[8px]">
          <span>{t('Need a hand?')} <a className="font-semibold text-[#50684f] no-underline hover:underline" href="mailto:support@haulwise.example">{t('Contact support')}</a></span>
          <span className="flex items-center gap-1.5"><i className="h-[6px] w-[6px] rounded-full bg-[#94c68b]" /> {t('Secure connection')}</span>
        </div>
      </section>
    </main>
  )
}

function App() {
  const [session, setSession] = useState(null)
  const [checkingSession, setCheckingSession] = useState(true)
  const [authError, setAuthError] = useState('')
  const [theme, setTheme] = useState('light')

  useLayoutEffect(() => {
    document.documentElement.dataset.theme = theme
  }, [theme])

  useEffect(() => {
    const updateDocumentLanguage = (language) => {
      document.documentElement.lang = language
    }
    updateDocumentLanguage(i18n.resolvedLanguage || i18n.language)
    i18n.on('languageChanged', updateDocumentLanguage)
    return () => i18n.off('languageChanged', updateDocumentLanguage)
  }, [])

  useEffect(() => {
    localStorage.removeItem(TOKEN_STORAGE_KEY)
    localStorage.removeItem(USERNAME_STORAGE_KEY)
    localStorage.removeItem(ROLE_STORAGE_KEY)
    sessionStorage.removeItem(TOKEN_STORAGE_KEY)
    sessionStorage.removeItem(USERNAME_STORAGE_KEY)
    sessionStorage.removeItem(ROLE_STORAGE_KEY)

    let active = true
    async function restoreSession() {
      try {
        const response = await fetch(`${AUTH_API}/session`, { credentials: 'include' })
        if (response.status === 401 || response.status === 204) return
        if (!response.ok) {
          throw new Error(`Session check failed (${response.status}).`)
        }

        const responseBody = await response.json()
        if (!responseBody?.username || !USER_ROLES.includes(responseBody?.role)) {
          throw new Error('The server returned an invalid session.')
        }
        if (active) {
          setSession({
            username: responseBody.username,
            role: responseBody.role,
            permissions: Array.isArray(responseBody.permissions) ? responseBody.permissions : [],
          })
        }
      } catch (sessionError) {
        if (active) {
          setAuthError(
            sessionError instanceof Error
              ? `Unable to restore session: ${sessionError.message}`
              : 'Unable to restore session. Please try again.',
          )
        }
      } finally {
        if (active) setCheckingSession(false)
      }
    }

    restoreSession()
    return () => {
      active = false
    }
  }, [])

  function handleLogin(username, role, permissions) {
    setAuthError('')
    setSession({ username, role, permissions: Array.isArray(permissions) ? permissions : [] })
  }

  function handleLogout() {
    setSession(null)
    setTheme('light')
  }

  const handleThemeChange = useCallback((nextTheme) => {
    setTheme(nextTheme)
  }, [])

  if (checkingSession) {
    return <main className="grid min-h-screen place-items-center bg-[#fbfbfa] text-sm text-[#596258]" role="status">{i18n.t('Restoring session…')}</main>
  }

  if (session) {
    return (
      <Workspace
        {...session}
        theme={theme}
        onThemeChange={handleThemeChange}
        onLogout={handleLogout}
      />
    )
  }

  return <AuthScreen onLogin={handleLogin} initialError={authError} />
}

export default App
