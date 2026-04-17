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
import java.util.*;

@WebServlet(name = "PaymentServlet", urlPatterns = "/api/payment")
public class PaymentServlet extends GenericServlet {
	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) {
		String ccFirstName = req.getParameter("cc-first-name");
		String ccLastName = req.getParameter("cc-last-name");
		String ccNumber = req.getParameter("cc-number");
		String ccExpiration = req.getParameter("cc-expiration-date");

		try (PrintWriter out = resp.getWriter(); Connection conn = readWriteDataSource.getConnection()) {

			if (
				ccFirstName == null || ccLastName == null || ccNumber == null || ccExpiration == null ||
				ccFirstName.isEmpty() || ccLastName.isEmpty() || ccNumber.isEmpty() || ccExpiration.isEmpty()
			) {
				out.write("Missing fields");
				resp.setStatus(400);
				return;
			}

			// Verify credit card
			JsonObject result = JdbcUtils.querySingleRow(
				conn,
				Queries.FETCH_CREDIT_CARD.sql(),
				ccNumber,
				ccFirstName,
				ccLastName,
				ccExpiration
			);

			if (result.isEmpty()) {
				out.write("Invalid credit card");
				resp.setStatus(400);
				return;
			}

			// Build query
			Map<String, Integer> cart = RedisUtil.getCart(req);
			if (cart.isEmpty()) {
				out.write("Cart is empty");
				resp.setStatus(400);
				return;
			}

			String query = String.format(
				"INSERT INTO sales (customerId, movieId, saleDate, quantity, group_id)\n" +
				"VALUES %s;",
				String.join(
					",",
					Collections.nCopies(cart.size(), "(?, ?, CURDATE(), ?, ?)")
				)
			);

			JsonObject sessionObject = RedisUtil.getSessionObject(req);
			if (sessionObject == null) {
				resp.setStatus(400);
				resp.getWriter().write("No session found");
				return;
			}
			Integer customerId = sessionObject.get("userId").getAsInt();
			// Build query parameters
			List<Object> params = new ArrayList<>();
			UUID groupId = UUID.randomUUID();
			for (Map.Entry<String, Integer> entry : cart.entrySet()) {
				params.add(customerId);
				params.add(entry.getKey());
				params.add(entry.getValue());
				params.add(groupId.toString());
			}

			// Execute insert query
			int rowsAffected = JdbcUtils.executeUpdate(
				conn, query, params.toArray(new Object[0])
			);
			if (rowsAffected == 0) {
				out.write("Failed to insert sales");
				resp.setStatus(500);
				return;
			}

			// Empty cart on successful payment
			RedisUtil.deleteCart(req);

			// Return group id
			resp.setContentType("application/json");
			JsonObject responseObject = new JsonObject();
			responseObject.addProperty("groupId", groupId.toString());
			out.write(responseObject.toString());
			resp.setStatus(200);
		} catch (Exception e) {
			req.getServletContext().log(e.toString());
			resp.setStatus(500);
		}
	}

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
		String groupId = req.getParameter("confirmation_id");

		try (PrintWriter out = resp.getWriter(); Connection conn = readOnlyDataSource.getConnection()) {
			if (groupId == null || groupId.isEmpty()) {
				out.write("`confirmation_id` is required");
				resp.setStatus(400);
				return;
			}

			JsonObject searchResult = JdbcUtils.querySingleRow(
				conn,
				Queries.FETCH_CONFIRMATION.sql(),
				groupId
			);

			if (searchResult.isEmpty()) {
				resp.setStatus(400);
				out.write("Confirmation not found");
			} else {
				resp.setContentType("application/json");
				resp.setStatus(200);
				out.write(searchResult.toString());
			}
		} catch (Exception e) {
			req.getServletContext().log(e.toString());
			resp.setStatus(500);
		}
	}
}
