package movies;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import common.GenericServlet;
import common.JdbcUtils;
import common.RedisUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;
import static common.JdbcUtils.escapeLike;

@WebServlet(name = "MoviesServlet", urlPatterns = "/api/movies")
public class MoviesServlet extends GenericServlet {
	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse resp) {
		resp.setContentType("application/json");

		// Get sort order
		String sortBy = request.getParameter("sort_by");
		if (sortBy == null || sortBy.isEmpty()) {
			sortBy = "rating-asc-title-asc"; // default sort
		}

		// Define allowed sort options
		Set<String> allowedSorts = Set.of(
			"rating-asc-title-asc",
			"rating-asc-title-dsc",
			"rating-dsc-title-asc",
			"rating-dsc-title-dsc",
			"title-asc-rating-asc",
			"title-asc-rating-dsc",
			"title-dsc-rating-asc",
			"title-dsc-rating-dsc"
		);

		// Validate input
		if (!allowedSorts.contains(sortBy)) {
			resp.setStatus(400); // Bad request
			return;
		}

		// Split sortBy into components
		String[] parts = sortBy.split("-");
		String primary = parts[0];    // "rating" or "title"
		String primaryOrder = parts[1]; // "asc" or "dsc"
		String secondary = parts[2];    // "title" or "rating"
		String secondaryOrder = parts[3]; // "asc" or "dsc"

		// Build safe ORDER BY clause
		String orderLine = String.format(
			"ORDER BY %s %s, %s %s\n",
			primary.equals("rating") ? "ratings.rating" : "filtered_movies.title",
			primaryOrder.equals("asc") ? "ASC" : "DESC",
			secondary.equals("rating") ? "ratings.rating" : "filtered_movies.title",
			secondaryOrder.equals("asc") ? "ASC" : "DESC"
		);


		// Get page limit
		String pageSize = request.getParameter("page_size");
		String pageIndex = request.getParameter("page_index");
		if (pageSize == null || pageSize.isEmpty()) pageSize = "10";
		if (pageIndex == null || pageIndex.isEmpty()) pageIndex = "0";
		int integerPageSize = Integer.parseInt(pageSize);
		int integerPageIndex = Integer.parseInt(pageIndex);
		String limitLine = String.format("LIMIT %d OFFSET %d\n", integerPageSize, integerPageIndex * integerPageSize);

		String genreName = request.getParameter("genre");

		String titleStart = request.getParameter("title_start");

		String yearQuery = Objects.toString(request.getParameter("year"), "");
		String directorQuery = Objects.toString(request.getParameter("director"), "");
		String starQuery = Objects.toString(request.getParameter("star"), "");
		String fulltextQuery = Objects.toString(request.getParameter("fulltext"), "");

		try(PrintWriter outWriter = resp.getWriter()) {
			JsonArray searchResultArray;
			// Handle different queries
			if (genreName != null && !genreName.isEmpty()) {
				searchResultArray = handleGenreQuery(genreName, orderLine, limitLine);
			} else if (titleStart != null && !titleStart.isEmpty()) {
				searchResultArray = handleTitleStartQuery(titleStart, orderLine, limitLine);
			} else {
				searchResultArray = handleSearchQuery(
					yearQuery, directorQuery,
					starQuery, fulltextQuery, orderLine, limitLine
				);
			}

			// Append cart info
			Map<String, Integer> cart = RedisUtil.getCart(request);
			for (int i = 0; i < searchResultArray.size(); i++) {
				JsonObject movie = searchResultArray.get(i).getAsJsonObject();
				Integer amount = cart.get(
					movie.get("id").getAsString()
				);
				if (amount != null) {
					movie.addProperty("amount", amount);
				}
			}
			outWriter.write(searchResultArray.toString());
			resp.setStatus(200);

		} catch (IllegalArgumentException e) {
			resp.setStatus(400);

		} catch (Exception e) {
			request.getServletContext().log(e.toString());
			resp.setStatus(500);
		}
	}

	private JsonArray handleGenreQuery(
		String genreName,
		String orderLine, String limitLine
	) throws SQLException {
		String queryString = "SELECT\n" +
			" 	 COUNT(*) OVER() AS total_count, \n" +
			"    filtered_movies.id,\n" +
			"    filtered_movies.title,\n" +
			"    filtered_movies.year,\n" +
			"    filtered_movies.director,\n" +
			"    filtered_movies.price,\n" +
			"    ratings.rating,\n" +
			"    COALESCE(\n" +
			"        (\n" +
			"            SELECT JSON_ARRAYAGG(\n" +
			"                JSON_OBJECT(\n" +
			"                       'id', top_stars.starId,\n" +
			"                       'name', top_stars.name\n" +
			"                )\n" +
			"                )\n" +
			"            FROM (\n" +
			"                     SELECT all_stars_in_movie.starId, all_stars_in_movie.name\n" +
			"                     FROM (\n" +
			"                              SELECT *\n" +
			"                              FROM stars_in_movies AS SM1, stars AS S\n" +
			"                              WHERE SM1.movieId = filtered_movies.id AND SM1.starId = S.id\n" +
			"                          ) all_stars_in_movie, stars_in_movies SM2\n" +
			"                     WHERE all_stars_in_movie.starId = SM2.starId\n" +
			"                     GROUP BY all_stars_in_movie.starId, all_stars_in_movie.name\n" +
			"                     ORDER BY COUNT(*) DESC, all_stars_in_movie.name DESC\n" +
			"                     LIMIT 3\n" +
			"                 ) AS top_stars\n" +
			"        ),\n" +
			"        JSON_ARRAY()\n" +
			"    ) AS star_list,\n" +
			"    COALESCE(\n" +
			"    (\n" +
			"         SELECT JSON_ARRAYAGG(\n" +
			"              JSON_OBJECT(\n" +
			"                 'id', top_genres.id,\n" +
			"                 'name', top_genres.name\n" +
			"             )\n" +
			"         )\n" +
			"        FROM (\n" +
			"            SELECT G1.name, G1.id\n" +
			"            FROM genres_in_movies GIM2\n" +
			"            INNER JOIN genres G1\n" +
			"            ON GIM2.genreId = G1.id\n" +
			"            WHERE GIM2.movieId = filtered_movies.id\n" +
			"            ORDER BY G1.name\n" +
			"            LIMIT 3\n" +
			"        ) AS top_genres\n" +
			"    ),\n" +
			"    JSON_ARRAY()\n" +
			"    ) AS genre_list\n" +
			"FROM (\n" +
			"    SELECT movies.id, movies.title, movies.year, movies.director, movies.price\n" +
			"    FROM movies, genres_in_movies GIM, genres G2\n" +
			"    WHERE movies.id = GIM.movieId AND GIM.genreId = G2.id AND G2.name = ?\n" +
			") AS filtered_movies\n" +
			"LEFT JOIN ratings\n" +
			"ON filtered_movies.id = ratings.movieId\n" +
			orderLine + limitLine +
			";";
		try (Connection conn = readOnlyDataSource.getConnection()) {
			return JdbcUtils.queryMultiRow(conn, queryString, genreName);
		}
	}

	private JsonArray handleTitleStartQuery(
		String titleStart, String orderLine, String limitLine
	) throws SQLException {

		List<Object> params = new ArrayList<>();
		String titleLine;
		if (titleStart.equals("*")) {
			titleLine = "WHERE movies.title REGEXP '^[^A-Za-z0-9]' \n";
		} else {
			if (!titleStart.matches("[A-Za-z0-9]"))
				throw new IllegalArgumentException("Invalid title start");

			titleLine = "WHERE movies.title LIKE ? \n";
			params.add(titleStart + "%");
		}

		String queryString = "SELECT\n" +
			" 	 COUNT(*) OVER() AS total_count, \n" +
			"    filtered_movies.id,\n" +
			"    filtered_movies.title,\n" +
			"    filtered_movies.year,\n" +
			"    filtered_movies.price,\n" +
			"    filtered_movies.director,\n" +
			"    ratings.rating,\n" +
			"    COALESCE(\n" +
			"        (\n" +
			"            SELECT JSON_ARRAYAGG(\n" +
			"                JSON_OBJECT(\n" +
			"                       'id', top_stars.starId,\n" +
			"                       'name', top_stars.name\n" +
			"                )\n" +
			"                )\n" +
			"            FROM (\n" +
			"                     SELECT all_stars_in_movie.starId, all_stars_in_movie.name\n" +
			"                     FROM (\n" +
			"                              SELECT *\n" +
			"                              FROM stars_in_movies AS SM1, stars AS S\n" +
			"                              WHERE SM1.movieId = filtered_movies.id AND SM1.starId = S.id\n" +
			"                          ) all_stars_in_movie, stars_in_movies SM2\n" +
			"                     WHERE all_stars_in_movie.starId = SM2.starId\n" +
			"                     GROUP BY all_stars_in_movie.starId, all_stars_in_movie.name\n" +
			"                     ORDER BY COUNT(*) DESC, all_stars_in_movie.name DESC\n" +
			"                     LIMIT 3\n" +
			"                 ) AS top_stars\n" +
			"        ),\n" +
			"        JSON_ARRAY()\n" +
			"    ) AS star_list,\n" +
			"    COALESCE(\n" +
			"    (\n" +
			"         SELECT JSON_ARRAYAGG(\n" +
			"              JSON_OBJECT(\n" +
			"                 'id', top_genres.id,\n" +
			"                 'name', top_genres.name\n" +
			"             )\n" +
			"         )\n" +
			"        FROM (\n" +
			"            SELECT genres.name, genres.id\n" +
			"            FROM genres_in_movies\n" +
			"            INNER JOIN genres\n" +
			"            ON genres_in_movies.genreId = genres.id\n" +
			"            WHERE genres_in_movies.movieId = filtered_movies.id\n" +
			"            ORDER BY genres.name\n" +
			"            LIMIT 3\n" +
			"        ) AS top_genres\n" +
			"    ),\n" +
			"    JSON_ARRAY()\n" +
			"    ) AS genre_list\n" +
			"FROM (\n" +
			"    SELECT *\n" +
			"    FROM movies\n" +
			titleLine +
			") AS filtered_movies\n" +
			"LEFT JOIN ratings\n" +
			"ON filtered_movies.id = ratings.movieId\n" + orderLine + limitLine +
			";";
		try (Connection conn = readOnlyDataSource.getConnection()) {
			return JdbcUtils.queryMultiRow(conn, queryString, params.toArray(new Object[0]));
		}
	}



	private JsonArray handleSearchQuery(
		String year, String director, String star, String fulltext,
		String orderLine, String limitLine
	) throws SQLException {
		String whereClause = " WHERE 1=1 \n";
		List<Object> params = new ArrayList<>();

		List<String> queryStrings = List.of(
			year, director, star, fulltext
		);
		if (queryStrings.stream().anyMatch(s -> !s.isEmpty())) {
			if (!year.isEmpty()) {
				whereClause += " AND filtered_movies.year = ?\n";
				params.add(Integer.parseInt(year));
			}
			if (!director.isEmpty()) {
				whereClause += " AND filtered_movies.director LIKE ? ESCAPE '\\\\'\n";
				params.add("%" + escapeLike(director) + "%");
			}
			if (!star.isEmpty()) {
				whereClause += " AND EXISTS(\n" +
					"    SELECT *\n" +
					"    FROM movies M2, stars_in_movies SM2, stars S2\n" +
					"    WHERE M2.id = filtered_movies.id AND SM2.movieId = M2.id AND SM2.starId = S2.id AND S2.name LIKE ? ESCAPE '\\\\'\n" +
					") \n";
				params.add("%" + escapeLike(star) + "%");
			}
			if (!fulltext.isEmpty()) {
				whereClause += " AND MATCH(filtered_movies.title) " +
					"AGAINST(? IN BOOLEAN MODE)\n";

				String[] parts = fulltext.trim().split("\\s+");

				StringBuilder ft = new StringBuilder();
				for (String p : parts) {
					if (!p.isEmpty()) {
						ft.append("+").append(p).append("*").append(" ");
					}
				}

				String fulltextParam = ft.toString().trim();
				params.add(fulltextParam);
			}

		}

		String queryString = "SELECT\n" +
			" 	 COUNT(*) OVER() AS total_count, \n" +
			"    filtered_movies.id,\n" +
			"    filtered_movies.title,\n" +
			"    filtered_movies.year,\n" +
			"    filtered_movies.price,\n" +
			"    filtered_movies.director,\n" +
			"    ratings.rating,\n" +
			"    COALESCE(\n" +
			"        (\n" +
			"            SELECT JSON_ARRAYAGG(\n" +
			"                JSON_OBJECT(\n" +
			"                    'id', top_stars.starId,\n" +
			"                    'name', top_stars.name\n" +
			"                )\n" +
			"            )\n" +
			"            FROM (\n" +
			"                SELECT all_stars_in_movie.starId, all_stars_in_movie.name\n" +
			"                FROM (\n" +
			"                    SELECT *\n" +
			"                    FROM stars_in_movies AS SM1, stars AS S1\n" +
			"                    WHERE SM1.movieId = filtered_movies.id AND SM1.starId = S1.id\n" +
			"                ) all_stars_in_movie, stars_in_movies SM2\n" +
			"                WHERE all_stars_in_movie.starId = SM2.starId\n" +
			"                GROUP BY all_stars_in_movie.starId, all_stars_in_movie.name\n" +
			"                ORDER BY COUNT(*) DESC, all_stars_in_movie.name DESC\n" +
			"                LIMIT 3\n" +
			"            ) AS top_stars\n" +
			"        ),\n" +
			"        JSON_ARRAY()\n" +
			"    ) AS star_list,\n" +
			"    COALESCE(\n" +
			"        (\n" +
			"         SELECT JSON_ARRAYAGG(\n" +
			"              JSON_OBJECT(\n" +
			"                 'id', top_genres.id,\n" +
			"                 'name', top_genres.name\n" +
			"             )\n" +
			"         )\n" +
			"        FROM (\n" +
			"                SELECT genres.name, genres.id\n" +
			"                FROM genres_in_movies\n" +
			"                INNER JOIN genres\n" +
			"                ON genres_in_movies.genreId = genres.id\n" +
			"                WHERE genres_in_movies.movieId = filtered_movies.id\n" +
			"                ORDER BY genres.name\n" +
			"                LIMIT 3\n" +
			"            ) AS top_genres\n" +
			"        ),\n" +
			"        JSON_ARRAY()\n" +
			"    ) AS genre_list\n" +
			"FROM movies filtered_movies\n" +
			"LEFT JOIN ratings\n" +
			"ON filtered_movies.id = ratings.movieId\n" +
			whereClause + orderLine + limitLine + ";";
		try (Connection conn = readOnlyDataSource.getConnection()) {
			return JdbcUtils.queryMultiRow(conn, queryString, params.toArray(new Object[0]));
		}
	}
}
