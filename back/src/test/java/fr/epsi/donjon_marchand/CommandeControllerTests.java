package fr.epsi.donjon_marchand;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.epsi.donjon_marchand.entity.Objet;
import fr.epsi.donjon_marchand.repository.CommandeRepository;
import fr.epsi.donjon_marchand.repository.ObjetRepository;
import org.junit.jupiter.api.AfterEach;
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
class CommandeControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CommandeRepository commandeRepository;

    @Autowired
    private ObjetRepository objetRepository;

    private Objet potion;

    @BeforeEach
    void preparerCatalogue() {
        commandeRepository.deleteAll();
        objetRepository.deleteAll();

        potion = new Objet();
        potion.setNom("Potion");
        potion.setDescription("Soin");
        potion.setPrix(12.5);
        potion.setQuantiteStock(10);
        potion = objetRepository.save(potion);
    }

    @AfterEach
    void nettoyerCommandes() {
        commandeRepository.deleteAll();
    }

    @Test
    void passerCommandeLaRetourneAvecSesLignes() throws Exception {
        mockMvc.perform(post("/api/commandes").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lignes\":[{\"objetId\":" + potion.getId() + ",\"quantite\":3}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"))
                .andExpect(jsonPath("$.dateCreation").exists())
                .andExpect(jsonPath("$.lignes[0].nomObjet").value("Potion"))
                .andExpect(jsonPath("$.lignes[0].quantite").value(3))
                .andExpect(jsonPath("$.lignes[0].prixUnitaire").value(12.5));

        mockMvc.perform(get("/api/objets/" + potion.getId()))
                .andExpect(jsonPath("$.quantiteStock").value(7));
    }

    @Test
    void refuserCommandeVideOuAvecQuantiteNulle() throws Exception {
        mockMvc.perform(post("/api/commandes").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lignes\":[]}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/commandes").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lignes\":[{\"objetId\":" + potion.getId() + ",\"quantite\":0}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("lignes[0].quantite")))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("must be greater than 0")));
    }

    @Test
    void refuserCommandeDUnObjetInexistant() throws Exception {
        mockMvc.perform(post("/api/commandes").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lignes\":[{\"objetId\":999999,\"quantite\":1}]}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Objet introuvable : 999999"));
    }

    @Test
    void refuserCommandeAuDelaDuStock() throws Exception {
        mockMvc.perform(post("/api/commandes").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lignes\":[{\"objetId\":" + potion.getId() + ",\"quantite\":11}]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Stock insuffisant pour : Potion"));
    }

    @Test
    void consulterLesCommandes() throws Exception {
        mockMvc.perform(get("/api/commandes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(post("/api/commandes").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"lignes\":[{\"objetId\":" + potion.getId() + ",\"quantite\":2}]}"));

        mockMvc.perform(get("/api/commandes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].lignes[0].quantite").value(2));
    }

    @Test
    void consulterUneCommandeInexistante() throws Exception {
        mockMvc.perform(get("/api/commandes/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Commande introuvable : 999999"));
    }

    @Test
    @WithMockUser(roles = "AVENTURIER")
    void aventurierPeutPasserMaisPasConsulterUneCommande() throws Exception {
        mockMvc.perform(post("/api/commandes").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lignes\":[{\"objetId\":" + potion.getId() + ",\"quantite\":2}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lignes[0].quantite").value(2));

        mockMvc.perform(get("/api/commandes"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/commandes/1"))
                .andExpect(status().isForbidden());
    }
}
