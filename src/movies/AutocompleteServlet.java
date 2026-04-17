package movies;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import common.GenericServlet;
import common.JdbcUtils;
import common.Queries;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;

@WebServlet(name="AutocompleteServlet", urlPatterns = "/api/autocomplete")
public class AutocompleteServlet extends GenericServlet {
	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		String query = req.getParameter("query");

		String[] parts = query.trim().split("\\s+");
		StringBuilder ft = new StringBuilder();
		for (String p : parts) {
			if (!p.isEmpty()) {
				ft.append("+").append(p).append("*").append(" ");
			}
		}
		String fulltextParam = ft.toString().trim();

		try (PrintWriter out = resp.getWriter(); Connection conn = this.readOnlyDataSource.getConnection()) {
			JsonArray resultArray = JdbcUtils.queryMultiRow(
				conn,
				Queries.FETCH_AUTOCOMPLETE.sql(),
				fulltextParam
			);

			resp.setContentType("application/json");

			// Transform response object
			JsonObject responseObject = new JsonObject();
			JsonArray transformedArray = new JsonArray();
			for (JsonElement ele : resultArray) {
				JsonObject eleObj = ele.getAsJsonObject();
				JsonObject transformedEle = new JsonObject();
				transformedEle.addProperty("value", eleObj.get("title").getAsString());
				transformedEle.addProperty("data", eleObj.get("id").getAsString());
				transformedArray.add(transformedEle);
			}
			responseObject.add("suggestions", transformedArray);

			out.write(responseObject.toString());
			resp.setStatus(HttpServletResponse.SC_OK);
		} catch (SQLException e) {
			resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
		}
	}
}
