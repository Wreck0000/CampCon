import { useEffect, useState } from 'react'
import { api } from '../api'

const fmt = d => (d ? new Date(d).toLocaleDateString([], { day: 'numeric', month: 'short' }) : '')

function Box({ title, items, render }) {
  return (
    <section className="card">
      <h3>{title}</h3>
      {items?.length ? items.map(render) : <p className="muted">Nothing yet</p>}
    </section>
  )
}

function Dashboard({ user }) {
  const [d, setD] = useState(null)
  const [err, setErr] = useState('')
  useEffect(() => { api('/api/dashboard').then(setD).catch(e => setErr(e.message)) }, [])

  if (err) return <p className="page error">{err}</p>
  if (!d) return <p className="page muted">Loading…</p>
  const stats = [['Announcements', d.announcementCount], ['Assignments', d.assignmentCount],
    ['News', d.newsCount], ['Groups', d.groupRoomCount], ['DMs', d.directRoomCount]]

  return (
    <div className="page">
      <h1>Hi, {user.displayName} 👋</h1>
      <p className="muted">{[user.branch, user.semester && `Sem ${user.semester}`, user.division].filter(Boolean).join(' • ')}</p>
      <div className="stats">
        {stats.map(([k, v]) => <div className="stat" key={k}><b>{v}</b><span>{k}</span></div>)}
      </div>
      <div className="grid">
        <Box title="📢 Announcements" items={d.recentAnnouncements} render={a => (
          <div className="item" key={a.id}><b>{a.pinned && '📌 '}{a.title}</b><small>{a.category} · {fmt(a.createdAt)}</small></div>)} />
        <Box title="📝 Upcoming assignments" items={d.upcomingAssignments} render={a => (
          <div className="item" key={a.id}><b>{a.title}</b><small>{a.subject} · due {fmt(a.dueDate)}</small></div>)} />
        <Box title="📰 Latest news" items={d.latestNews} render={n => (
          <div className="item" key={n.id}><b>{n.title}</b><small>{n.tag} · {n.summary}</small></div>)} />
      </div>
    </div>
  )
}

export default Dashboard
