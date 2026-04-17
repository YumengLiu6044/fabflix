package scripts;

import org.jasypt.util.password.StrongPasswordEncryptor;

import java.sql.*;

public class AddEmployeeTable {
	public static void main(String[] args) throws ClassNotFoundException, SQLException {
		String loginUser = "mytestuser";
		String loginPasswd = "My6$Password";
		String loginUrl = "jdbc:mysql://localhost:3306/moviedb";

		try (Connection connection = DriverManager.getConnection(loginUrl, loginUser, loginPasswd)) {
			String createTableQuery = "CREATE TABLE employees (" +
				"email varchar(50) primary key, \n" +
				"password varchar(128) not null, \n" +
				"fullname varchar(100)\n" +
				");";
			Statement statement = connection.createStatement();
			statement.executeUpdate(createTableQuery);

			String employeeEmail = "classta@email.edu";
			String employeePassword = new StrongPasswordEncryptor().encryptPassword("classta");
			String employeeFullname = "TA CS122B";

			String insertEmployeeQuery = "INSERT INTO employees(email, password, fullname) VALUES (?, ?, ?);";
			PreparedStatement preparedStatement = connection.prepareStatement(insertEmployeeQuery);
			preparedStatement.setString(1, employeeEmail);
			preparedStatement.setString(2, employeePassword);
			preparedStatement.setString(3, employeeFullname);
			preparedStatement.executeUpdate();

			System.out.println("employees table has been created and initialized");
		}
	}
}
