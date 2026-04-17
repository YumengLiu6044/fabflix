package common;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class RedisContextListener implements ServletContextListener {
	@Override
	public void contextInitialized(ServletContextEvent sce) {
		RedisUtil.init();
	}

	@Override
	public void contextDestroyed(ServletContextEvent sce) {
		RedisUtil.shutdown();
	}
}