package fr.epsi.donjon_marchand;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.epsi.donjon_marchand.entity.Objet;
import fr.epsi.donjon_marchand.repository.ObjetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "MARCHAND")
class ObjetControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjetRepository objetRepository;

    @BeforeEach
    void nettoyerCatalogue() {
        objetRepository.deleteAll();
    }

    @Test
    void creerObjetLeRetourneDansLeCatalogueAvecSonStock() throws Exception {
        mockMvc.perform(post("/api/objets").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":"Potion","description":"Soin","prix":12.5,"quantiteStock":4}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nom").value("Potion"))
                .andExpect(jsonPath("$.prix").value(12.5))
                .andExpect(jsonPath("$.quantiteStock").value(4));

        mockMvc.perform(get("/api/objets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].quantiteStock").value(4));
    }

    @Test
    void refuserCreationAvecNomVidePrixNonPositifOuStockNegatif() throws Exception {
        verifierCreationInvalide("""
                {"nom":" ","description":"Soin","prix":12.5,"quantiteStock":4}
                """);
        verifierCreationInvalide("""
                {"nom":"Potion","description":"Soin","prix":null,"quantiteStock":4}
                """);
        verifierCreationInvalide("""
                {"nom":"Potion","description":"Soin","prix":0,"quantiteStock":4}
                """);
        verifierCreationInvalide("""
                {"nom":"Potion","description":"Soin","prix":12.5,"quantiteStock":null}
                """);
        verifierCreationInvalide("""
                {"nom":"Potion","description":"Soin","prix":12.5,"quantiteStock":-1}
                """);
    }

    @Test
    void erreurDeValidationIndiqueLeChampEtLaRaisonEnJson() throws Exception {
        mockMvc.perform(post("/api/objets").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":" ","description":"Soin","prix":12.5,"quantiteStock":4}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value(containsString("nom")))
                .andExpect(jsonPath("$.message").value(containsString("must not be blank")));
    }

    @Test
    void corpsJsonInvalideRenvoieUneErreurJson() throws Exception {
        mockMvc.perform(post("/api/objets").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value("Corps de requête invalide"));
    }

    @Test
    void modifierObjetMetAJourToutesLesValeursEtRefuserValeursInvalides() throws Exception {
        long id = creerPotion();

        mockMvc.perform(put("/api/objets/{id}", id).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":"Grande potion","description":"Soin puissant","prix":20,"quantiteStock":0}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Grande potion"))
                .andExpect(jsonPath("$.description").value("Soin puissant"))
                .andExpect(jsonPath("$.prix").value(20))
                .andExpect(jsonPath("$.quantiteStock").value(0));

        mockMvc.perform(put("/api/objets/{id}", id).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":"Potion","description":"Soin","prix":-1,"quantiteStock":2}
                                """))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/objets/{id}", id).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":" ","description":"Soin","prix":12.5,"quantiteStock":2}
                                """))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/objets/{id}", id).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":"Potion","description":"Soin","prix":12.5,"quantiteStock":-1}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void operationsSurUnObjetAbsentRenvoientUneErreur() throws Exception {
        mockMvc.perform(put("/api/objets/999").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":"Potion","description":"Soin","prix":12.5,"quantiteStock":4}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Objet introuvable")));

        mockMvc.perform(delete("/api/objets/999").with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Objet introuvable")));
    }

    @Test
    void supprimerObjetLeRetireDuCatalogue() throws Exception {
        long id = creerPotion();

        mockMvc.perform(delete("/api/objets/{id}", id).with(csrf()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/objets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void consulterLeCatalogueVideRenvoieUneListeVide() throws Exception {
        mockMvc.perform(get("/api/objets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void consulterLeDetailDUnObjet() throws Exception {
        long id = creerPotion();

        mockMvc.perform(get("/api/objets/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nom").value("Potion"))
                .andExpect(jsonPath("$.description").value("Soin"))
                .andExpect(jsonPath("$.prix").value(12.5))
                .andExpect(jsonPath("$.quantiteStock").value(4));
    }

    @Test
    void consulterUnObjetInexistantRenvoieUnMessage() throws Exception {
        mockMvc.perform(get("/api/objets/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Objet introuvable : 999"));
    }

    @Test
    @WithMockUser(roles = "AVENTURIER")
    void aventurierConsulteLeCatalogueEtLeDetail() throws Exception {
        long id = creerPotion();

        mockMvc.perform(get("/api/objets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nom").value("Potion"))
                .andExpect(jsonPath("$[0].description").value("Soin"))
                .andExpect(jsonPath("$[0].prix").value(12.5))
                .andExpect(jsonPath("$[0].quantiteStock").value(4));
        mockMvc.perform(get("/api/objets/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Potion"));
    }

    private long creerPotion() {
        Objet objet = new Objet();
        objet.setNom("Potion");
        objet.setDescription("Soin");
        objet.setPrix(12.5);
        objet.setQuantiteStock(4);
        return objetRepository.save(objet).getId();
    }

    private void verifierCreationInvalide(String json) throws Exception {
        mockMvc.perform(post("/api/objets").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());
    }
}
