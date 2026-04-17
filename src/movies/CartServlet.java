package movies;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import common.GenericServlet;
import common.JdbcUtils;
import common.RedisUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.util.Collections;
import java.util.Map;

@WebServlet(name = "CartServlet", urlPatterns = "/api/cart")
public class CartServlet extends GenericServlet {

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
		Map<String, Integer> previousCart = RedisUtil.getCart(req);
		if (previousCart.isEmpty()) {
			resp.setStatus(204);
			return;
		}

		String query = String.format(
			"SELECT id, title, price FROM movies WHERE id IN (%s);",
			String.join(
				",",
				Collections.nCopies(previousCart.size(), "?")
			)
		);

		try (PrintWriter out = resp.getWriter(); Connection conn = readOnlyDataSource.getConnection()) {
			JsonArray moviesArray = JdbcUtils.queryMultiRow(
				conn,
				query,
				previousCart.keySet().toArray(new Object[0])
			);
			for (int i = 0; i < moviesArray.size(); i++) {
				JsonObject movieObject = moviesArray.get(i).getAsJsonObject();
				movieObject.addProperty(
					"amount",
					previousCart.get(movieObject.get("id").getAsString())
				);
			}

			resp.setContentType("application/json");
			out.write(moviesArray.toString());
			resp.setStatus(200);
		} catch (Exception e) {
			req.getServletContext().log(e.toString());
			resp.setStatus(500);
		}
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse resp) {
		try (PrintWriter out = resp.getWriter()) {
			String movieId = request.getParameter("movieId");
			if (movieId == null || movieId.isEmpty()) {
				resp.setStatus(400);
				out.write("`movieId` is required");
				return;
			}
			String requestAmount = request.getParameter("amount");
			if (requestAmount == null || requestAmount.isEmpty()) {
				resp.setStatus(400);
				out.write("`amount` is required");
				return;
			}
			int requestAmountInt = Integer.parseInt(requestAmount);
			if (requestAmountInt < 0) {
				out.write("Cannot set movie to negative amount");
				resp.setStatus(400);
				return;
			}

			RedisUtil.setMovie(request, movieId, requestAmountInt);
			resp.setStatus(200);
			resp.setContentType("application/json");
			JsonObject responseObject = new JsonObject();
			responseObject.addProperty("amount", requestAmountInt);
			out.write(responseObject.toString());
		} catch (IOException e) {
			resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
		}


	}

}
