package fr.epsi.donjon_marchand.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.isEmptyString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "marchand.password=test-password")
@AutoConfigureMockMvc
class SecurityConfigTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void protectedRouteReturnsUnauthorizedWithoutCredentials() throws Exception {
		mockMvc.perform(get("/api/test/protected"))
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
		MvcResult csrf = mockMvc.perform(get("/api/csrf"))
				.andExpect(status().isOk())
				.andReturn();
		String csrfToken = csrf.getResponse().getContentAsString();
		MockHttpSession session = (MockHttpSession) csrf.getRequest().getSession(false);

		MvcResult login = mockMvc.perform(post("/api/login")
						.param("username", "dragan")
						.param("password", "test-password")
						.header("X-CSRF-TOKEN", csrfToken)
						.session(session))
				.andExpect(status().isNoContent())
				.andReturn();

		mockMvc.perform(get("/api/test/protected")
						.session((MockHttpSession) login.getRequest().getSession(false)))
				.andExpect(status().isOk());
	}

	@Test
	void loginRequiresCsrfToken() throws Exception {
		mockMvc.perform(post("/api/login")
						.param("username", "dragan")
						.param("password", "test-password"))
				.andExpect(status().isForbidden());
	}
}
