import { Link } from 'react-router-dom'

const features = [
  ['💬', 'Real-time chat', 'Group chats and DMs, WhatsApp-style.'],
  ['📢', 'Announcements', 'Exam and event notices from teachers, pinned first.'],
  ['📝', 'Assignments', 'Due dates and subjects in one place.'],
  ['📰', 'Campus news', 'Placements, tech and cultural updates.'],
]

function Home({ user }) {
  return (
    <div className="page">
      <section className="hero">
        <h1>Your college, <span>connected.</span></h1>
        <p>CampCon brings chat, announcements, assignments and news into one platform.</p>
        <Link className="btn" to={user ? '/dashboard' : '/login'}>{user ? 'Open dashboard' : 'Get started'}</Link>
      </section>
      <div className="grid">
        {features.map(([i, t, d]) => (
          <div className="card" key={t}><h3>{i} {t}</h3><p className="muted">{d}</p></div>
        ))}
      </div>
    </div>
  )
}

export default Home
