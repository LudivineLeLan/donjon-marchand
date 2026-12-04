package fr.epsi.donjon_marchand.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/test")
public class SecurityTestController {

	@GetMapping("/protected")
	public String protectedRoute() {
		return "Accès autorisé au marchand.";
	}
}
