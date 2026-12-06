package fr.epsi.donjon_marchand.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class CorsConfigTests {

    private static final String ORIGINE_FRONT = "http://localhost:5500";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void origineDuFrontAutoriseeAvecLesCookies() throws Exception {
        mockMvc.perform(options("/api/objets")
                        .header("Origin", ORIGINE_FRONT)
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Content-Type, X-CSRF-TOKEN"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", ORIGINE_FRONT))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    @Test
    void autreOrigineBloqueeParCors() throws Exception {
        mockMvc.perform(options("/api/objets")
                        .header("Origin", "http://site-malveillant.fr")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void requeteSansSessionRefusee() throws Exception {
        mockMvc.perform(get("/api/objets").header("Origin", ORIGINE_FRONT))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "MARCHAND")
    void requeteSansJetonCsrfRefusee() throws Exception {
        mockMvc.perform(post("/api/objets")
                        .header("Origin", ORIGINE_FRONT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Potion\",\"description\":\"Soin\",\"prix\":12.5,\"quantiteStock\":4}"))
                .andExpect(status().isForbidden());
    }
}
