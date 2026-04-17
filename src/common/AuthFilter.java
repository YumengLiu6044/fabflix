package common;

import com.google.gson.JsonObject;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;

import static common.RedisUtil.*;

@WebFilter(filterName = "AuthFilter", urlPatterns = "/*")
public class AuthFilter implements Filter {
	private final ArrayList<String> allowedURIs = new ArrayList<>();

	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
		throws IOException, ServletException {
		HttpServletRequest httpRequest = (HttpServletRequest) request;
		HttpServletResponse httpResponse = (HttpServletResponse) response;

		// Check if this URL is allowed to access without logging in
		if (this.isUrlAllowedWithoutLogin(httpRequest.getRequestURI())) {
			// Keep default action: pass along the filter chain
			chain.doFilter(request, response);
			return;
		}

		JsonObject sessionObject = RedisUtil.getSessionObject(httpRequest);
		String redirectLinkOnFail = httpRequest.getContextPath() + "/pages/login.html";
		if (sessionObject == null) {
			httpResponse.sendRedirect(redirectLinkOnFail);
			return;
		}
		if (!checkAuthScope(httpRequest, sessionObject.get("role").getAsString())) {
			httpResponse.sendRedirect(redirectLinkOnFail);
			return;
		}
		chain.doFilter(request, response);
	}

	protected boolean isUrlAllowedWithoutLogin(String requestURI) {
		return allowedURIs.stream().anyMatch(requestURI::equals);
	}

	public void init(FilterConfig fConfig) {
		final String serverRoot = fConfig.getServletContext().getContextPath();

		allowedURIs.add("");
		allowedURIs.add("/");
		allowedURIs.add("/pages");
		allowedURIs.add("/pages/");
		allowedURIs.add("/pages/login.html");
		allowedURIs.add("/assets/js/login.js");
		allowedURIs.add("/api/login");
		allowedURIs.add("/assets/css/compiled-styles.css");
		allowedURIs.add("/_dashboard");
		allowedURIs.add("/_dashboard/");
		allowedURIs.add("/_dashboard/login.html");

		// Prepend server root to allowed URIs
		allowedURIs.replaceAll(s -> serverRoot + s);
	}

	private boolean checkAuthScope(HttpServletRequest request, String role) {
		if (role == null) return false;

		String requestURI = request.getRequestURI();
		String path = requestURI.substring(request.getContextPath().length());
		if (path.startsWith("/_dashboard") || path.startsWith("/admin-api")) {
			return role.equals(ADMIN_ROLE);
		} else {
			return role.equals(USER_ROLE);
		}
	}
}