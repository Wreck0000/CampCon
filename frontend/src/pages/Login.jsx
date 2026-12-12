import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api, saveAuth } from '../api'

function Login({ onAuth }) {
  const [reg, setReg] = useState(false)
  const [f, setF] = useState({ email: '', password: '', displayName: '', role: 'STUDENT', branch: '', semester: '' })
  const [err, setErr] = useState('')
  const [busy, setBusy] = useState(false)
  const nav = useNavigate()
  const set = k => e => setF({ ...f, [k]: e.target.value })

  const submit = async e => {
    e.preventDefault(); setErr(''); setBusy(true)
    try {
      const body = reg
        ? { ...f, semester: f.semester ? Number(f.semester) : undefined }
        : { email: f.email, password: f.password }
      const data = await api(reg ? '/api/auth/register' : '/api/auth/login', { method: 'POST', body })
      saveAuth(data); onAuth(data.user); nav('/dashboard')
    } catch (x) { setErr(x.message) }
    setBusy(false)
  }

  return (
    <div className="page narrow">
      <form className="card form" onSubmit={submit}>
        <h2>{reg ? 'Create account' : 'Welcome back'}</h2>
        {reg && <input placeholder="Full name" value={f.displayName} onChange={set('displayName')} required />}
        <input type="email" placeholder="College email" value={f.email} onChange={set('email')} required />
        <input type="password" placeholder="Password" value={f.password} onChange={set('password')} required />
        {reg && (
          <>
            <select value={f.role} onChange={set('role')}>
              <option value="STUDENT">Student</option>
              <option value="TEACHER">Teacher</option>
            </select>
            <input placeholder="Branch (e.g. IS)" value={f.branch} onChange={set('branch')} />
            <input type="number" min="1" max="8" placeholder="Semester" value={f.semester} onChange={set('semester')} />
          </>
        )}
        {err && <p className="error">{err}</p>}
        <button className="btn" disabled={busy}>{busy ? 'Please wait…' : reg ? 'Register' : 'Login'}</button>
        <p className="muted center">
          {reg ? 'Already have an account?' : 'New to CampCon?'}{' '}
          <a href="#" onClick={e => { e.preventDefault(); setReg(!reg); setErr('') }}>{reg ? 'Login' : 'Register'}</a>
        </p>
      </form>
    </div>
  )
}

export default Login
