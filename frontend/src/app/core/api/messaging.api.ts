import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { API } from './http-utils';
import { MessageView, NotificationFeed, ThreadSummary } from './models';

@Injectable({ providedIn: 'root' })
export class MessagingApi {
  private readonly http = inject(HttpClient);

  threads(include?: number) {
    return this.http.get<ThreadSummary[]>(`${API}/messages`, { params: include ? { include } : {} });
  }
  thread(applicationId: number) {
    return this.http.get<MessageView[]>(`${API}/messages/${applicationId}`);
  }
  send(applicationId: number, body: string) {
    return this.http.post<MessageView>(`${API}/messages/${applicationId}`, { body });
  }
  notifications() {
    return this.http.get<NotificationFeed>(`${API}/notifications`);
  }
  markRead(id: number) {
    return this.http.post<void>(`${API}/notifications/${id}/read`, {});
  }
  markAllRead() {
    return this.http.post<void>(`${API}/notifications/read-all`, {});
  }
}
