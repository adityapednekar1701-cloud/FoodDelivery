package com.FoodDelivery.payment_service.Processor;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.FoodDelivery.payment_service.Exception.PaymentGatewayException;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;

@Component
public class RazorpayGateway {

	private static final Logger log = LoggerFactory.getLogger(RazorpayGateway.class);

	public static final String CURRENCY = "INR";

	private final RazorpayClient client;
	private final String keyId;
	private final String keySecret;
	private final String webhookSecret;

	public RazorpayGateway(@Value("${razorpay.key-id}") String keyId, @Value("${razorpay.key-secret}") String keySecret,
			@Value("${razorpay.webhook-secret:}") String webhookSecret) {
		this.keyId = keyId;
		this.keySecret = keySecret;
		this.webhookSecret = webhookSecret;
		if (webhookSecret.isBlank()) {
			log.warn("razorpay.webhook-secret is not set: every Razorpay webhook will be rejected");
		}
		try {
			this.client = new RazorpayClient(keyId, keySecret);
		} catch (RazorpayException e) {
			throw new IllegalStateException("Could not create Razorpay client", e);
		}
	}

	public String keyId() {
		return keyId; // public id, safe to send to the browser
	}

	/** Razorpay wants paise. Throws if there are more than 2 decimals. */
	public static long toPaise(BigDecimal amount) {
		return amount.movePointRight(2).longValueExact();
	}

	public String createOrder(BigDecimal amount, String receipt) {
		try {
			JSONObject req = new JSONObject();
			req.put("amount", toPaise(amount));
			req.put("currency", CURRENCY);
			req.put("receipt", receipt);
			Order order = client.orders.create(req);
			return order.get("id");
		} catch (RazorpayException e) {
			throw new PaymentGatewayException("Could not create Razorpay order: " + e.getMessage(), e);
		}
	}

	/**
	 * Checkout callback: HMAC-SHA256(order_id + "|" + payment_id, keySecret) must
	 * equal the signature.
	 */
	public boolean verifySignature(String razorpayOrderId, String razorpayPaymentId, String signature) {
		try {
			JSONObject o = new JSONObject();
			o.put("razorpay_order_id", razorpayOrderId);
			o.put("razorpay_payment_id", razorpayPaymentId);
			o.put("razorpay_signature", signature);
			return Utils.verifyPaymentSignature(o, keySecret);
		} catch (RazorpayException e) {
			return false;
		}
	}

	/**
	 * Webhook: hex HMAC-SHA256 of the raw request body with the webhook secret (NOT
	 * the API key secret).
	 */
	public boolean verifyWebhookSignature(byte[] body, String signature) {
		if (webhookSecret.isBlank() || signature == null) {
			return false;
		}
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			String expected = HexFormat.of().formatHex(mac.doFinal(body));
			return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
					signature.trim().getBytes(StandardCharsets.UTF_8)); // constant-time compare
		} catch (GeneralSecurityException e) {
			return false;
		}
	}

	public void refund(String razorpayPaymentId, BigDecimal amount) {
		try {
			JSONObject req = new JSONObject();
			req.put("amount", toPaise(amount));
			client.payments.refund(razorpayPaymentId, req);
		} catch (RazorpayException e) {
			throw new PaymentGatewayException("Razorpay refund failed: " + e.getMessage(), e);
		}
	}
}