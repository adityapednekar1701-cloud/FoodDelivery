import { http, qs } from "./http.js";

export const notificationService = {
  list: (unread) => http(`/api/notifications${qs({ unread: unread ? true : undefined })}`),
  byOrder: (orderId) => http(`/api/notifications/order/${orderId}`),
  markRead: (id) => http(`/api/notifications/${id}/read`, { method: "PATCH" }),
  unreadCount: () => http("/api/notifications/unread-count"), // -> { unreadCount }
};
