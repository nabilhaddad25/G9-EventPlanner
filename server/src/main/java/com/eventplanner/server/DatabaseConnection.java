package com.eventplanner.server;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

/**
 * Singleton that connects the server to MySQL through the ORM (Hibernate / JPA).
 * Reads the URL, user and password from db.properties next to the server, and
 * creates one EntityManagerFactory for the whole server. The repositories use
 * {@link #read} and {@link #inTransaction}; every call gets its own EntityManager,
 * so client threads and the scheduler can use the database at the same time.
 * The mapped classes are listed in META-INF/persistence.xml.
 */
public class DatabaseConnection {

	private static DatabaseConnection instance;
	private final EntityManagerFactory factory;

	private DatabaseConnection() {
		Properties pr = new Properties();
		try (FileInputStream input = new FileInputStream("db.properties")) {
			pr.load(input);
		} catch (IOException e) {
			throw new RuntimeException("Cannot read db.properties - put it next to the server", e);
		}
		Map<String, String> settings = new HashMap<>();
		settings.put("jakarta.persistence.jdbc.url", pr.getProperty("db.url"));
		settings.put("jakarta.persistence.jdbc.user", pr.getProperty("db.user"));
		settings.put("jakarta.persistence.jdbc.password", pr.getProperty("db.password"));
		factory = Persistence.createEntityManagerFactory("eventplanner", settings);
	}

	public static synchronized DatabaseConnection getInstance() {
		if (instance == null) {
			instance = new DatabaseConnection();
		}
		return instance;
	}

	/** Runs a query that only reads. A database error becomes an SQLException. */
	public <T> T read(Function<EntityManager, T> work) throws SQLException {
		EntityManager em = factory.createEntityManager();
		try {
			return work.apply(em);
		} catch (RuntimeException e) {
			throw new SQLException("Database error: " + e.getMessage(), e);
		} finally {
			em.close();
		}
	}

	/**
	 * Runs work that changes the database inside one transaction: everything is saved
	 * together, or nothing is saved (rollback) if something fails.
	 */
	public <T> T inTransaction(Function<EntityManager, T> work) throws SQLException {
		EntityManager em = factory.createEntityManager();
		try {
			em.getTransaction().begin();
			T result = work.apply(em);
			em.getTransaction().commit();
			return result;
		} catch (RuntimeException e) {
			if (em.getTransaction().isActive()) {
				em.getTransaction().rollback();
			}
			throw new SQLException("Database error: " + e.getMessage(), e);
		} finally {
			em.close();
		}
	}

	/** Closes the connection to the database when the server stops. */
	public void close() {
		if (factory.isOpen()) {
			factory.close();
		}
	}
}
