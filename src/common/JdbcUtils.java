package common;

import com.google.gson.*;
import java.sql.*;

public class JdbcUtils {
	private JdbcUtils() {}

	public static JsonObject querySingleRow(
		Connection conn,
		String sql_query,
		Object... params
	) throws SQLException {
		JsonObject result = new JsonObject();

		try (PreparedStatement statement = conn.prepareStatement(sql_query)) {
			for (int i = 0; i < params.length; i++) {
				statement.setObject(i + 1, params[i]);
			}
			try (ResultSet rs = statement.executeQuery()) {
				if (rs.next()) {
					result = getJsonObject(rs);
				}
			}
		}

		return result;
	}

	public static JsonArray queryMultiRow(
		Connection conn,
		String sql_query,
		Object... params
	) throws SQLException {
		JsonArray result = new JsonArray();
		try (PreparedStatement statement = conn.prepareStatement(sql_query)) {
			for (int i = 0; i < params.length; i++) {
				statement.setObject(i + 1, params[i]);
			}
			try (ResultSet rs = statement.executeQuery()) {
				while (rs.next()) {
					result.add(getJsonObject(rs));
				}
			}
		}
		return result;
	}

	public static int executeUpdate(
		Connection conn,
		String sql,
		Object... params
	) throws SQLException {
		try (PreparedStatement statement = conn.prepareStatement(sql)) {
			for (int i = 0; i < params.length; i++) {
				statement.setObject(i + 1, params[i]);
			}
			return statement.executeUpdate(); // rows affected
		}
	}


	public static JsonObject getJsonObject(ResultSet rs) throws SQLException{
		JsonObject jsonObject = new JsonObject();
		ResultSetMetaData metadata = rs.getMetaData();
		int columnCount = metadata.getColumnCount();

		for (int i = 1; i <= columnCount; i++) {
			String columnName = metadata.getColumnName(i);
			int columnType = metadata.getColumnType(i);

			if (rs.getObject(i) == null) {
				jsonObject.addProperty(columnName, "");
				continue;
			}

			switch (columnType) {
				case Types.INTEGER:
				case Types.SMALLINT:
				case Types.TINYINT:
				case Types.BIGINT:
					jsonObject.addProperty(columnName, rs.getLong(i));
					break;
				case Types.FLOAT:
				case Types.REAL:
				case Types.DOUBLE:
					jsonObject.addProperty(columnName, rs.getDouble(i));
					break;
				case Types.DECIMAL:
				case Types.NUMERIC:
					jsonObject.addProperty(columnName, rs.getBigDecimal(i));
					break;
				case Types.BOOLEAN:
				case Types.BIT:
					jsonObject.addProperty(columnName, rs.getBoolean(i));
					break;
				case Types.DATE:
					Date date = rs.getDate(i);
					jsonObject.addProperty(columnName, date != null ? date.toString() : null);
					break;
				case Types.TIMESTAMP:
					Timestamp timestamp = rs.getTimestamp(i);
					jsonObject.addProperty(columnName, timestamp != null ? timestamp.toString() : null);
					break;

				case Types.LONGVARCHAR:
					String jsonString = rs.getString(i);
					try  {
						JsonArray jsonArr = JsonParser.parseString(jsonString).getAsJsonArray();
						jsonObject.add(columnName, jsonArr);
					} catch (Exception e) {
						jsonObject.addProperty(columnName, jsonString);
					}
					break;

				default:
					String value = rs.getString(i);
					jsonObject.addProperty(columnName, value);
					break;
			}
		}
		return jsonObject;
	}

	public static String escapeLike(String s) {
		return s
			.replace("\\", "\\\\")
			.replace("%", "\\%")
			.replace("_", "\\_");
	}
}
