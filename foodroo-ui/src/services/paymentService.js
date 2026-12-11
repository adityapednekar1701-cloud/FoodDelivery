import { http, qs } from "./http.js";

// Create and refund are internal-only at the gateway (order-service calls them), so only reads here.
export const paymentService = {
  list: (status) => http(`/api/payments${qs({ status })}`),
  get: (id) => http(`/api/payments/${id}`),
  byOrder: (orderId) => http(`/api/payments/order/${orderId}`),
};
