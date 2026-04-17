package movies;

import com.google.gson.JsonObject;
import common.GenericServlet;
import common.JdbcUtils;
import common.Queries;
import common.RedisUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.sql.Connection;
import java.util.Map;

@WebServlet(name = "SingleMovieServlet", urlPatterns = "/api/movie/*")
public class SingleMovieServlet extends GenericServlet {
	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse resp) {
		resp.setContentType("application/json");

		String movieId = request.getPathInfo()
			.split("/")[1];

		try (PrintWriter out = resp.getWriter(); Connection conn = readOnlyDataSource.getConnection()) {
			// Fetch movie detail
			JsonObject movieObject = JdbcUtils.querySingleRow(
				conn,
				Queries.FETCH_SINGLE_MOVIE.sql(),
				movieId
			);
			if (movieObject.isEmpty()) {
				out.write("Movie is not found in the database");
				resp.setStatus(404);
				return;
			}

			// Append cart info
			Map<String, Integer> cart = RedisUtil.getCart(request);
			movieObject.addProperty("amount", cart.getOrDefault(movieId, 0));
			out.write(movieObject.toString());
			resp.setStatus(200);

		} catch (Exception e) {
			resp.setStatus(500);
		}
	}

}

