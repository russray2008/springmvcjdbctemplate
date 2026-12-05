package net.codejava.spring.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;
import javax.sql.DataSource;

import net.codejava.spring.config.MvcConfiguration;
import net.codejava.spring.dao.ContactDAO;
import net.codejava.spring.model.Contact;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Runs the real Spring MVC configuration (view resolver, resource handler, component scan) with the database
 * access replaced by a mock, so no MySQL is needed.
 */
@SpringJUnitWebConfig(MvcConfiguration.class)
class HomeControllerTest {

	@MockitoBean
	private ContactDAO contactDAO;

	@Autowired
	private WebApplicationContext context;

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		mvc = MockMvcBuilders.webAppContextSetup(context).build();
	}

	private static Contact contact(int id, String name) {
		Contact contact = new Contact(name, name.toLowerCase() + "@example.com", "1 Main St", "555-0100");
		contact.setId(id);
		return contact;
	}

	@Test
	void homeListsAllContacts() throws Exception {
		List<Contact> contacts = List.of(contact(1, "Ada"), contact(2, "Grace"));
		when(contactDAO.list()).thenReturn(contacts);

		mvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(view().name("home"))
				.andExpect(forwardedUrl("/WEB-INF/views/home.jsp"))
				.andExpect(model().attribute("listContact", contacts));
	}

	@Test
	void newContactShowsAnEmptyForm() throws Exception {
		Contact contact = (Contact) mvc.perform(get("/newContact"))
				.andExpect(status().isOk())
				.andExpect(forwardedUrl("/WEB-INF/views/ContactForm.jsp"))
				.andReturn().getModelAndView().getModel().get("contact");

		assertThat(contact.getId()).isZero();
		assertThat(contact.getName()).isNull();
	}

	@Test
	void saveContactStoresTheFormAndReturnsToTheList() throws Exception {
		mvc.perform(post("/saveContact")
				.param("id", "7")
				.param("name", "Ada Lovelace")
				.param("email", "ada@example.com")
				.param("address", "12 St James's Square")
				.param("telephone", "555-0101"))
				.andExpect(status().isFound())
				.andExpect(redirectedUrl("/"));

		ArgumentCaptor<Contact> saved = ArgumentCaptor.forClass(Contact.class);
		verify(contactDAO).saveOrUpdate(saved.capture());
		assertThat(saved.getValue()).extracting(Contact::getId, Contact::getName, Contact::getEmail,
				Contact::getAddress, Contact::getTelephone)
				.containsExactly(7, "Ada Lovelace", "ada@example.com", "12 St James's Square", "555-0101");
	}

	@Test
	void editContactShowsTheFormFilledIn() throws Exception {
		Contact ada = contact(7, "Ada");
		when(contactDAO.get(7)).thenReturn(ada);

		mvc.perform(get("/editContact").param("id", "7"))
				.andExpect(status().isOk())
				.andExpect(view().name("ContactForm"))
				.andExpect(model().attribute("contact", ada));
	}

	@Test
	void deleteContactRemovesItAndReturnsToTheList() throws Exception {
		mvc.perform(get("/deleteContact").param("id", "7"))
				.andExpect(redirectedUrl("/"));

		verify(contactDAO).delete(7);
	}

	@Test
	void aMissingOrInvalidIdIsABadRequest() throws Exception {
		mvc.perform(get("/deleteContact").param("id", "seven")).andExpect(status().isBadRequest());
		mvc.perform(get("/deleteContact")).andExpect(status().isBadRequest());
		mvc.perform(get("/editContact").param("id", "")).andExpect(status().isBadRequest());

		verify(contactDAO, never()).delete(any(Integer.class));
	}

	@Test
	void stylesheetIsServedFromResources() throws Exception {
		mvc.perform(get("/resources/style.css")).andExpect(status().isOk());
	}

	@Test
	void dataSourcePointsAtTheContactDatabase() {
		DriverManagerDataSource dataSource = (DriverManagerDataSource) context.getBean(DataSource.class);
		assertThat(dataSource.getUrl()).isEqualTo("jdbc:mysql://localhost:3306/contactdb");
	}
}
