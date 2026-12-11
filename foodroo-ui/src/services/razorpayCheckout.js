/** Opens Razorpay Checkout (script loaded in index.html).
 *  Resolves with { razorpay_order_id, razorpay_payment_id, razorpay_signature } after a successful payment.
 *  Rejects with "Payment cancelled" if the user closes the popup without paying. */
export function openRazorpayCheckout({ keyId, amount, currency, razorpayOrderId, description }) {
  return new Promise((resolve, reject) => {
    if (!window.Razorpay) {
      return reject(new Error("Razorpay Checkout did not load. Check your internet connection and reload."));
    }
    let settled = false;
    const rzp = new window.Razorpay({
      key: keyId,
      amount,
      currency,
      order_id: razorpayOrderId,
      name: "foodroo",
      description,
      theme: { color: "#00CCBC" },
      handler: (resp) => { settled = true; resolve(resp); },
      modal: { ondismiss: () => { if (!settled) reject(new Error("Payment cancelled")); } },
    });
    rzp.open();
  });
}