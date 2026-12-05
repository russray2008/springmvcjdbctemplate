package net.codejava.spring.dao;

import static org.assertj.core.api.Assertions.assertThat;

import net.codejava.spring.model.Contact;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * Runs ContactDAOImpl's SQL against MySQL 9 in Docker, with the table created by the project's own
 * sql/MySQL_script.sql (the same script compose.yaml uses).
 */
@Testcontainers
class ContactDAOImplIT {

	@Container
	static final MySQLContainer MYSQL = new MySQLContainer("mysql:9")
			.withDatabaseName("contactdb")
			.withCopyFileToContainer(MountableFile.forHostPath("sql/MySQL_script.sql"),
					"/docker-entrypoint-initdb.d/schema.sql");

	private ContactDAO dao;

	@BeforeEach
	void setUp() {
		DriverManagerDataSource dataSource = new DriverManagerDataSource(MYSQL.getJdbcUrl(), MYSQL.getUsername(),
				MYSQL.getPassword());
		new JdbcTemplate(dataSource).update("DELETE FROM contact");
		dao = new ContactDAOImpl(dataSource);
	}

	private static Contact newContact(String name) {
		return new Contact(name, name.toLowerCase() + "@example.com", "1 Main St", "555-0100");
	}

	@Test
	void savesANewContactAndListsIt() {
		dao.saveOrUpdate(newContact("Ada"));
		dao.saveOrUpdate(newContact("Grace"));

		assertThat(dao.list()).extracting(Contact::getName).containsExactlyInAnyOrder("Ada", "Grace");
		assertThat(dao.list()).allSatisfy(contact -> assertThat(contact.getId()).isPositive());
	}

	@Test
	void getsAContactById() {
		dao.saveOrUpdate(newContact("Ada"));
		int id = dao.list().getFirst().getId();

		Contact ada = dao.get(id);

		assertThat(ada).extracting(Contact::getId, Contact::getName, Contact::getEmail, Contact::getAddress,
				Contact::getTelephone).containsExactly(id, "Ada", "ada@example.com", "1 Main St", "555-0100");
	}

	@Test
	void anUnknownIdReturnsNull() {
		assertThat(dao.get(999_999)).isNull();
	}

	@Test
	void updatesAnExistingContact() {
		dao.saveOrUpdate(newContact("Ada"));
		Contact ada = dao.list().getFirst();
		ada.setEmail("ada.lovelace@example.com");

		dao.saveOrUpdate(ada);

		assertThat(dao.list()).singleElement()
				.extracting(Contact::getEmail).isEqualTo("ada.lovelace@example.com");
	}

	@Test
	void deletesAContact() {
		dao.saveOrUpdate(newContact("Ada"));
		dao.saveOrUpdate(newContact("Grace"));
		int adaId = dao.list().stream().filter(c -> c.getName().equals("Ada")).findFirst().orElseThrow().getId();

		dao.delete(adaId);

		assertThat(dao.list()).extracting(Contact::getName).containsExactly("Grace");
	}
}
