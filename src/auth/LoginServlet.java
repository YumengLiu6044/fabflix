package auth;

import com.google.gson.JsonObject;
import common.GenericServlet;
import common.JdbcUtils;
import common.Queries;
import common.RedisUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jasypt.util.password.StrongPasswordEncryptor;

import java.io.PrintWriter;
import java.sql.Connection;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Objects;
import java.util.UUID;

import static common.RedisUtil.*;

@WebServlet(name = "LoginServlet", urlPatterns = "/api/login")
public class LoginServlet extends GenericServlet {
	protected void doPost(HttpServletRequest request, HttpServletResponse response) {
		String username = Objects.toString(request.getParameter("username"), "");
		String password = Objects.toString(request.getParameter("password"), "");
		String role = Objects.toString(request.getParameter("role"), "user");

		JsonObject responseObject = new JsonObject();
		response.setContentType("application/json");


		try (PrintWriter out = response.getWriter(); Connection conn = readOnlyDataSource.getConnection()) {
			Queries query = role.equals("admin") ? Queries.FETCH_ADMIN : Queries.FETCH_CUSTOMER;

			JsonObject userObject = JdbcUtils.querySingleRow(
				conn,
				query.sql(),
				username
			);
			if (userObject.isEmpty() ||
				!new StrongPasswordEncryptor()
					.checkPassword(password, userObject.get("password").getAsString())
			) {
				response.setStatus(400);
				responseObject.addProperty("message", "Password is incorrect or user doesn't exist");
			} else {
				// Login success:
				DateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");
				String loginTime = dateFormat.format(new Date());
				String sessionId = UUID.randomUUID().toString();

				// Serialize login session data as JSON for Redis set/get usage.
				JsonObject sessionObject = new JsonObject();
				sessionObject.addProperty("username", username);
				sessionObject.addProperty("loginTime", loginTime);
				sessionObject.addProperty("role", role);

				if (role.equals(USER_ROLE)) {
					sessionObject.addProperty("userId", userObject.get("id").getAsInt());
				}
				// set(session:<id>, <serialized session json>, ttl): this is our login session store.
				RedisUtil.set(RedisUtil.sessionKey(sessionId), sessionObject.toString(), SESSION_TTL_SECONDS);

				Cookie sessionCookie = new Cookie(REDIS_SESSION_KEY, sessionId);
				sessionCookie.setHttpOnly(true);
				sessionCookie.setPath("/");
				sessionCookie.setMaxAge(SESSION_TTL_SECONDS);
				response.addCookie(sessionCookie);

				response.setStatus(200);
				responseObject.addProperty("message", "user " + username + " is logged in");
			}

			out.write(responseObject.toString());

		} catch (Exception e) {
			request.getServletContext().log(e.getMessage());
			response.setStatus(500);
		}


	}
}