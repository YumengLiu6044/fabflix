package scripts;

import com.opencsv.CSVParser;
import com.opencsv.CSVParserBuilder;
import com.opencsv.enums.CSVReaderNullFieldIndicator;

import java.io.*;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.*;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public class LoadCSVData {
	private static final int BATCH_SIZE = 100;
	private static final Logger logger = Logger.getLogger(LoadCSVData.class.getName());

	public static final Map<String, Map<String, Class<?>>> TABLE_JAVA_TYPES = Map.of(
		"stars", Map.of(
			"id", String.class,
			"name", String.class,
			"birthYear", Integer.class
		),

		"movies", Map.of(
			"id", String.class,
			"title", String.class,
			"year", Integer.class,
			"director", String.class,
			"price", Double.class
		),

		"genres", Map.of(
			"id", Integer.class,
			"name", String.class
		),

		"ratings", Map.of(
			"movieId", String.class,
			"rating", Float.class,
			"numVotes", Integer.class
		),

		"genres_in_movies", Map.of(
			"genreId", Integer.class,
			"movieId", String.class
		),

		"stars_in_movies", Map.of(
			"starId", String.class,
			"movieId", String.class
		)
	);


	public static void setParam(PreparedStatement ps, int index, Class<?> type, String value)
		throws SQLException {

		if (value == null || value.isEmpty()) {
			if (type == String.class) {
				ps.setNull(index, Types.VARCHAR);
			} else if (type == Integer.class) {
				ps.setNull(index, Types.INTEGER);
			} else if (type == Double.class) {
				ps.setNull(index, Types.DOUBLE);
			} else if (type == Float.class) {
				ps.setNull(index, Types.FLOAT);
			} else {
				ps.setNull(index, Types.OTHER);
			}
			return;
		}

		if (type == String.class) {
			ps.setString(index, value);
		}
		else if (type == Integer.class) {
			ps.setInt(index, Integer.parseInt(value));
		}
		else if (type == Float.class) {
			ps.setFloat(index, Float.parseFloat(value));
		}
		else if (type == Double.class) {
			ps.setDouble(index, Double.parseDouble(value));
		}
		else {
			// fallback — driver will try to infer
			ps.setObject(index, value);
		}
	}


	private static void processFile(Path fileName, Connection conn) {
		CSVParser parser = new CSVParserBuilder()
			.withFieldAsNull(CSVReaderNullFieldIndicator.BOTH)
			.build();

		String tableName = fileName
			.getFileName()
			.toString()
			.split("\\.")[0];

		try (BufferedReader reader = new BufferedReader(new FileReader(fileName.toFile()))) {
			String[] headers = parser.parseLine(reader.readLine());

			String sqlInsertRecord = String.format(
				"INSERT IGNORE INTO %s(%s) VALUES (%s);",
				tableName,
				String.join(",", headers),
				String.join(",", Collections.nCopies(headers.length, "?"))
			);
			conn.setAutoCommit(false);
			PreparedStatement stmt = conn.prepareStatement(sqlInsertRecord);
			Map<String, Class<?>> type_map = TABLE_JAVA_TYPES.get(tableName);

			String line;
			int batchCount = 0;
			String[] executingLines = new String[BATCH_SIZE + 1];

			while ((line = reader.readLine()) != null) {
				String[] values;
				try {
					values = parser.parseLine(line);
					for (int i = 0; i < values.length; i++) {
						setParam(stmt, i + 1, type_map.get(headers[i]), values[i]);
					}
				} catch (Exception e) {
					logger.warning(String.format("Error while parsing row \"%s\"%n", line));
					continue;
				}

				executingLines[batchCount] = line;
				stmt.addBatch();
				batchCount++;

				if (batchCount >= BATCH_SIZE) {
					int[] batchResult = stmt.executeBatch();

					for (int i = 0; i < batchResult.length; i++) {
						if (batchResult[i] == 0) {
							logger.warning(String.format(
								"Failed to insert row: \"%s\" into %s %n",
								executingLines[i],
								tableName
							));
						}
					}

					batchCount = 0;
				}
			}

			if (batchCount > 0) {
				int[] batchResult = stmt.executeBatch();

				for (int i = 0; i < batchResult.length; i++) {
					if (batchResult[i] == 0) {
						logger.warning(String.format(
							"Failed to insert row: \"%s\" into %s %n",
							executingLines[i],
							tableName
						));
					}
				}
			}
			if (tableName.equals("movies")) {
				Statement stmt2 = conn.createStatement();
				stmt2.executeUpdate("UPDATE movies\n" +
					"SET price = RAND() * 20 + 20\n" +
					"WHERE price IS NULL;");

			}
			conn.commit();
		} catch (IOException e) {
			System.err.println("Error while reading file " + fileName);
		} catch (SQLException e) {
			System.err.println(e.getMessage());
		}
	}
	public static void main(String[] args) {
		final Path csvRoot = Paths.get("./csv_package");
		final List<Path> files = List.of(
			csvRoot.resolve("stars.csv"),
			csvRoot.resolve("movies.csv"),
			csvRoot.resolve("genres.csv"),
			csvRoot.resolve("ratings.csv"),
			csvRoot.resolve("genres_in_movies.csv"),
			csvRoot.resolve("stars_in_movies.csv")
		);

		String loginUser = "mytestuser";
		String loginPasswd = "My6$Password";
		String loginUrl = "jdbc:mysql://localhost:3306/moviedb";


		long startTime = System.currentTimeMillis();
		System.out.println("Loading CSV Data...");
		FileHandler fh = null;
		try (Connection connection = DriverManager.getConnection(loginUrl, loginUser, loginPasswd)) {
			fh = new FileHandler("./csv_package/load_csv_data.log");
			fh.setFormatter(new SimpleFormatter());
			logger.addHandler(fh);
			logger.setUseParentHandlers(false);

			for (Path file : files) {
				processFile(file, connection);
			}

			long endTime = System.currentTimeMillis();
			System.out.println("Total time taken: " + (endTime - startTime) / 1000.0 + " s");
		} catch (Exception e) {
			System.err.println(e.getMessage());
		}

		if (fh != null) fh.close();

	}
}
