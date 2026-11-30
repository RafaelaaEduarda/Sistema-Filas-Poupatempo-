package database;

import java.sql.Connection;
import java.sql.SQLException;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class ConnectionFactory {

    // Dados do seu banco remoto no FreeSQLdatabase
    private static final String URL = "jdbc:mysql://sql10.freesqldatabase.com:3306/sql10841553";
    private static final String USER = "sql10841553";
    private static final String PASSWORD = "aXdYAtBSt7";

    /*
     * Pool de conexões (HikariCP).
     *
     * Antes, cada chamada abria uma conexão NOVA com o banco remoto, o que
     * leva de 0,3 a 1 s. Agora o pool mantém algumas conexões abertas e as
     * reaproveita: getConnection() pega uma conexão livre do pool e o close()
     * (feito pelo try-with-resources nos DAOs) a DEVOLVE ao pool, sem fechá-la.
     * O restante do código não muda: continua chamando getConnection().
     */
    private static final HikariDataSource POOL = criarPool();

    private static HikariDataSource criarPool() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(URL);
        config.setUsername(USER);
        config.setPassword(PASSWORD);
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setPoolName("PoupatempoPool");

        // O plano gratuito do FreeSQLDatabase limita as conexões simultâneas:
        // poucas conexões, reaproveitadas, são suficientes para o sistema.
        config.setMaximumPoolSize(5);
        config.setMinimumIdle(1);

        config.setConnectionTimeout(10_000);  // espera no máx. 10 s por uma conexão livre
        config.setIdleTimeout(120_000);       // fecha conexões paradas há 2 min (acima do mínimo)
        config.setKeepaliveTime(60_000);      // "cutuca" conexões paradas a cada 1 min
        config.setMaxLifetime(240_000);       // renova cada conexão a cada 4 min, antes de o
                                              // servidor remoto derrubá-la por inatividade
        return new HikariDataSource(config);
    }

    public static Connection getConnection() throws SQLException {
        return POOL.getConnection();
    }

    /** Fecha o pool quando a aplicação é parada no Tomcat (ver PoolListener). */
    public static void fecharPool() {
        if (!POOL.isClosed()) {
            POOL.close();
        }
    }
}
