package com.FoodDelivery.payment_service.Config;

import java.io.IOException;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class WebhookSizeLimitFilter extends OncePerRequestFilter {

	private static final String PATH = "/api/payments/razorpay/webhook";
	private static final long MAX_BYTES = 1_000_000;

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !request.getRequestURI().startsWith(PATH);
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		if (request.getContentLengthLong() > MAX_BYTES) {
			response.sendError(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE, "Webhook body too large");
			return;
		}
		// also covers chunked bodies that declare no Content-Length
		chain.doFilter(new LimitedRequest(request), response);
	}

	private static final class LimitedRequest extends HttpServletRequestWrapper {
		LimitedRequest(HttpServletRequest request) {
			super(request);
		}

		@Override
		public ServletInputStream getInputStream() throws IOException {
			return new LimitedStream(super.getInputStream());
		}
	}

	private static final class LimitedStream extends ServletInputStream {
		private final ServletInputStream in;
		private long count;

		LimitedStream(ServletInputStream in) {
			this.in = in;
		}

		private void add(long n) throws IOException {
			count += n;
			if (count > MAX_BYTES) {
				throw new IOException("Request body too large");
			}
		}

		@Override
		public int read() throws IOException {
			int b = in.read();
			if (b >= 0)
				add(1);
			return b;
		}

		@Override
		public int read(byte[] buf, int off, int len) throws IOException {
			int n = in.read(buf, off, len);
			if (n > 0)
				add(n);
			return n;
		}

		@Override
		public boolean isFinished() {
			return in.isFinished();
		}

		@Override
		public boolean isReady() {
			return in.isReady();
		}

		@Override
		public void setReadListener(ReadListener listener) {
			in.setReadListener(listener);
		}
	}
}