package ca.campusbank.atm.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConnection {
	private static final String URL = "jdbc:mysql://localhost:3306/campus_atm_db";
	private static final String USER = "root";
	private static final String PASSWORD = "123456";

	static {
		try {
			Class.forName("com.mysql.cj.jdbc.Driver");
		} catch (ClassNotFoundException e) {
			System.err.println("MySQL Connector/J JAR is not on the build path.");
		}
	}

	private DatabaseConnection() {
	}

	public static Connection getConnection() throws SQLException {
		return DriverManager.getConnection(URL, USER, PASSWORD);
	}
}
