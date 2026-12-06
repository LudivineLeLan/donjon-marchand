package fr.epsi.donjon_marchand.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.isEmptyString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTests {

	@Autowired
	private MockMvc mockMvc;

	@Value("${marchand.password}")
	private String marchandPassword;

	@Value("${aventurier.password}")
	private String aventurierPassword;

	@Test
	void protectedRoutesReturnUnauthorizedWithoutCredentials() throws Exception {
		mockMvc.perform(get("/api/test/protected"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/objets"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/commandes"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/commandes").with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"lignes\":[]}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void protectedRouteReturnsForbiddenForUserWithoutMerchantRole() throws Exception {
		mockMvc.perform(get("/api/test/protected").with(user("visitor").roles("USER")))
				.andExpect(status().isForbidden());
	}

	@Test
	void csrfEndpointReturnsTokenForFrontend() throws Exception {
		mockMvc.perform(get("/api/csrf"))
				.andExpect(status().isOk())
				.andExpect(content().string(not(isEmptyString())));
	}

	@Test
	void frontendIsAvailableWithoutAuthentication() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/index.html"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));
		mockMvc.perform(get("/styles.css"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith("text/css"));
		mockMvc.perform(get("/js/app.js"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith("text/javascript"));
		mockMvc.perform(get("/js/api.js"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/js/auth.js"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/js/catalogue.js"))
				.andExpect(status().isOk());
	}

	@Test
	void marchandCanLoginAndAccessProtectedRoute() throws Exception {
		MockHttpSession session = login("dragan", marchandPassword);
		mockMvc.perform(get("/api/test/protected").session(session))
				.andExpect(status().isOk());
	}

	@Test
	void aventurierCanLoginAndAccessCatalog() throws Exception {
		MockHttpSession session = login("aventurier", aventurierPassword);
		mockMvc.perform(get("/api/objets").session(session))
				.andExpect(status().isOk());
	}

	@Test
	@WithMockUser(roles = "AVENTURIER")
	void aventurierCanConsultCatalogButCannotConsultOrders() throws Exception {
		mockMvc.perform(get("/api/objets"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/commandes"))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/commandes/1"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(roles = "AVENTURIER")
	void aventurierCanCreateAnOrder() throws Exception {
		mockMvc.perform(post("/api/commandes").with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"lignes\":[{\"objetId\":999999,\"quantite\":1}]}"))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(roles = "AVENTURIER")
	void aventurierCannotCreateUpdateOrDeleteObjects() throws Exception {
		mockMvc.perform(post("/api/objets").with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nom":"Potion","description":"Soin","prix":12.5,"quantiteStock":4}
								"""))
				.andExpect(status().isForbidden());
		mockMvc.perform(put("/api/objets/1").with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nom":"Potion","description":"Soin","prix":12.5,"quantiteStock":4}
								"""))
				.andExpect(status().isForbidden());
		mockMvc.perform(delete("/api/objets/1").with(csrf()))
				.andExpect(status().isForbidden());
	}

	@Test
	void loginRequiresCsrfToken() throws Exception {
		mockMvc.perform(post("/api/login")
						.param("username", "dragan")
						.param("password", marchandPassword))
				.andExpect(status().isForbidden());
	}

	private MockHttpSession login(String username, String password) throws Exception {
		MvcResult csrf = mockMvc.perform(get("/api/csrf"))
				.andExpect(status().isOk())
				.andReturn();
		MockHttpSession session = (MockHttpSession) csrf.getRequest().getSession(false);
		MvcResult login = mockMvc.perform(post("/api/login")
						.param("username", username)
						.param("password", password)
						.header("X-CSRF-TOKEN", csrf.getResponse().getContentAsString())
						.session(session))
				.andExpect(status().isNoContent())
				.andReturn();
		return (MockHttpSession) login.getRequest().getSession(false);
	}
}
