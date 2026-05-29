package database;

import java.sql.Connection;
import java.sql.DriverManager;

public class DBConnection {

    private static final String URL =
            "jdbc:oracle:thin:@localhost:1521/orcl";

    private static final String USERNAME =
            "system";

    private static final String PASSWORD =
            "@bdulW@h@b61";



        public static Connection connect() {

            try {

                Class.forName("oracle.jdbc.OracleDriver");
                Connection connection =
                        DriverManager.getConnection(
                                URL,
                                USERNAME,
                                PASSWORD
                        );

                System.out.println("Database Connected");

                return connection;

            } catch (Exception e) {

                e.printStackTrace();
                return null;
            }
        }
    }


