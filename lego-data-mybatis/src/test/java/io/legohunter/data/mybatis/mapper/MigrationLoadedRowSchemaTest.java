package io.legohunter.data.mybatis.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/**
 * The ledger of the legacy migration has no mapper: only the migration tool reads and writes it. This test
 * holds the H2 table to the structure of the deployer changeset: a row is named by its table and its id, and
 * the rows of one load are found by the id of the load.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = MapperTestConfiguration.class)
@Sql(scripts = "/scripts/db/h2/current_schema.ddl")
class MigrationLoadedRowSchemaTest {

    private static final String RUN = "11111111-2222-3333-4444-555555555555";

    @Autowired
    DataSource dataSource;

    @Test
    void aLoadedRowIsNamedOnceByItsTableAndItsIdAndFoundByTheLoad() throws SQLException {
        insert("payment", 7L, RUN);
        insert("shipment", 7L, RUN);
        insert("payment", 3_000_000_000L, "another-load");

        assertThat(count("SELECT COUNT(*) FROM migration_loaded_row WHERE run_id = '" + RUN + "'")).isEqualTo(2);
        assertThat(count("SELECT COUNT(*) FROM migration_loaded_row WHERE table_name = 'payment'")).isEqualTo(2);
        assertThatThrownBy(() -> insert("payment", 7L, "another-load")).isInstanceOf(SQLException.class);
    }

    @Test
    void everyColumnIsMandatory() {
        assertThatThrownBy(() -> insert(null, 1L, RUN)).isInstanceOf(SQLException.class);
        assertThatThrownBy(() -> insert("payment", 1L, null)).isInstanceOf(SQLException.class);
    }

    private void insert(String tableName, long rowId, String runId) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO migration_loaded_row (table_name, row_id, run_id) VALUES (?, ?, ?)")) {
            statement.setString(1, tableName);
            statement.setLong(2, rowId);
            statement.setString(3, runId);
            statement.executeUpdate();
        }
    }

    private int count(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            resultSet.next();
            return resultSet.getInt(1);
        }
    }
}
