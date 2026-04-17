package movies;

import com.google.gson.JsonObject;
import common.GenericServlet;
import common.JdbcUtils;
import common.Queries;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;


// Declaring a WebServlet called servlets.StarsServlet, which maps to url "/api/star/*"
@WebServlet(name = "StarsServlet", urlPatterns = "/api/star/*")
public class StarsServlet extends GenericServlet {

    protected void doGet(HttpServletRequest request, HttpServletResponse response) {
        response.setContentType("application/json"); // Response mime type

        // Get a connection from dataSource and let resource manager close the connection after usage.
        try (PrintWriter out = response.getWriter(); Connection conn = readOnlyDataSource.getConnection()) {
			String starId = request.getPathInfo().split("/")[1];
            if (starId == null) {
                throw new IOException("Request must contain id");
            }
            JsonObject resultObject = JdbcUtils.querySingleRow(
				conn,
				Queries.FETCH_SINGLE_STAR.sql(),
				starId
			);

			if (resultObject.isEmpty()) {
				response.setStatus(404);
				request.getServletContext().log("Failed to retrieve star: " + starId);
				return;
			}

            // Log to localhost log
            request.getServletContext().log("Getting info for star: " + starId);

            // Write JSON string to output
            out.write(resultObject.toString());

            // Set response status to 200 (OK)
            response.setStatus(200);

        } catch (Exception e) {
            // Write error message JSON object to output
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("errorMessage", e.getMessage());
            response.setStatus(500);
        }


    }
}