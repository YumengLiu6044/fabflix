package common;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

import javax.naming.InitialContext;
import java.util.HashMap;
import java.util.Map;

public class RedisUtil {
	private static JedisPool jedisPool;
	public static int SESSION_TTL_SECONDS = 24 * 60 * 60;

	public static final String REDIS_SESSION_KEY = "redisSessionId";

	public static final String ADMIN_ROLE = "admin";
	public static final String USER_ROLE = "user";

	public static synchronized void init() {
		if (jedisPool != null) {
			return;
		}

		try {
			InitialContext ctx = new InitialContext();
			String address = (String) ctx.lookup("java:comp/env/redis/Address");
			String[] parts = address.split(":");
			if (parts.length != 2) {
				throw new IllegalArgumentException("Invalid redis/Address format: " + address);
			}
			String host = parts[0];
			int port = Integer.parseInt(parts[1]);

			JedisPoolConfig poolConfig = new JedisPoolConfig();
			poolConfig.setMaxTotal(50);
			poolConfig.setMaxIdle(10);
			poolConfig.setMinIdle(2);
			poolConfig.setTestOnBorrow(true);
			jedisPool = new JedisPool(poolConfig, host, port);
		} catch (Exception e) {
			throw new RuntimeException("Failed to initialize Redis connection pool", e);
		}
	}

	public static void shutdown() {
		if (jedisPool != null) {
			jedisPool.close();
		}

	}

	public static String get(String key) {
		// Simple Redis get(key) helper.
		try (Jedis jedis = jedisPool.getResource()) {
			return jedis.get(key);
		}
	}

	public static void set(String key, String value, int ttlSeconds) {
		// Simple Redis set(key, value) + expire(ttl) helper.
		try (Jedis jedis = jedisPool.getResource()) {
			jedis.set(key, value);
			jedis.expire(key, ttlSeconds);
		}
	}

	public static String getSessionId(HttpServletRequest request) {
		Cookie[] cookies = request.getCookies();
		if (cookies != null) {
			for (Cookie cookie : cookies) {
				if (cookie.getName().equals(REDIS_SESSION_KEY)) {
					return cookie.getValue();
				}
			}
		}
		return null;
	}

	public static JsonObject getSessionObject(HttpServletRequest request) {
		String sessionId = RedisUtil.getSessionId(request);
		if (sessionId == null) {
			System.out.println("Failed to get session id");
			return null;
		};

		String sessionKey = RedisUtil.sessionKey(sessionId);
		try {
			String sessionJson = RedisUtil.get(sessionKey);
			if (sessionJson == null || sessionJson.isEmpty()) {
				return null;
			}
			JsonObject sessionObject = JsonParser.parseString(sessionJson).getAsJsonObject();
			RedisUtil.set(sessionKey, sessionJson, SESSION_TTL_SECONDS);
			return sessionObject;
		} catch (Exception e) {
			return null;
		}
	}

	public static String sessionKey(String sessionId) {
		return "session:" + sessionId;
	}

	private static String cartKey(String sessionId) {
		return "cart:" + sessionId;
	}

	public static void setMovie(HttpServletRequest request, String movieId, int amount) {
		String sessionId = getSessionId(request);
		try (Jedis jedis = jedisPool.getResource()) {
			if (amount == 0) {
				jedis.hdel(cartKey(sessionId), movieId);
				return;
			}
			jedis.hset(cartKey(sessionId), movieId, String.valueOf(amount));
			jedis.expire(cartKey(sessionId), SESSION_TTL_SECONDS);
		}
	}

	public static Map<String, Integer> getCart(HttpServletRequest request) {
		String sessionId = getSessionId(request);
		try (Jedis jedis = jedisPool.getResource()) {
			Map<String, String> cart = jedis.hgetAll(cartKey(sessionId));

			Map<String, Integer> result = new HashMap<>();
			for (Map.Entry<String, String> entry : cart.entrySet()) {
				result.put(entry.getKey(), Integer.parseInt(entry.getValue()));
			}
			jedis.expire(cartKey(sessionId), SESSION_TTL_SECONDS);
			return result;
		}
	}

	public static void deleteCart(HttpServletRequest request) {
		String sessionId = getSessionId(request);
		try (Jedis jedis = jedisPool.getResource()) {
			jedis.del(cartKey(sessionId));
		}
	}
}