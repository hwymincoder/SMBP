package com.hwymin.notification.infrastructure.realtime;

import com.hwymin.notification.api.dto.NotificationResponse;
import com.hwymin.notification.domain.model.Notification;
import com.hwymin.notification.domain.model.NotificationType;
import com.hwymin.notification.domain.model.SubjectType;
import com.hwymin.notification.domain.port.NotificationPusher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.DefaultMessage;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Chạy nhiều instance: thông báo do MỘT pod xử lý phải tới người dùng nối SSE vào BẤT KỲ pod nào.
 * Dùng Redis thật (Docker) và 3 "pod" giả lập, mỗi pod một SseHub + listener riêng như trên Kubernetes.
 */
@Testcontainers
class RedisFanoutTest {

	@Container
	static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

	private final ObjectMapper mapper = JsonMapper.builder().build();
	private final List<RedisMessageListenerContainer> pods = new ArrayList<>();
	private LettuceConnectionFactory connections;

	@BeforeEach
	void connect() {
		connections = new LettuceConnectionFactory(new RedisStandaloneConfiguration(REDIS.getHost(), REDIS.getMappedPort(6379)));
		connections.afterPropertiesSet();
		connections.start();
	}

	@AfterEach
	void disconnect() throws Exception {
		for (RedisMessageListenerContainer pod : pods) {
			pod.destroy();
		}
		connections.destroy();
	}

	@Test
	void notificationHandledByOnePodReachesUsersConnectedToEveryPod() throws Exception {
		List<SseHub> hubs = List.of(mock(SseHub.class), mock(SseHub.class), mock(SseHub.class));
		for (SseHub hub : hubs) {
			pods.add(startPod(hub));
		}
		NotificationPusher pusherOnPodA = new RedisNotificationPusher(new StringRedisTemplate(connections), mapper);
		Notification notification = commentNotification();

		// Đăng ký kênh Redis diễn ra bất đồng bộ: phát lại tới khi cả 3 pod đã nhận (tối đa 10 giây).
		long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
		while (!hubs.stream().allMatch(RedisFanoutTest::delivered) && System.nanoTime() < deadline) {
			pusherOnPodA.push(notification);
			Thread.sleep(200);
		}

		for (SseHub hub : hubs) {
			ArgumentCaptor<NotificationResponse> sent = ArgumentCaptor.forClass(NotificationResponse.class);
			verify(hub, atLeastOnce()).deliver(eq(notification.recipientId()), sent.capture());
			assertThat(sent.getValue()).isEqualTo(NotificationResponse.of(notification));
		}
	}

	@Test
	void redisOutageDoesNotBreakNotificationProcessing() {
		StringRedisTemplate brokenRedis = mock(StringRedisTemplate.class);
		doThrow(new IllegalStateException("redis down")).when(brokenRedis).convertAndSend(anyString(), anyString());

		assertThatCode(() -> new RedisNotificationPusher(brokenRedis, mapper).push(commentNotification()))
				.doesNotThrowAnyException();
	}

	@Test
	void unreadableMessageIsIgnored() {
		SseHub hub = mock(SseHub.class);
		RedisNotificationRelay relay = new RedisNotificationRelay(hub, mapper);

		assertThatCode(() -> relay.onMessage(new DefaultMessage(
				RedisRealtimeConfig.CHANNEL.getBytes(StandardCharsets.UTF_8), "not json".getBytes(StandardCharsets.UTF_8)), null))
				.doesNotThrowAnyException();
		verify(hub, never()).deliver(any(), any());
	}

	@Test
	void exactlyOnePusherIsWiredInEachMode() {
		// Mỗi context có connection factory RIÊNG (như Spring Boot tạo): context đóng thì huỷ factory của nó.
		ApplicationContextRunner context = new ApplicationContextRunner()
				.withUserConfiguration(RedisTestBeans.class, SseHub.class, LocalNotificationPusher.class, RedisRealtimeConfig.class)
				.withBean(ObjectMapper.class, () -> mapper);

		// Mặc định (1 instance): đẩy thẳng trong process, không có listener Redis.
		context.run(ctx -> {
			assertThat(ctx.getBeansOfType(NotificationPusher.class).values())
					.singleElement().isInstanceOf(LocalNotificationPusher.class);
			assertThat(ctx.getBeansOfType(RedisMessageListenerContainer.class)).isEmpty();
		});
		// Nhiều instance: phát qua Redis + mỗi pod nghe kênh.
		context.withPropertyValues(RedisRealtimeConfig.ENABLED_PROPERTY + "=true").run(ctx -> {
			assertThat(ctx.getBeansOfType(NotificationPusher.class).values())
					.singleElement().isInstanceOf(RedisNotificationPusher.class);
			assertThat(ctx.getBeansOfType(RedisMessageListenerContainer.class)).hasSize(1);
		});
	}

	@Configuration(proxyBeanMethods = false)
	static class RedisTestBeans {

		@Bean
		LettuceConnectionFactory redisConnectionFactory() {
			return new LettuceConnectionFactory(new RedisStandaloneConfiguration(REDIS.getHost(), REDIS.getMappedPort(6379)));
		}

		@Bean
		StringRedisTemplate stringRedisTemplate(RedisConnectionFactory connections) {
			return new StringRedisTemplate(connections);
		}
	}

	private RedisMessageListenerContainer startPod(SseHub hub) throws Exception {
		RedisMessageListenerContainer pod = new RedisRealtimeConfig().notificationRealtimeListener(connections, hub, mapper);
		pod.afterPropertiesSet();
		pod.start();
		return pod;
	}

	private static boolean delivered(SseHub hub) {
		return Mockito.mockingDetails(hub).getInvocations().stream()
				.anyMatch(invocation -> invocation.getMethod().getName().equals("deliver"));
	}

	private static Notification commentNotification() {
		Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
		return new Notification(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), 2, NotificationType.COMMENT_CREATED,
				SubjectType.POST, UUID.randomUUID(), "Lê Bảo Chi", null, null, now, now);
	}
}
