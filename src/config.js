const configuredApiBaseUrl = import.meta.env.VITE_API_BASE_URL?.trim()

if (!configuredApiBaseUrl) {
  throw new Error('VITE_API_BASE_URL must be set to the backend API base URL.')
}

export const API_BASE = configuredApiBaseUrl.replace(/\/+$/, '')
