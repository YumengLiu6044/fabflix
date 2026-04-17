package movies;

import com.google.gson.JsonArray;
import common.GenericServlet;
import common.JdbcUtils;
import common.Queries;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.PrintWriter;
import java.sql.Connection;

@WebServlet(name = "GenresServlet", urlPatterns = "/api/genres")
public class GenresServlet extends GenericServlet {
	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
		resp.setContentType("application/json");

		try (PrintWriter out = resp.getWriter(); Connection conn = readOnlyDataSource.getConnection()) {
			JsonArray genresArray = JdbcUtils.queryMultiRow(
				conn,
				Queries.FETCH_GENRES.sql()
			);

			out.write(genresArray.toString());
			resp.setStatus(200);
		} catch (Exception e) {
			resp.setStatus(500);
		}
	}
}
