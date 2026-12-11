import { http, qs } from "./http.js";

export const orderService = {
  place: (body, idempotencyKey) =>
    http("/api/orders", { method: "POST", body, headers: { "Idempotency-Key": idempotencyKey } }),

  // Razorpay step 1 -> { paymentId, razorpayOrderId, keyId, amount (paise), currency }
  initiateRazorpay: (id, idempotencyKey) =>
    http(`/api/orders/${id}/pay/razorpay`, { method: "POST", headers: { "Idempotency-Key": idempotencyKey } }),
  // Razorpay step 2, body: { razorpayOrderId, razorpayPaymentId, razorpaySignature } -> { order, paymentStatus, failureReason }
  confirmRazorpay: (id, body) =>
    http(`/api/orders/${id}/pay/razorpay/confirm`, { method: "POST", body }),

  // Old mock-processor flow, no longer used by the UI
  pay: (id, method, idempotencyKey) =>
    http(`/api/orders/${id}/pay${qs({ method })}`, { method: "POST", headers: { "Idempotency-Key": idempotencyKey } }),

  get: (id) => http(`/api/orders/${id}`),
  list: (status) => http(`/api/orders${qs({ status })}`),
  cancel: (id) => http(`/api/orders/${id}/cancel`, { method: "POST" }),
  updateStatus: (id, status) => http(`/api/orders/${id}/status${qs({ status })}`, { method: "PATCH" }), // admin
};