package common;

public enum Queries {
	FETCH_SINGLE_STAR(
	"SELECT\n" +
		"    name,\n" +
		"    birthYear,\n" +
		"    COALESCE(\n" +
		"        (\n" +
		"            SELECT JSON_ARRAYAGG(\n" +
		"                JSON_OBJECT(\n" +
		"                    'title', movies.title,\n" +
		"                    'id', movies.id,\n" +
		"                    'director', movies.director,\n" +
		"                    'year', movies.year\n" +
		"                )\n" +
		"           )\n" +
		"            FROM stars_in_movies, movies\n" +
		"            WHERE starId = stars.id AND stars_in_movies.movieId = movies.id\n" +
		"            ORDER BY year DESC, title DESC\n" +
		"        ),\n" +
		"        JSON_ARRAY()\n" +
		"    ) AS movie_list\n" +
		"FROM stars\n" +
		"WHERE stars.id = ?;\n"
	),

	FETCH_SINGLE_MOVIE(
	"SELECT\n" +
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
		"                    'id', top_stars.starId,\n" +
		"                    'name', top_stars.name\n" +
		"                )\n" +
		"            )\n" +
		"            FROM (\n" +
		"                SELECT\n" +
		"                    all_stars_in_movie.starId,\n" +
		"                    all_stars_in_movie.name\n" +
		"                FROM (\n" +
		"                    SELECT *\n" +
		"                    FROM stars_in_movies AS SM1, stars AS S\n" +
		"                    WHERE SM1.movieId = filtered_movies.id\n" +
		"                    AND SM1.starId = S.id\n" +
		"                ) AS all_stars_in_movie, stars_in_movies AS SM2\n" +
		"                WHERE all_stars_in_movie.starId = SM2.starId\n" +
		"                GROUP BY all_stars_in_movie.starId, all_stars_in_movie.name\n" +
		"                ORDER BY COUNT(*) DESC, all_stars_in_movie.name DESC\n" +
		"            ) AS top_stars\n" +
		"        ),\n" +
		"    JSON_ARRAY()\n" +
		") AS star_list,\n" +
		"COALESCE(\n" +
		"    (\n" +
		"        SELECT JSON_ARRAYAGG(\n" +
		"            JSON_OBJECT(\n" +
		"                'id', top_genres.id,\n" +
		"                'name', top_genres.name\n" +
		"            )\n" +
		"        )\n" +
		"        FROM (\n" +
		"            SELECT\n" +
		"            G1.name,\n" +
		"            G1.id\n" +
		"            FROM genres_in_movies AS GIM2\n" +
		"            INNER JOIN genres AS G1\n" +
		"            ON GIM2.genreId = G1.id\n" +
		"            WHERE GIM2.movieId = filtered_movies.id\n" +
		"            ORDER BY G1.name\n" +
		"            LIMIT 3\n" +
		"        ) AS top_genres\n" +
		"    ),\n" +
		"    JSON_ARRAY()\n" +
		") AS genre_list\n" +
		"FROM movies filtered_movies\n" +
		"LEFT JOIN ratings\n" +
		"ON filtered_movies.id = ratings.movieId\n" +
		"WHERE filtered_movies.id = ?;\n"
	),
	FETCH_CUSTOMER(
	"SELECT *\n" +
		"FROM customers\n" +
		"WHERE email=?;"
	),
	FETCH_ADMIN(
		"SELECT * FROM employees WHERE email=?;"
	),
	FETCH_GENRES("SELECT * FROM genres;"),
	FETCH_CREDIT_CARD("SELECT 1 as result\n" +
		"FROM creditcards\n" +
		"WHERE id = ? AND firstName = ? AND lastName = ? AND expiration = ?\n" +
		"LIMIT 1\n" +
		";"),
	FETCH_CONFIRMATION("SELECT\n" +
		"    DISTINCT outer_sales.saleDate,\n" +
		"    COALESCE(\n" +
		"        (\n" +
		"            SELECT\n" +
		"                JSON_ARRAYAGG(\n" +
		"                    JSON_OBJECT(\n" +
		"                        'title', movies.title,\n" +
		"                        'price', movies.price,\n" +
		"                        'quantity', inner_sales.quantity\n" +
		"                    )\n" +
		"                )\n" +
		"            FROM sales inner_sales, movies\n" +
		"            WHERE inner_sales.group_id = outer_sales.group_id AND inner_sales.movieId = movies.id\n" +
		"        ),\n" +
		"        JSON_ARRAY()\n" +
		"    ) AS items\n" +
		"FROM sales outer_sales\n" +
		"WHERE outer_sales.group_id = ?\n" +
		";"),
	FETCH_AUTOCOMPLETE("SELECT movies.title, movies.id FROM movies " +
		"WHERE MATCH(movies.title) AGAINST(? IN BOOLEAN MODE) LIMIT 5;")
	;


	private final String sql;

	Queries(String sql) {
		this.sql = sql;
	}

	public String sql() {
		return sql;
	}
}
