import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Properties;
import java.io.FileInputStream;

public class DBConnection {

    public static Connection getConnection() {

        try {
            Properties prop = new Properties();
            prop.load(new FileInputStream("db.properties"));

            String url = "jdbc:mysql://localhost:3306/HotelDB";
            String username = prop.getProperty("db.username");
            String password = prop.getProperty("db.password");

            Connection con = DriverManager.getConnection(
                url, username, password
            );

            System.out.println("Database Connected Successfully!");
            return con;

        } catch (Exception e) {
            System.out.println("Database Connection Failed!");
            System.out.println(e.getMessage());
            return null;
        }
    }
}