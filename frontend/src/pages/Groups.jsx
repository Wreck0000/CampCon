import { useEffect, useMemo, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, list } from '../api'
import { connectSocket } from '../socket'
import { roomName } from '../components/GroupCard'

const time = d => d ? new Date(d).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : ''
const initials = name => (name || 'C').trim().split(/\s+/).slice(0, 2).map(x => x[0]).join('').toUpperCase()

function NewChat({ onClose, onOpen, reload }) {
  const [tab, setTab] = useState('people')
  const [q, setQ] = useState('')
  const [users, setUsers] = useState([])
  const [groups, setGroups] = useState([])
  const [g, setG] = useState({ name: '', description: '', isPublic: true })
  const [err, setErr] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => { api('/api/rooms/discover').then(d => setGroups(list(d))).catch(e => setErr(e.message)) }, [])
  useEffect(() => {
    if (q.trim().length < 2) { setUsers([]); return }
    const t = setTimeout(() => api(`/api/users?search=${encodeURIComponent(q.trim())}`).then(d => setUsers(list(d))).catch(e => setErr(e.message)), 300)
    return () => clearTimeout(t)
  }, [q])

  const run = async fn => {
    setBusy(true); setErr('')
    try { const r = await fn(); await reload(); onOpen(r.id) }
    catch (e) { setErr(e.message) }
    finally { setBusy(false) }
  }

  return <div className="cc-modal-backdrop" onMouseDown={onClose}>
    <section className="cc-modal" role="dialog" aria-modal="true" aria-labelledby="new-chat-title" onMouseDown={e => e.stopPropagation()}>
      <div className="cc-modal-head"><div><span className="cc-eyebrow">CAMPUS COMMUNITY</span><h2 id="new-chat-title">Start a conversation</h2></div><button className="cc-icon-button" onClick={onClose} aria-label="Close">×</button></div>
      <div className="cc-tabs">{[['people', 'Find people'], ['discover', 'Discover groups'], ['create', 'Create group']].map(([k, label]) => <button key={k} className={tab === k ? 'selected' : ''} onClick={() => { setTab(k); setErr('') }}>{label}</button>)}</div>
      {tab === 'people' && <div className="cc-modal-content"><input className="cc-input" placeholder="Search students or teachers…" value={q} onChange={e => setQ(e.target.value)} autoFocus />{q.length >= 2 && !users.length && <p className="cc-muted">No matching people found yet.</p>}{users.map(u => <button className="cc-result-row" key={u.id} onClick={() => run(() => api('/api/rooms/direct', { method: 'POST', body: { targetUserId: u.id } }))} disabled={busy}><span className="cc-avatar">{initials(u.displayName)}</span><span className="cc-result-copy"><b>{u.displayName}</b><small>{u.role} {u.branch || ''}</small></span><span className="cc-row-arrow">↗</span></button>)}</div>}
      {tab === 'discover' && <div className="cc-modal-content">{groups.length ? groups.map(r => <div className="cc-discover-row" key={r.id}><span className="cc-avatar">{initials(roomName(r))}</span><span className="cc-result-copy"><b>{roomName(r)}</b><small>{r.description || `${r.memberCount || 0} members`}</small></span><button className="cc-primary small" disabled={busy} onClick={() => run(async () => { await api(`/api/rooms/${r.id}/join`, { method: 'POST' }); return r })}>Join</button></div>) : <p className="cc-muted">No public groups are available to discover.</p>}</div>}
      {tab === 'create' && <form className="cc-modal-content cc-create-form" onSubmit={e => { e.preventDefault(); run(() => api('/api/rooms/group', { method: 'POST', body: { ...g, memberIds: [] } })) }}><label>Group name<input className="cc-input" placeholder="e.g. Computer Science Club" value={g.name} onChange={e => setG({ ...g, name: e.target.value })} required /></label><label>Description<input className="cc-input" placeholder="What is this group about?" value={g.description} onChange={e => setG({ ...g, description: e.target.value })} /></label><label className="cc-check"><input type="checkbox" checked={g.isPublic} onChange={e => setG({ ...g, isPublic: e.target.checked })} /> Make this group public</label><button className="cc-primary" disabled={!g.name.trim() || busy}>{busy ? 'Creating…' : 'Create group'}</button></form>}
      {err && <p className="cc-error">{err}</p>}
    </section>
  </div>
}

