export const BASE = import.meta.env.VITE_API_URL || 'http://localhost:8080'
export const getToken = () => localStorage.getItem('token')
export const getUser = () => JSON.parse(localStorage.getItem('user') || 'null')
export const saveAuth = ({ token, user }) => {
  localStorage.setItem('token', token)
  localStorage.setItem('user', JSON.stringify(user))
}
export const clearAuth = () => { localStorage.removeItem('token'); localStorage.removeItem('user') }
export const list = d => (Array.isArray(d) ? d : d?.content || [])

export async function api(path, { method = 'GET', body } = {}) {
  const res = await fetch(BASE + path, {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(getToken() ? { Authorization: `Bearer ${getToken()}` } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  })
  if (res.status === 401 && getToken()) { clearAuth(); window.location.href = '/login' }
  if (!res.ok) {
    const e = await res.json().catch(() => ({}))
    throw new Error(e.message || `Request failed (${res.status})`)
  }
  return res.status === 204 ? null : res.json()
}
