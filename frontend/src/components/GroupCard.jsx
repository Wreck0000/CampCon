export const roomName = r => (r.type === 'DIRECT' ? r.otherUser?.displayName : r.name) || 'Chat'

function GroupCard({ room, active, onClick, actionLabel, onAction }) {
  const last = room.lastMessage
  return (
    <div className={`room ${active ? 'active' : ''}`} onClick={onClick}>
      <div className="avatar">{roomName(room)[0].toUpperCase()}</div>
      <div className="room-info">
        <b>{roomName(room)}</b>
        <small>
          {actionLabel ? room.description || `${room.memberCount} members`
            : last ? `${last.senderName}: ${last.content}` : 'No messages yet'}
        </small>
      </div>
      {actionLabel && (
        <button className="btn sm" onClick={e => { e.stopPropagation(); onAction(room) }}>{actionLabel}</button>
      )}
    </div>
  )
}

export default GroupCard