function Groups({ user }) {
  const [rooms, setRooms] = useState([])
  const [activeId, setActiveId] = useState(null)
  const [msgs, setMsgs] = useState([])
  const [text, setText] = useState('')
  const [editingId, setEditingId] = useState(null)
  const [editText, setEditText] = useState('')
  const [messageBusy, setMessageBusy] = useState(false)
  const activeRoomRef = useRef(activeId)
  activeRoomRef.current = activeId
  const [modal, setModal] = useState(false)
  const [client, setClient] = useState(null)
  const [filter, setFilter] = useState('')
  const [mobileInfo, setMobileInfo] = useState(false)
  const end = useRef(null)
  const active = rooms.find(r => r.id === activeId)
  const filteredRooms = useMemo(() => rooms.filter(r => roomName(r).toLowerCase().includes(filter.toLowerCase())), [rooms, filter])
  const groups = filteredRooms.filter(r => r.type === 'GROUP')
  const directs = filteredRooms.filter(r => r.type !== 'GROUP')

  const reload = () => api('/api/rooms').then(d => setRooms(list(d)))
  useEffect(() => { reload().catch(() => {}) }, [])
  useEffect(() => { const c = connectSocket(setClient); return () => c.deactivate() }, [])
  useEffect(() => {
    setMsgs([])
    setEditingId(null)
    setEditText('')
  }, [activeId])

  useEffect(() => {
    if (!activeId) return
    let cancelled = false
    const events = []
    let loading = true
    const apply = (previous, m) => {
      if (m.type === 'DELETE') return previous.filter(x => x.id !== m.id)
      if (previous.some(x => x.id === m.id)) {
        return previous.map(x => x.id === m.id ? m : x)
      }
      if (m.editedAt) return previous
      return [...previous, m]
    }
    const sub = client?.connected ? client.subscribe(`/topic/room/${activeId}`, f => {
      if (cancelled) return
      const m = JSON.parse(f.body)
      if (loading) events.push(m)
      setMsgs(p => apply(p, m))
    }) : null
    api(`/api/rooms/${activeId}/messages?page=0&size=50`)
      .then(d => {
        if (!cancelled) setMsgs(events.reduce(apply, [...list(d)].reverse()))
      })
      .catch(e => { if (!cancelled) console.error(e) })
      .finally(() => { loading = false })
    return () => { cancelled = true; if (sub && client.connected) sub.unsubscribe() }
  }, [client, activeId])
  useEffect(() => { end.current?.scrollIntoView({ behavior: 'smooth' }) }, [activeId, msgs.length])

  const cancelEdit = () => {
    setEditingId(null)
    setEditText('')
  }
  const saveEdit = async m => {
    if (!editText.trim() || messageBusy) return
    setMessageBusy(true)
    try {
      const updated = await api(`/api/rooms/${m.roomId}/messages/${m.id}`, {
        method: 'PATCH', body: { content: editText.trim() }
      })
      if (activeRoomRef.current === m.roomId) {
        setMsgs(p => p.map(x => x.id === m.id ? updated : x))
        cancelEdit()
      }
    } catch (e) { alert(e.message) }
    finally { setMessageBusy(false) }
  }
  const deleteMessage = async m => {
    if (messageBusy || !window.confirm('Permanently delete this message?')) return
    setMessageBusy(true)
    try {
      await api(`/api/rooms/${m.roomId}/messages/${m.id}`, { method: 'DELETE' })
      if (activeRoomRef.current === m.roomId) {
        setMsgs(p => p.filter(x => x.id !== m.id))
        if (editingId === m.id) cancelEdit()
      }
    } catch (e) { alert(e.message) }
    finally { setMessageBusy(false) }
  }

  const send = e => {
    e.preventDefault()
    if (!text.trim() || !client?.connected || !activeId) return
    client.publish({ destination: '/app/chat.send', body: JSON.stringify({ roomId: activeId, content: text.trim() }) })
    setText('')
  }

  return <main className={`cc-workspace ${activeId ? 'has-active' : ''}`}>
    <aside className="cc-server-rail" aria-label="CampCon navigation">
      <Link to="/dashboard" className="cc-server-logo" title="Dashboard">C<span>C</span></Link>
      <div className="cc-rail-divider" />
      <button className="cc-server-icon active" title="Community chats" aria-label="Community chats">⌘</button>
      <button className="cc-server-icon add" title="Start or discover a group" aria-label="Start or discover a group" onClick={() => setModal(true)}>＋</button>
      <div className="cc-rail-spacer" />
      <Link to="/dashboard" className="cc-server-icon rail-link" title="Dashboard">⌂</Link>
      <div className="cc-user-chip" title={user?.displayName || 'Your profile'}>{initials(user?.displayName)}</div>
    </aside>

    <aside className="cc-channel-sidebar">
      <div className="cc-sidebar-top"><div><span className="cc-eyebrow">YOUR CAMPUS</span><h1>CampCon</h1></div><button className="cc-icon-button" onClick={() => setModal(true)} title="Create or find a chat">＋</button></div>
      <div className="cc-sidebar-search"><span>⌕</span><input aria-label="Search conversations" placeholder="Find a conversation" value={filter} onChange={e => setFilter(e.target.value)} /></div>
      <div className="cc-room-sections">
        <div className="cc-section-heading"><span>GROUP CHANNELS</span><button onClick={() => setModal(true)} title="Add a group">＋</button></div>
        {groups.map(r => <button key={r.id} className={`cc-room-link ${r.id === activeId ? 'active' : ''}`} onClick={() => { setActiveId(r.id); setMobileInfo(false) }}><span className="cc-hash">#</span><span className="cc-room-label">{roomName(r)}</span><span className="cc-room-count">{r.memberCount || ''}</span></button>)}
        {!groups.length && <p className="cc-sidebar-empty">No group channels yet.</p>}
        <div className="cc-section-heading direct-heading"><span>DIRECT MESSAGES</span><button onClick={() => setModal(true)} title="New direct message">＋</button></div>
        {directs.map(r => <button key={r.id} className={`cc-room-link cc-direct-link ${r.id === activeId ? 'active' : ''}`} onClick={() => { setActiveId(r.id); setMobileInfo(false) }}><span className="cc-mini-avatar">{initials(roomName(r))}</span><span className="cc-room-label">{roomName(r)}</span><i className="cc-status-dot" /></button>)}
        {!directs.length && <p className="cc-sidebar-empty">Your direct messages will appear here.</p>}
      </div>
      <div className="cc-account-bar"><div className="cc-mini-avatar account-avatar">{initials(user?.displayName)}</div><div className="cc-account-copy"><b>{user?.displayName || 'CampCon member'}</b><small>{user?.role || 'Member'}</small></div><button className="cc-icon-button account-settings" title="Account" onClick={() => setMobileInfo(v => !v)}>•••</button></div>
    </aside>

    <section className="cc-chat-panel">
      {active ? <>
        <header className="cc-chat-header"><button className="cc-mobile-back" onClick={() => setActiveId(null)} aria-label="Back to conversations">‹</button><span className="cc-header-symbol">{active.type === 'GROUP' ? '#' : '◉'}</span><div className="cc-header-title"><b>{roomName(active)}</b><small>{active.type === 'GROUP' ? `${active.memberCount || 0} members · Campus group` : (active.otherUser?.role || 'Direct conversation')}</small></div><div className="cc-header-actions"><span className={`cc-connection ${client?.connected ? 'online' : ''}`}><i />{client?.connected ? 'Connected' : 'Connecting'}</span><button className="cc-icon-button" title="Conversation details" onClick={() => setMobileInfo(v => !v)}>ⓘ</button></div></header>
        <div className="cc-message-scroll">
          <div className="cc-channel-intro"><div className="cc-intro-icon">{active.type === 'GROUP' ? '#' : '✦'}</div><h2>{roomName(active)}</h2><p>{active.type === 'GROUP' ? 'This is the beginning of this group channel.' : 'This is the beginning of your direct conversation.'}</p></div>
          {msgs.map((m, i) => {
            const mine = m.senderId === user?.id
            const previous = msgs[i - 1]
            const compact = previous && previous.senderId === m.senderId && new Date(m.createdAt) - new Date(previous.createdAt) < 5 * 60 * 1000
            return <article key={m.id} className={`cc-message ${mine ? 'mine' : ''} ${compact ? 'compact' : ''}`}>
              {!compact && <div className="cc-message-avatar">{initials(m.senderName || (mine ? user?.displayName : 'Member'))}</div>}
              <div className="cc-message-body">{!compact && <div className="cc-message-meta"><b>{mine ? (user?.displayName || m.senderName) : (m.senderName || 'Member')}</b><time>{time(m.createdAt)}</time></div>}{editingId === m.id && mine ? (
                <div className="cc-edit-box">
                  <textarea aria-label="Edit message" value={editText} autoFocus disabled={messageBusy}
                    onChange={e => setEditText(e.target.value)}
                    onKeyDown={e => {
                      if (e.key === 'Escape' && !messageBusy) cancelEdit()
                      if (e.key === 'Enter' && !e.shiftKey && !e.nativeEvent.isComposing) {
                        e.preventDefault(); saveEdit(m)
                      }
                    }} />
                  <div className="cc-edit-controls">
                    <button type="button" disabled={messageBusy} onClick={cancelEdit}>Cancel</button>
                    <button type="button" className="cc-save-edit" disabled={messageBusy || !editText.trim()} onClick={() => saveEdit(m)}>Save</button>
                  </div>
                </div>
              ) : <p>{m.content}{m.editedAt && <span className="cc-edited"> (edited)</span>}</p>}
              {mine && editingId !== m.id && <div className="cc-message-actions">
                <button type="button" title="Edit message" aria-label="Edit message" disabled={messageBusy} onClick={() => { setEditingId(m.id); setEditText(m.content) }}>✎</button>
                <button type="button" className="cc-delete-message" title="Delete message" aria-label="Delete message" disabled={messageBusy} onClick={() => deleteMessage(m)}>🗑</button>
              </div>}{compact && <time className="cc-compact-time">{time(m.createdAt)}</time>}</div>
            </article>
          })}
          <div ref={end} />
        </div>
        <form className="cc-composer" onSubmit={send}><button type="button" className="cc-composer-plus" title="More options" onClick={() => setModal(true)}>＋</button><input value={text} onChange={e => setText(e.target.value)} placeholder={client?.connected ? `Message ${active.type === 'GROUP' ? '#' : ''}${roomName(active)}` : 'Connecting to chat…'} disabled={!client?.connected} /><button className="cc-send-button" disabled={!text.trim() || !client?.connected} aria-label="Send message">➤</button></form>
      </> : <div className="cc-welcome"><div className="cc-welcome-mark">CC</div><span className="cc-eyebrow">YOUR CAMPUS, CONNECTED</span><h2>Find your people.<br /><em>Start a conversation.</em></h2><p>Choose a group channel or direct message from the sidebar, or create a new conversation.</p><button className="cc-primary" onClick={() => setModal(true)}>＋ Start a conversation</button></div>}
    </section>

    {active && <aside className={`cc-details-panel ${mobileInfo ? 'show' : ''}`}><div className="cc-details-head"><span>CONVERSATION</span><button className="cc-icon-button" onClick={() => setMobileInfo(false)} aria-label="Close details">×</button></div><div className="cc-details-hero"><div className="cc-details-avatar">{initials(roomName(active))}</div><h3>{roomName(active)}</h3><p>{active.type === 'GROUP' ? 'Campus group' : 'Direct message'}</p></div><div className="cc-details-section"><span>ABOUT</span><p>{active.description || (active.type === 'GROUP' ? 'A place for this campus community to connect and share.' : 'A private conversation on CampCon.')}</p></div>{active.type === 'GROUP' && <div className="cc-details-section"><span>MEMBERS</span><b>{active.memberCount || 0} members</b></div>}<div className="cc-details-section"><span>YOUR ACCOUNT</span><b>{user?.displayName}</b><small>{user?.role}</small></div></aside>}
    {modal && <NewChat onClose={() => setModal(false)} reload={reload} onOpen={id => { setModal(false); setActiveId(id) }} />}
  </main>
}

export default Groups
