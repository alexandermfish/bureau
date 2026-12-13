package bureau;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import static java.nio.charset.StandardCharsets.UTF_8;

final class Database {
    static DSLContext open(Path file) throws SQLException, IOException {
        var config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        var source = new SQLiteDataSource(config);
        source.setUrl("jdbc:sqlite:" + file.toAbsolutePath());
        try (var schema = Database.class.getResourceAsStream("/schema.sql");
             var connection = source.getConnection();
             var statement = connection.createStatement()) {
            if (schema == null) throw new IOException("Missing schema.sql");
            statement.executeUpdate(new String(schema.readAllBytes(), UTF_8));
        }
        return DSL.using(source, SQLDialect.SQLITE);
    }
}
