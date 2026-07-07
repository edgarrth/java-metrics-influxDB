package pe.axiz.paymentprocessing.infrastructure.outbound.persistence;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import pe.axiz.paymentprocessing.domain.model.Merchant;
import pe.axiz.paymentprocessing.domain.port.out.MerchantRepository;

import java.util.List;
import java.util.Optional;

@Repository
public class JdbcMerchantRepository implements MerchantRepository {
    private final JdbcClient jdbcClient;

    private static final RowMapper<Merchant> ROW_MAPPER = (rs, rowNum) -> new Merchant(
            rs.getString("merchant_id"),
            rs.getString("legal_name"),
            rs.getString("mcc"),
            rs.getString("country"),
            rs.getBoolean("active")
    );

    public JdbcMerchantRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Optional<Merchant> findById(String merchantId) {
        return jdbcClient.sql("""
                        SELECT merchant_id, legal_name, mcc, country, active
                        FROM merchants
                        WHERE merchant_id = :merchantId
                        """)
                .param("merchantId", merchantId)
                .query(ROW_MAPPER)
                .optional();
    }

    @Override
    public List<Merchant> findAllActive() {
        return jdbcClient.sql("""
                        SELECT merchant_id, legal_name, mcc, country, active
                        FROM merchants
                        WHERE active = TRUE
                        ORDER BY merchant_id
                        """)
                .query(ROW_MAPPER)
                .list();
    }
}
