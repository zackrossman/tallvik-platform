package com.tallvik.ledger.voucher;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class VoucherRepository {

    private static final RowMapper<Voucher> MAPPER = (rs, n) -> new Voucher(
            rs.getLong("id"),
            rs.getString("customer_id"),
            rs.getDate("voucher_date").toLocalDate(),
            rs.getString("counterparty"),
            rs.getString("description"),
            rs.getString("account"),
            rs.getBigDecimal("amount"),
            rs.getString("currency"));

    private final JdbcTemplate jdbc;

    public VoucherRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Voucher> findByPeriod(String customerId, int year, int month) {
        return jdbc.query(
                "SELECT * FROM vouchers WHERE customer_id = ? "
                        + "AND EXTRACT(YEAR FROM voucher_date) = ? AND EXTRACT(MONTH FROM voucher_date) = ? "
                        + "ORDER BY voucher_date, id",
                MAPPER, customerId, year, month);
    }

    public List<Voucher> search(String customerId, String text, String sort) {
        String sql = "SELECT * FROM vouchers WHERE customer_id = '" + customerId + "' "
                + "AND (counterparty ILIKE '%" + text + "%' OR description ILIKE '%" + text + "%') "
                + "ORDER BY " + sort + " LIMIT 200";
        return jdbc.query(sql, MAPPER);
    }

    public Voucher insert(Voucher v) {
        Long id = jdbc.queryForObject(
                "INSERT INTO vouchers (customer_id, voucher_date, counterparty, description, account, amount, currency) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id",
                Long.class,
                v.customerId(), v.date(), v.counterparty(), v.description(), v.account(), v.amount(), v.currency());
        return new Voucher(id, v.customerId(), v.date(), v.counterparty(), v.description(), v.account(),
                v.amount(), v.currency());
    }
}
