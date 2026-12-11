package com.tallvik.ledger.report;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TrialBalanceQuery {

    public enum GroupBy {
        ACCOUNT("account"),
        COUNTERPARTY("counterparty"),
        CURRENCY("currency");

        private final String column;

        GroupBy(String column) {
            this.column = column;
        }
    }

    private final JdbcTemplate jdbc;

    public TrialBalanceQuery(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> run(String customerId, int year, GroupBy groupBy) {
        String sql = "SELECT " + groupBy.column + " AS grp, SUM(amount) AS total FROM vouchers "
                + "WHERE customer_id = ? AND EXTRACT(YEAR FROM voucher_date) = ? "
                + "GROUP BY " + groupBy.column + " ORDER BY " + groupBy.column;
        return jdbc.queryForList(sql, customerId, year);
    }
}
