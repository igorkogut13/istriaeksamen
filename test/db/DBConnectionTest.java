package db;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.sql.Connection;

import org.junit.jupiter.api.Test;

class DBConnectionTest {

	@Test
	void testGetConnection_schoolDatabase_open() throws Exception {
		Connection connection = DBConnection.getInstance().getConnection();
		assertNotNull(connection);
		assertFalse(connection.isClosed());
	}
}
