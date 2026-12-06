package fr.epsi.donjon_marchand.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.http.HttpStatus;

@Configuration
public class SecurityConfig {

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public UserDetailsService userDetailsService(
			PasswordEncoder encoder,
			@Value("${marchand.password}") String marchandPassword,
			@Value("${aventurier.password}") String aventurierPassword) {
		UserDetails marchand = User.withUsername("dragan")
				.password(encoder.encode(marchandPassword))
				.roles("MARCHAND")
				.build();
		UserDetails aventurier = User.withUsername("aventurier")
				.password(encoder.encode(aventurierPassword))
				.roles("AVENTURIER")
				.build();
		return new InMemoryUserDetailsManager(marchand, aventurier);
	}

	@Bean
	public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
		HttpSessionCsrfTokenRepository csrfTokenRepository = new HttpSessionCsrfTokenRepository();
		csrfTokenRepository.setHeaderName("X-CSRF-TOKEN");
		CsrfTokenRequestAttributeHandler csrfTokenRequestHandler = new CsrfTokenRequestAttributeHandler();

		http.cors(Customizer.withDefaults());
		http.csrf(csrf -> csrf
				.csrfTokenRepository(csrfTokenRepository)
				.csrfTokenRequestHandler(csrfTokenRequestHandler));
		http.authorizeHttpRequests(auth -> auth
				.requestMatchers("/", "/index.html", "/styles.css", "/js/**").permitAll()
				.requestMatchers("/api/public/**").permitAll()
				.requestMatchers("/api/csrf", "/api/login").permitAll()
				.requestMatchers(HttpMethod.GET, "/api/objets", "/api/objets/**")
				.hasAnyRole("MARCHAND", "AVENTURIER")
				.requestMatchers(HttpMethod.POST, "/api/objets", "/api/objets/**").hasRole("MARCHAND")
				.requestMatchers(HttpMethod.PUT, "/api/objets", "/api/objets/**").hasRole("MARCHAND")
				.requestMatchers(HttpMethod.DELETE, "/api/objets", "/api/objets/**").hasRole("MARCHAND")
				.requestMatchers(HttpMethod.POST, "/api/commandes")
				.hasAnyRole("MARCHAND", "AVENTURIER")
				.requestMatchers(HttpMethod.GET, "/api/commandes", "/api/commandes/**")
				.hasRole("MARCHAND")
				.requestMatchers("/api/**").hasRole("MARCHAND")
				.anyRequest().authenticated());
		http.exceptionHandling(exceptions -> exceptions
				.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
		http.formLogin(form -> form
				.loginProcessingUrl("/api/login")
				.successHandler((request, response, authentication) -> response.setStatus(HttpStatus.NO_CONTENT.value()))
				.failureHandler((request, response, exception) -> response.setStatus(HttpStatus.UNAUTHORIZED.value())));
		http.logout(logout -> logout
				.logoutUrl("/api/logout")
				.logoutSuccessHandler((request, response, authentication) -> response.setStatus(HttpStatus.NO_CONTENT.value())));
		return http.build();
	}
}
