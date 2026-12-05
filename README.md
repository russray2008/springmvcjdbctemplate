# springmvcjdbctemplate

A small contact manager web app for practicing **Spring MVC** with **Spring's `JdbcTemplate`**: plain SQL against MySQL, with no ORM. It lists contacts and lets you add, edit and delete them, with JSP pages for the views.

## How it is built

| Part | File |
|---|---|
| Spring configuration in Java (no XML beans): view resolver, data source, DAO | `config/MvcConfiguration.java` |
| Controller: list, new, save, edit and delete pages | `controller/HomeController.java` |
| Data access with `JdbcTemplate` and row mappers | `dao/ContactDAO.java`, `dao/ContactDAOImpl.java` |
| Model | `model/Contact.java` |
| Views (JSP with JSTL) | `src/main/webapp/WEB-INF/views/` |
| Database schema | `sql/MySQL_script.sql` |

Built on Spring Framework 7.1 (Jakarta EE), Java 27 and MySQL Connector/J. It is packaged as a WAR and runs on Tomcat 11.

## Requirements

- Java 27 and Maven
- Docker, for MySQL
- Apache Tomcat 11, for example `brew install tomcat`

## Running

1. Start MySQL 9 (container `springmvcjdbctemplate`, port 3306). On first start it creates the `contactdb` database and `contact` table from `sql/MySQL_script.sql`:

   ```
   docker compose up -d
   ```

2. Build the WAR (also runs the tests):

   ```
   ./mvnw package
   ```

3. Deploy `target/SpringMvcJdbcTemplate.war` to Tomcat (copy it into Tomcat's `webapps` folder), then open http://localhost:8080/SpringMvcJdbcTemplate/.

## Tests

```
./mvnw verify
```

- **Controller tests** (`HomeControllerTest`) run the real Spring MVC configuration with MockMvc and a mock DAO.
- **Integration tests** (`ContactDAOImplIT`) run the DAO's SQL against MySQL 9 in Docker (Testcontainers), using `sql/MySQL_script.sql`. Docker must be running.
- **Coverage:** JaCoCo fails the build below 80% of lines or 70% of branches. The report is `target/site/jacoco/index.html`.

GitHub Actions runs the same build on every push and pull request.

In Eclipse, the project is set up as a Dynamic Web Project: add it to a Tomcat v11.0 server in the Servers view and start the server.

The database password in `MvcConfiguration.java` and `compose.yaml` is for the local Docker database only; the container accepts connections only from your own computer.

> **Eclipse note:** Eclipse's web tools cannot yet model Java 27, so a Maven profile (`eclipse-wtp-java26`) compiles at Java 26 inside Eclipse only. Command-line builds use Java 27.
