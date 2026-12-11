package com.tallvik.ledger.archive;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ArchiveIndex {

    public record Entry(String archiveId, String customerId, String accountantFirmId, int financialYear,
            String objectKey) {
    }

    private final JdbcTemplate jdbc;

    public ArchiveIndex(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Entry record(String archiveId, String customerId, String firmId, int year, String objectKey) {
        jdbc.update("INSERT INTO archives (archive_id, customer_id, firm_id, financial_year, object_key) "
                + "VALUES (?, ?, ?, ?, ?)", archiveId, customerId, firmId, year, objectKey);
        return new Entry(archiveId, customerId, firmId, year, objectKey);
    }

    public Entry get(String archiveId) {
        return jdbc.queryForObject(
                "SELECT archive_id, customer_id, firm_id, financial_year, object_key FROM archives WHERE archive_id = ?",
                (rs, n) -> new Entry(rs.getString(1), rs.getString(2), rs.getString(3), rs.getInt(4), rs.getString(5)),
                archiveId);
    }

    public List<Entry> forCustomer(String customerId) {
        return jdbc.query(
                "SELECT archive_id, customer_id, firm_id, financial_year, object_key FROM archives "
                        + "WHERE customer_id = ? ORDER BY financial_year DESC",
                (rs, n) -> new Entry(rs.getString(1), rs.getString(2), rs.getString(3), rs.getInt(4), rs.getString(5)),
                customerId);
    }
}
