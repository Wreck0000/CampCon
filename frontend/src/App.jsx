import { useState } from 'react'
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import Home from './pages/Home'
import Login from './pages/Login'
import Dashboard from './pages/Dashboard'
import Groups from './pages/Groups'
import Navbar from './components/Navbar'
import { getUser, clearAuth } from './api'

function App() {
  const [user, setUser] = useState(getUser())
  const logout = () => { clearAuth(); setUser(null) }
  const priv = el => (user ? el : <Navigate to="/login" />)

  return (
    <BrowserRouter>
      <Navbar user={user} onLogout={logout} />
      <Routes>
        <Route path="/" element={<Home user={user} />} />
        <Route path="/login" element={<Login onAuth={setUser} />} />
        <Route path="/dashboard" element={priv(<Dashboard user={user} />)} />
        <Route path="/groups" element={priv(<Groups user={user} />)} />
      </Routes>
    </BrowserRouter>
  )
}

export default App
