package com.hwymin.post.infrastructure.client;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;

/**
 * A tiny fake friend-service on a random port, built on the JDK HTTP server (no extra test dependency).
 * Each test sets the status, body and delay of the next responses and can read back every request received.
 */
final class FriendServiceStub implements AutoCloseable {

		record Request(String method, String path, String query) {
		}

		private final HttpServer server;
		private final List<Request> requests = new CopyOnWriteArrayList<>();
		private volatile int status = 200;
		private volatile String body = "{}";
		private volatile long delayMillis;

		FriendServiceStub() throws IOException {
			server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
			server.setExecutor(Executors.newCachedThreadPool());
			server.createContext("/", exchange -> {
				requests.add(new Request(exchange.getRequestMethod(), exchange.getRequestURI().getPath(),
						exchange.getRequestURI().getRawQuery()));
				try {
					if (delayMillis > 0) {
						Thread.sleep(delayMillis);
					}
					byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
					exchange.getResponseHeaders().add("Content-Type", "application/json");
					exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
					if (bytes.length > 0) {
						try (OutputStream out = exchange.getResponseBody()) {
							out.write(bytes);
						}
					}
				}
				catch (InterruptedException ex) {
					Thread.currentThread().interrupt();
				}
				catch (IOException ignored) {
					// The client gave up (read timeout) and closed the connection.
				}
				finally {
					exchange.close();
				}
			});
			server.start();
		}

		String url() {
			return "http://localhost:" + server.getAddress().getPort();
		}

		void respond(int status, String body) {
			this.status = status;
			this.body = body;
			this.delayMillis = 0;
		}

		void delay(long millis) {
			this.delayMillis = millis;
		}

		List<Request> requests() {
			return List.copyOf(requests);
		}

		void reset() {
			requests.clear();
			respond(200, "{}");
		}

		@Override
		public void close() {
			server.stop(0);
		}
}
