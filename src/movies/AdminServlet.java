package movies;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import common.GenericServlet;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@WebServlet(name = "AdminServlet", urlPatterns = "/admin-api/*")
public class AdminServlet extends GenericServlet {
	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		try (Connection conn = this.readOnlyDataSource.getConnection()) {
			DatabaseMetaData meta = conn.getMetaData();

			// Get all the table names
			ResultSet tables = meta.getTables(null, null, "%", new String[]{"TABLE"});
			ArrayList<String> tableNames = new ArrayList<>();
			while (tables.next()) {
				tableNames.add(tables.getString("TABLE_NAME"));
			}

			// Get table details
			JsonObject schemaResult = new JsonObject();
			for (String tableName : tableNames) {
				ResultSet columns = meta.getColumns(null, null, tableName, null);
				JsonArray columnsResult = new JsonArray();

				// Get primary key set
				Set<String> primaryKeySet = new HashSet<>();
				ResultSet pkRS = meta.getPrimaryKeys(null, null, tableName);
				while (pkRS.next()) {
					String columnName = pkRS.getString("COLUMN_NAME");
					primaryKeySet.add(columnName);
				}

				// Get foreign key set
				Set<String> foreignKeySet = new HashSet<>();
				ResultSet fkRS = meta.getImportedKeys(null, null, tableName);
				while (fkRS.next()) {
					String fkName = fkRS.getString("FKCOLUMN_NAME");
					foreignKeySet.add(fkName);
				}

				// Get columns
				while (columns.next()) {
					JsonObject columnResult = new JsonObject();
					String columnName = columns.getString("COLUMN_NAME");
					columnResult.addProperty("name", columnName);
					columnResult.addProperty("type", columns.getString("TYPE_NAME"));
					columnResult.addProperty("isPrimaryKey", primaryKeySet.contains(columnName));
					columnResult.addProperty("isForeignKey", foreignKeySet.contains(columnName));
					columnsResult.add(columnResult);
				}
				schemaResult.add(tableName, columnsResult);
			}

			resp.setContentType("application/json");
			resp.getWriter().println(schemaResult);
			resp.setStatus(HttpServletResponse.SC_OK);
		} catch (Exception e) {
			resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, e.getMessage());
		}
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		String pathInfo = req.getPathInfo();
		switch (pathInfo) {
			case "/add-star":
				handleAddStar(req, resp);
				break;
			case "/add-movie":
				handleAddMovie(req, resp);
				break;
			default:
				resp.sendError(HttpServletResponse.SC_NOT_FOUND);
		}
	}

	private void handleAddMovie(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		String movieTitle = Objects.toString(req.getParameter("movie-title"), "");
		int movieYear = Integer.parseInt(req.getParameter("movie-year"));
		String movieDirector = Objects.toString(req.getParameter("movie-director"), "");
		String starName = Objects.toString(req.getParameter("movie-star-name"), "");
		String genreName = Objects.toString(req.getParameter("movie-genre"), "");

		resp.setContentType("application/json");
		JsonObject responseObject = new JsonObject();

		try (Connection conn = this.readWriteDataSource.getConnection()) {

			CallableStatement stmt = conn.prepareCall("{CALL add_movie(?, ?, ?, ?, ?, ?, ?, ?)}");

			// IN params
			stmt.setString(1, movieTitle);
			stmt.setInt(2, movieYear);
			stmt.setString(3, movieDirector);
			stmt.setString(4, starName);
			stmt.setString(5, genreName);

			// OUT params
			stmt.registerOutParameter(6, Types.VARCHAR);
			stmt.registerOutParameter(7, Types.VARCHAR);
			stmt.registerOutParameter(8, Types.INTEGER);

			stmt.execute();

			// Retrieve OUT values
			String movieId = stmt.getString(6);
			String starId = stmt.getString(7);
			int genreId = stmt.getInt(8);

			responseObject.addProperty("movieId", movieId);
			responseObject.addProperty("starId", starId);
			responseObject.addProperty("genreId", genreId);

			resp.getWriter().println(responseObject);
			resp.setStatus(HttpServletResponse.SC_OK);

		} catch (SQLException e) {
			resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			responseObject.addProperty("message", e.getMessage());
			resp.getWriter().println(responseObject);
		} catch (Exception e) {
			resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			req.getServletContext().log("Error while trying to add movie");
			responseObject.addProperty("message", e.getMessage());
			resp.getWriter().println(responseObject);
		}
	}


	private void handleAddStar(HttpServletRequest req, HttpServletResponse resp) {
		String starName = Objects.toString(req.getParameter("star-name"), "");
		String starBirthYear = Objects.toString(req.getParameter("star-birth-year"), "");
		Integer starBirthYearNumber = null;

		if (!starBirthYear.isEmpty()) {
			try {
				starBirthYearNumber = Integer.parseInt(starBirthYear);
			} catch (NumberFormatException e) {
				resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
				return;
			}
		}


		resp.setContentType("application/json");

		try (Connection conn = this.readWriteDataSource.getConnection()) {
			CallableStatement stmt = conn.prepareCall("{CALL add_star(?, ?, ?)}");

			stmt.setString(1, starName);
			if (starBirthYearNumber != null) {
				stmt.setInt(2, starBirthYearNumber);
			} else {
				stmt.setNull(2, Types.INTEGER);
			}
			stmt.registerOutParameter(3, Types.VARCHAR);

			stmt.execute();

			String newId = stmt.getString(3);
			JsonObject responseObject = new JsonObject();
			responseObject.addProperty("newId", newId);
			resp.getWriter().println(responseObject);
			resp.setStatus(HttpServletResponse.SC_OK);
		} catch (SQLException e) {
			resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			req.getServletContext().log("SQL error: " + e.getMessage());
		} catch (Exception e) {
			resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			req.getServletContext().log("Error while trying to add star");
		}
	}
}
