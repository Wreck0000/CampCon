import { NavLink, Link, useNavigate, useLocation } from 'react-router-dom'

function Navbar({ user, onLogout }) {
  const nav = useNavigate()
  const location = useLocation()
  if (user && location.pathname === '/groups') return null
  return <header className="nav">
    <Link to="/" className="brand"><span className="brand-mark">CC</span><span>Camp<span>Con</span></span></Link>
    <nav className="links">
      {user ? <><NavLink to="/dashboard">Dashboard</NavLink><NavLink to="/groups">Community</NavLink><span className="who">{user.displayName} · {user.role}</span><button className="btn ghost" onClick={() => { onLogout(); nav('/') }}>Logout</button></> : <NavLink to="/login">Login / Register</NavLink>}
    </nav>
  </header>
}
export default Navbar
