import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import { BASE, getToken } from './api'

export function connectSocket(onConnect) {
  const client = new Client({
    webSocketFactory: () => new SockJS(BASE + '/ws'),
    connectHeaders: { Authorization: `Bearer ${getToken()}` },
    reconnectDelay: 5000,
    onConnect: () => onConnect(client),
  })
  client.activate()
  return client
}
