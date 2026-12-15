package db;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.sql.Statement;

public class TestUtilitiesDB {

	public static void resetDatabase() throws SQLException, IOException, DataAccessException {
		runScript("sql/istriaDropTables.sql");
		runScript("sql/istriaCreateTables.sql");
		runScript("sql/istriaInsertData.sql");
	}

	private static void runScript(String path) throws SQLException, IOException, DataAccessException {
		try (Statement stmt = DBConnection.getInstance().getConnection().createStatement()) {
			String sql = new String(Files.readAllBytes(Paths.get(path)));
			stmt.executeUpdate(sql);
		}
	}
}
