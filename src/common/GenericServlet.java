package common;

import jakarta.servlet.ServletConfig;
import jakarta.servlet.http.HttpServlet;

import javax.naming.InitialContext;
import javax.sql.DataSource;

public class GenericServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	// Create a dataSource which registered in web.
	protected DataSource readOnlyDataSource;

	protected DataSource readWriteDataSource;

	public void init(ServletConfig config) {
		try {
			super.init(config);
			readOnlyDataSource = (DataSource) new InitialContext().lookup("java:comp/env/jdbc/moviedb-ro");
			readWriteDataSource = (DataSource) new InitialContext().lookup("java:comp/env/jdbc/moviedb-rw");
		} catch (Exception e) {
			this.getServletContext().log(e.toString());
		}
	}
}
