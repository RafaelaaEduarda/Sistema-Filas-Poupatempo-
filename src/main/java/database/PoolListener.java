package database;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/**
 * Fecha o pool de conexões quando a aplicação é encerrada ou republicada
 * no Tomcat. Sem isso, as conexões e as threads do pool ficariam abertas
 * após um novo "bash run.sh".
 */
@WebListener
public class PoolListener implements ServletContextListener {

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        ConnectionFactory.fecharPool();
    }
}
