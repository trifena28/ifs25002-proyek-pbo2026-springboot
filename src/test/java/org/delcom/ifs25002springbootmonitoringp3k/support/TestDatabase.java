package org.delcom.ifs25002springbootmonitoringp3k.support;

import org.h2.jdbcx.JdbcDataSource;

import java.util.UUID;

public final class TestDatabase {

    private TestDatabase() {
    }

    public static JdbcDataSource newDataSource() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE");
        dataSource.setUser("sa");
        dataSource.setPassword("");
        return dataSource;
    }
}
