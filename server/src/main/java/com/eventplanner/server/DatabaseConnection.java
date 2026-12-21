package com.eventplanner.server;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Singleton that opens connections to MySQL.
 * Reads the URL, user and password from db.properties next to the server.
 */
public class DatabaseConnection {
	private String URL;
	private  String USER;
	private  String PASSWORD;
	private static DatabaseConnection instance;
	private DatabaseConnection() {
	    Properties pr = new Properties();
	    try (FileInputStream input = new FileInputStream("db.properties")) {
	        pr.load(input);
	        URL = pr.getProperty("db.url");
	        USER = pr.getProperty("db.user");
	        PASSWORD = pr.getProperty("db.password");
	    } catch (IOException e) {
	        throw new RuntimeException("Cannot read db.properties - put it next to the server", e);
	    }
	}
	public static DatabaseConnection getInstance() {
	    if (instance == null) {
	        instance = new DatabaseConnection();
	    }
	    return instance;
	}
	public Connection getConnection() throws SQLException {
	    return DriverManager.getConnection(URL, USER, PASSWORD);
	}
}
